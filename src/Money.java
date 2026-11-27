import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Money.java
 * Formats amounts as Indian Rupees for display, e.g. 125000.5 -> ₹125,000.50
 * (Only used for showing values on screen. Calculations always use BigDecimal.)
 */
public final class Money {

    private static final Locale INDIA = Locale.forLanguageTag("en-IN");

    private Money() {
    }

    public static String format(BigDecimal amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(INDIA);
        return formatter.format(amount);
    }
}
