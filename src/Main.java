import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Main.java
 * Entry point of the Personal Finance Tracker.
 * 1. Loads saved transactions from data/transactions.csv (created automatically if missing).
 * 2. Opens the Swing window on the Event Dispatch Thread.
 */
public class Main {

    private static final Path DATA_FILE = Path.of("data", "transactions.csv");

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // If this fails, Swing simply uses its default look and feel
        }

        SwingUtilities.invokeLater(() -> {
            TransactionStorage storage = new TransactionStorage(DATA_FILE);
            FinanceService service;
            try {
                service = new FinanceService(storage);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not read the data file:\n" + DATA_FILE.toAbsolutePath() + "\n\nDetails: " + e.getMessage(),
                        "File Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (storage.getSkippedLines() > 0) {
                JOptionPane.showMessageDialog(null,
                        storage.getSkippedLines() + " damaged line(s) in the data file were skipped.\n"
                                + "All other transactions were loaded normally.",
                        "Data Warning", JOptionPane.WARNING_MESSAGE);
            }

            new FinanceTrackerGUI(service).setVisible(true);
        });
    }
}
