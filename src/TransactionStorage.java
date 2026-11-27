import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * TransactionStorage.java
 * Saves and loads transactions in a CSV file using the NIO.2 File API (java.nio.file).
 *
 * File format (data/transactions.csv):
 *   id,date,type,category,amount,remarks
 *   1,2026-11-01,INCOME,Salary,52000.00,November salary
 *
 * Safe saving: data is first written to a temporary file, then moved over the real file.
 * If the app crashes while writing, the original file is not corrupted.
 */
public class TransactionStorage {

    private static final String HEADER = "id,date,type,category,amount,remarks";

    private final Path file;
    private int skippedLines;   // number of damaged lines ignored during the last load

    public TransactionStorage(Path file) {
        this.file = file;
    }

    /** Reads all transactions. Creates an empty file if none exists yet. */
    public List<Transaction> load() throws IOException {
        skippedLines = 0;
        List<Transaction> transactions = new ArrayList<>();

        if (Files.notExists(file)) {
            save(transactions);  // creates the folder and a file with just the header
            return transactions;
        }

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {      // line 0 is the header
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            try {
                transactions.add(parseTransaction(line));
            } catch (RuntimeException e) {
                skippedLines++;   // a damaged line should not stop the whole app
            }
        }
        return transactions;
    }

    /** Writes all transactions to the file safely (temp file + move). */
    public void save(List<Transaction> transactions) throws IOException {
        Path folder = file.toAbsolutePath().getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }

        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Transaction t : transactions) {
            lines.add(CsvUtil.toLine(
                    String.valueOf(t.getId()),
                    t.getDate().toString(),
                    t.getType().name(),
                    t.getCategory(),
                    t.getAmount().toPlainString(),
                    t.getRemarks()));
        }

        Path tempFile = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tempFile, lines, StandardCharsets.UTF_8);
        try {
            Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public int getSkippedLines() {
        return skippedLines;
    }

    public Path getFile() {
        return file;
    }

    /** Converts one CSV line into a Transaction. Throws an exception if the line is invalid. */
    private Transaction parseTransaction(String line) {
        List<String> fields = CsvUtil.parseLine(line);
        if (fields.size() != 6) {
            throw new IllegalArgumentException("Expected 6 values but found " + fields.size());
        }

        int id = Integer.parseInt(fields.get(0).trim());
        LocalDate date = LocalDate.parse(fields.get(1).trim());
        TransactionType type = TransactionType.valueOf(fields.get(2).trim());
        String category = fields.get(3).trim();
        BigDecimal amount = new BigDecimal(fields.get(4).trim()).setScale(2); // fails if more than 2 decimals
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        return new Transaction(id, date, type, category, amount, fields.get(5));
    }
}
