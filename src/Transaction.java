import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Transaction.java
 * Model class: one income or expense record.
 *
 * - Fields are private and final (encapsulation + immutability: once created, a record never changes).
 * - Money is stored as BigDecimal, never double, so there are no rounding errors.
 * - The amount is always positive; the type says whether money came in or went out.
 */
public class Transaction {

    private final int id;
    private final LocalDate date;
    private final TransactionType type;
    private final String category;
    private final BigDecimal amount;
    private final String remarks;

    public Transaction(int id, LocalDate date, TransactionType type,
                       String category, BigDecimal amount, String remarks) {
        this.id = id;
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.remarks = remarks == null ? "" : remarks;
    }

    public int getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public TransactionType getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getRemarks() {
        return remarks;
    }

    public boolean isIncome() {
        return type == TransactionType.INCOME;
    }

    /** +amount for income, -amount for expense. Useful for net cash flow. */
    public BigDecimal getSignedAmount() {
        return isIncome() ? amount : amount.negate();
    }

    @Override
    public String toString() {
        return id + " | " + date + " | " + type + " | " + category + " | " + amount + " | " + remarks;
    }
}
