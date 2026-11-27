import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * FinanceService.java
 * The "brain" of the app (service layer). The GUI calls these methods; this class
 * validates input, keeps the list of transactions, filters them, and exports reports.
 * It never touches Swing, so it could also be used by a console app.
 */
public class FinanceService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("10000000");   // 1 crore
    private static final int MAX_REMARKS_LENGTH = 100;
    private static final Comparator<Transaction> NEWEST_FIRST =
            Comparator.comparing(Transaction::getDate).thenComparing(Transaction::getId).reversed();

    private final TransactionStorage storage;
    private final List<Transaction> transactions = new ArrayList<>();

    public FinanceService(TransactionStorage storage) throws IOException {
        this.storage = storage;
        transactions.addAll(storage.load());
    }

    // =====================================================================
    //  Input validation (used by the GUI before saving)
    // =====================================================================

    /** Converts text like "1250" or "99.50" into a BigDecimal, or throws a clear error message. */
    public static BigDecimal parseAmount(String text) {
        String clean = text == null ? "" : text.trim().replace(",", "");
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Please enter an amount.");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(clean);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Amount must be a number, for example 1250 or 99.50.");
        }
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (value.scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places, for example 99.50.");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount is too large. The maximum is 1,00,00,000.");
        }
        return value.setScale(2);
    }

    /** Converts text like "2026-11-27" into a LocalDate, or throws a clear error message. */
    public static LocalDate parseDate(String text, String fieldName) {
        try {
            return LocalDate.parse(text == null ? "" : text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must be a real date in the format YYYY-MM-DD, for example 2026-11-27.");
        }
    }

    // =====================================================================
    //  Add / delete
    // =====================================================================

    public Transaction addTransaction(LocalDate date, TransactionType type, String category,
                                      BigDecimal amount, String remarks) throws IOException {
        if (date == null || type == null) {
            throw new IllegalArgumentException("Date and type are required.");
        }
        if (category == null || !type.getCategories().contains(category)) {
            throw new IllegalArgumentException("Please choose a valid category for " + type + ".");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        String cleanRemarks = remarks == null ? "" : remarks.trim();
        if (cleanRemarks.length() > MAX_REMARKS_LENGTH) {
            throw new IllegalArgumentException("Remarks can be at most " + MAX_REMARKS_LENGTH + " characters.");
        }

        Transaction transaction = new Transaction(nextId(), date, type, category, amount.setScale(2), cleanRemarks);
        transactions.add(transaction);
        try {
            storage.save(transactions);
        } catch (IOException e) {
            transactions.remove(transaction);   // keep memory and file the same
            throw e;
        }
        return transaction;
    }

    public void deleteTransaction(int id) throws IOException {
        int index = -1;
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId() == id) {
                index = i;
                break;
            }
        }
        if (index == -1) {
            throw new IllegalArgumentException("Transaction " + id + " was not found.");
        }
        Transaction removed = transactions.remove(index);
        try {
            storage.save(transactions);
        } catch (IOException e) {
            transactions.add(index, removed);   // undo if saving failed
            throw e;
        }
    }

    // =====================================================================
    //  Reading and filtering
    // =====================================================================

    /** All transactions, newest first. */
    public List<Transaction> getAllTransactions() {
        return filter(null, null, null, null);
    }

    /**
     * Returns the transactions that match ALL given conditions.
     * Pass null for any condition you do not want to use.
     */
    public List<Transaction> filter(LocalDate from, LocalDate to, String category, TransactionType type) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("The 'From' date must be on or before the 'To' date.");
        }
        return transactions.stream()
                .filter(t -> from == null || !t.getDate().isBefore(from))   // date >= from
                .filter(t -> to == null || !t.getDate().isAfter(to))        // date <= to
                .filter(t -> category == null || t.getCategory().equals(category))
                .filter(t -> type == null || t.getType() == type)
                .sorted(NEWEST_FIRST)
                .collect(Collectors.toList());
    }

    /** Transactions in one month. Pass null to get every transaction. */
    public List<Transaction> getTransactionsForMonth(YearMonth month) {
        if (month == null) {
            return getAllTransactions();
        }
        return filter(month.atDay(1), month.atEndOfMonth(), null, null);
    }

    /** Every month that has data, plus the current month, newest first. */
    public List<YearMonth> getMonths() {
        TreeSet<YearMonth> months = new TreeSet<>(Collections.reverseOrder());
        months.add(YearMonth.now());
        for (Transaction t : transactions) {
            months.add(YearMonth.from(t.getDate()));
        }
        return new ArrayList<>(months);
    }

    /** Income, expense and net for every month that has data, newest first. */
    public Map<YearMonth, FinancialSummary> getMonthlyTotals() {
        Map<YearMonth, List<Transaction>> byMonth = transactions.stream()
                .collect(Collectors.groupingBy(t -> YearMonth.from(t.getDate())));
        Map<YearMonth, FinancialSummary> result = new TreeMap<>(Collections.reverseOrder());
        byMonth.forEach((month, list) -> result.put(month, FinancialSummary.of(list)));
        return result;
    }

    // =====================================================================
    //  Export to CSV (opens in Excel / Google Sheets / LibreOffice)
    // =====================================================================

    /** Exports a monthly financial summary. Pass null for an all-time summary. */
    public Path exportMonthlySummary(YearMonth month, Path folder) throws IOException {
        List<Transaction> list = getTransactionsForMonth(month);
        FinancialSummary summary = FinancialSummary.of(list);
        String label = month == null ? "All time" : month.toString();

        List<String> lines = new ArrayList<>();
        lines.add("Personal Finance Tracker - Financial Summary");
        lines.add(CsvUtil.toLine("Period", label));
        lines.add(CsvUtil.toLine("Generated on", LocalDate.now().toString()));
        lines.add("");
        lines.add("Metric,Value");
        lines.add(CsvUtil.toLine("Total Income (INR)", summary.getTotalIncome().toPlainString()));
        lines.add(CsvUtil.toLine("Total Expenses (INR)", summary.getTotalExpense().toPlainString()));
        lines.add(CsvUtil.toLine("Net Cash Flow (INR)", summary.getNetCashFlow().toPlainString()));
        lines.add(CsvUtil.toLine("Savings Rate (%)", summary.getSavingsRate().toPlainString()));
        lines.add(CsvUtil.toLine("Number of Transactions", String.valueOf(summary.getTransactionCount())));
        lines.add("");
        lines.add("Category,Amount Spent (INR),Share of Expenses (%)");
        for (Map.Entry<String, BigDecimal> entry : summary.getExpenseByCategory().entrySet()) {
            lines.add(CsvUtil.toLine(entry.getKey(), entry.getValue().toPlainString(),
                    summary.percentageOf(entry.getKey()).toPlainString()));
        }
        lines.add("");
        addTransactionRows(lines, list);

        String fileName = "summary_" + (month == null ? "all-time" : month.toString()) + ".csv";
        return writeCsv(folder.resolve(fileName), lines);
    }

    /** Exports a list of transactions (for example, the current filter result). */
    public Path exportTransactions(List<Transaction> list, Path folder) throws IOException {
        List<String> lines = new ArrayList<>();
        addTransactionRows(lines, list);
        FinancialSummary summary = FinancialSummary.of(list);
        lines.add("");
        lines.add(CsvUtil.toLine("Total Income (INR)", summary.getTotalIncome().toPlainString()));
        lines.add(CsvUtil.toLine("Total Expenses (INR)", summary.getTotalExpense().toPlainString()));
        lines.add(CsvUtil.toLine("Net Cash Flow (INR)", summary.getNetCashFlow().toPlainString()));

        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return writeCsv(folder.resolve("transactions_" + stamp + ".csv"), lines);
    }

    // =====================================================================
    //  Private helpers
    // =====================================================================

    private int nextId() {
        int max = 0;
        for (Transaction t : transactions) {
            max = Math.max(max, t.getId());
        }
        return max + 1;
    }

    private void addTransactionRows(List<String> lines, List<Transaction> list) {
        lines.add("Date,Type,Category,Amount (INR),Remarks");
        for (Transaction t : list) {
            lines.add(CsvUtil.toLine(t.getDate().toString(), t.getType().toString(), t.getCategory(),
                    t.getAmount().toPlainString(), t.getRemarks()));
        }
    }

    /** Writes a CSV file in UTF-8 with a BOM so Excel shows every character correctly. */
    private Path writeCsv(Path file, List<String> lines) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        String content = "﻿" + String.join("\r\n", lines) + "\r\n";
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }
}
