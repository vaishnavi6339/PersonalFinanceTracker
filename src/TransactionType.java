import java.util.List;

/**
 * TransactionType.java
 * The two kinds of transaction. Each type has its own list of categories.
 * An enum is used so only these two values are ever possible.
 */
public enum TransactionType {

    INCOME("Income", List.of(
            "Salary", "Freelance", "Business", "Investment", "Gift", "Other Income")),

    EXPENSE("Expense", List.of(
            "Food", "Rent", "Transport", "Shopping", "Bills & Utilities",
            "Health", "Education", "Entertainment", "Other Expense"));

    private final String displayName;
    private final List<String> categories;

    TransactionType(String displayName, List<String> categories) {
        this.displayName = displayName;
        this.categories = categories;
    }

    /** Categories that belong to this type (read-only list). */
    public List<String> getCategories() {
        return categories;
    }

    /** Shown in the GUI, e.g. "Income" instead of "INCOME". */
    @Override
    public String toString() {
        return displayName;
    }
}
