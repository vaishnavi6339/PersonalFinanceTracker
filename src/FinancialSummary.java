import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FinancialSummary.java
 * Calculates totals for a list of transactions. All maths uses BigDecimal.
 *
 *   Total income    = sum of all income amounts
 *   Total expenses  = sum of all expense amounts
 *   Net cash flow   = total income - total expenses
 *   Savings rate %  = net cash flow / total income x 100        (rounded to 2 decimals)
 *   Category share% = category expenses / total expenses x 100  (rounded to 2 decimals)
 */
public class FinancialSummary {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final BigDecimal totalIncome;
    private final BigDecimal totalExpense;
    private final BigDecimal netCashFlow;
    private final BigDecimal savingsRate;
    private final Map<String, BigDecimal> expenseByCategory;  // largest first
    private final int transactionCount;

    private FinancialSummary(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal savingsRate,
                             Map<String, BigDecimal> expenseByCategory, int transactionCount) {
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.netCashFlow = totalIncome.subtract(totalExpense);
        this.savingsRate = savingsRate;
        this.expenseByCategory = Collections.unmodifiableMap(expenseByCategory);
        this.transactionCount = transactionCount;
    }

    /** Builds a summary from any list of transactions (a month, a filter result, or everything). */
    public static FinancialSummary of(List<Transaction> transactions) {
        BigDecimal income = ZERO;
        BigDecimal expense = ZERO;
        Map<String, BigDecimal> byCategory = new HashMap<>();

        for (Transaction t : transactions) {
            if (t.isIncome()) {
                income = income.add(t.getAmount());
            } else {
                expense = expense.add(t.getAmount());
                byCategory.merge(t.getCategory(), t.getAmount(), BigDecimal::add);
            }
        }

        BigDecimal savingsRate = ZERO;
        if (income.signum() > 0) {
            savingsRate = income.subtract(expense).multiply(HUNDRED).divide(income, 2, RoundingMode.HALF_UP);
        }

        // Sort categories from biggest spending to smallest (ties sorted by name)
        Map<String, BigDecimal> sorted = new LinkedHashMap<>();
        byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));

        return new FinancialSummary(income, expense, savingsRate, sorted, transactions.size());
    }

    /** Percentage of total expenses spent on one category, e.g. 45.25 */
    public BigDecimal percentageOf(String category) {
        BigDecimal amount = expenseByCategory.getOrDefault(category, ZERO);
        if (totalExpense.signum() == 0) {
            return ZERO;
        }
        return amount.multiply(HUNDRED).divide(totalExpense, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public BigDecimal getTotalExpense() {
        return totalExpense;
    }

    public BigDecimal getNetCashFlow() {
        return netCashFlow;
    }

    public BigDecimal getSavingsRate() {
        return savingsRate;
    }

    public Map<String, BigDecimal> getExpenseByCategory() {
        return expenseByCategory;
    }

    public int getTransactionCount() {
        return transactionCount;
    }
}
