import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * PieChartPanel.java
 * Draws a colourful donut chart of spending by category using plain Java 2D graphics
 * (no external chart library needed).
 */
public class PieChartPanel extends JPanel {

    /** Colours used for categories, in order: biggest category gets the first colour. */
    public static final Color[] PALETTE = {
            new Color(231, 76, 60),    // red
            new Color(52, 152, 219),   // blue
            new Color(46, 204, 113),   // green
            new Color(155, 89, 182),   // purple
            new Color(241, 196, 15),   // yellow
            new Color(230, 126, 34),   // orange
            new Color(26, 188, 156),   // teal
            new Color(232, 67, 147),   // pink
            new Color(52, 73, 94)      // dark blue
    };

    private Map<String, BigDecimal> data = new LinkedHashMap<>();
    private BigDecimal total = BigDecimal.ZERO;

    public PieChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(320, 300));
    }

    public static Color colorFor(int index) {
        return PALETTE[index % PALETTE.length];
    }

    /** Gives the chart new data (category -> amount) and redraws it. */
    public void setData(Map<String, BigDecimal> newData) {
        data = new LinkedHashMap<>(newData);
        total = BigDecimal.ZERO;
        for (BigDecimal value : data.values()) {
            total = total.add(value);
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int size = Math.max(60, Math.min(getWidth(), getHeight()) - 30);
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;
        int ringWidth = Math.max(22, size / 5);

        if (total.signum() == 0) {
            // Empty state: a light grey ring
            g2.setColor(new Color(225, 228, 235));
            g2.setStroke(new BasicStroke(ringWidth));
            g2.drawOval(x + ringWidth / 2, y + ringWidth / 2, size - ringWidth, size - ringWidth);
            drawCentreText(g2, "No expenses", "for this period");
            g2.dispose();
            return;
        }

        // Draw one slice per category, starting at the top (90 degrees), going clockwise
        double startAngle = 90;
        int index = 0;
        int remaining = data.size();
        for (BigDecimal value : data.values()) {
            remaining--;
            double sweep = remaining == 0
                    ? -(360 - (90 - startAngle))                         // last slice closes the circle exactly
                    : -360.0 * value.doubleValue() / total.doubleValue(); // drawing only, not money maths
            g2.setColor(colorFor(index++));
            g2.fillArc(x, y, size, size, (int) Math.round(startAngle), (int) Math.round(sweep) - 1);
            startAngle += sweep;
        }

        // Cut out the middle to make a donut
        g2.setColor(Color.WHITE);
        g2.fillOval(x + ringWidth, y + ringWidth, size - 2 * ringWidth, size - 2 * ringWidth);

        drawCentreText(g2, "Total spent", Money.format(total));
        g2.dispose();
    }

    private void drawCentreText(Graphics2D g2, String smallText, String bigText) {
        int centreX = getWidth() / 2;
        int centreY = getHeight() / 2;

        g2.setFont(new Font(FinanceTrackerGUI.FONT, Font.PLAIN, 13));
        g2.setColor(new Color(127, 140, 141));
        FontMetrics small = g2.getFontMetrics();
        g2.drawString(smallText, centreX - small.stringWidth(smallText) / 2, centreY - 6);

        g2.setFont(new Font(FinanceTrackerGUI.FONT, Font.BOLD, 17));
        g2.setColor(new Color(44, 62, 80));
        FontMetrics big = g2.getFontMetrics();
        g2.drawString(bigText, centreX - big.stringWidth(bigText) / 2, centreY + 16);
    }
}
