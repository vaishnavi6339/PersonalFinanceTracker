import java.util.ArrayList;
import java.util.List;

/**
 * CsvUtil.java
 * Small helper for reading and writing CSV (comma-separated values) lines.
 *
 * Rule used (standard CSV): if a value contains a comma, a double quote or a line break,
 * it is wrapped in double quotes, and any double quote inside it is written twice ("").
 * Example:  Groceries, vegetables   ->   "Groceries, vegetables"
 */
public final class CsvUtil {

    private CsvUtil() {
        // Utility class: no objects needed
    }

    /** Makes one value safe to put in a CSV line. */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Joins values into one CSV line, escaping each one. */
    public static String toLine(String... values) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(escape(values[i]));
        }
        return line.toString();
    }

    /** Splits one CSV line into its values, understanding quoted values. */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    boolean doubledQuote = i + 1 < line.length() && line.charAt(i + 1) == '"';
                    if (doubledQuote) {
                        current.append('"');   // "" inside quotes means one real quote
                        i++;
                    } else {
                        inQuotes = false;      // closing quote
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;               // opening quote
            } else if (c == ',') {
                fields.add(current.toString()); // end of a value
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
