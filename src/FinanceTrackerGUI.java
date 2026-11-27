import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FinanceTrackerGUI.java
 * The colourful Java Swing window (the "view"). It shows the form, the summary cards,
 * the transactions table with filters, and the monthly report with a donut chart.
 * All calculations and file work are done by FinanceService.
 */
public class FinanceTrackerGUI extends JFrame {

    // ---------- Colours and fonts ----------
    static final String FONT = "Segoe UI";
    static final Color BACKGROUND = new Color(243, 245, 251);
    static final Color PURPLE = new Color(106, 17, 203);
    static final Color BLUE = new Color(37, 117, 252);
    static final Color GREEN = new Color(39, 174, 96);
    static final Color RED = new Color(231, 76, 60);
    static final Color ORANGE = new Color(243, 156, 18);
    static final Color TEAL = new Color(22, 160, 133);
    static final Color GREY = new Color(127, 140, 141);
    static final Color TEXT = new Color(44, 62, 80);
    static final Color BORDER = new Color(222, 226, 236);

    private static final String ALL = "All";
    private static final String ALL_TIME = "All time";
    private static final Path EXPORT_FOLDER = Path.of("exports");
    private static final DateTimeFormatter MONTH_NAME = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final FinanceService service;

    // ---------- Add-transaction form ----------
    private final JRadioButton incomeRadio = new JRadioButton("Income");
    private final JRadioButton expenseRadio = new JRadioButton("Expense", true);
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final JTextField amountField = new JTextField();
    private final JTextField remarksField = new JTextField();

    // ---------- Month selector and summary cards ----------
    private final JComboBox<String> monthBox = new JComboBox<>();
    private final List<YearMonth> monthOptions = new ArrayList<>();   // same order as monthBox; null = all time
    private boolean updatingMonthBox;
    private final JLabel incomeValue = new JLabel();
    private final JLabel expenseValue = new JLabel();
    private final JLabel netValue = new JLabel();
    private final JLabel savingsValue = new JLabel();

    // ---------- Transactions tab (filters + table) ----------
    private final JTextField fromField = new JTextField(9);
    private final JTextField toField = new JTextField(9);
    private final JComboBox<String> filterCategoryBox = new JComboBox<>();
    private final JComboBox<Object> filterTypeBox =
            new JComboBox<>(new Object[]{ALL, TransactionType.INCOME, TransactionType.EXPENSE});
    private final JLabel recordInfo = new JLabel();
    private final DefaultTableModel transactionModel =
            createTableModel("ID", "Date", "Type", "Category", "Amount", "Remarks");
    private final JTable transactionTable = new JTable(transactionModel);
    private List<Transaction> shownTransactions = new ArrayList<>();

    // ---------- Monthly report tab ----------
    private final JLabel reportTitle = new JLabel();
    private final PieChartPanel pieChart = new PieChartPanel();
    private final DefaultTableModel categoryModel = createTableModel("Category", "Amount Spent", "Share");
    private final JTable categoryTable = new JTable(categoryModel);
    private final DefaultTableModel monthlyModel = createTableModel("Month", "Income", "Expenses", "Net Cash Flow");
    private final JTable monthlyTable = new JTable(monthlyModel);

    public FinanceTrackerGUI(FinanceService service) {
        this.service = service;
        setTitle("Personal Finance Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(BACKGROUND);
        root.add(createHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 14));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 16, 16, 16));
        body.add(createCardsRow(), BorderLayout.NORTH);
        body.add(createFormPanel(), BorderLayout.WEST);
        body.add(createTabs(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        // Fill the filter category list: "All" + every income and expense category
        filterCategoryBox.addItem(ALL);
        for (TransactionType type : TransactionType.values()) {
            type.getCategories().forEach(filterCategoryBox::addItem);
        }

        updateCategoryOptions();
        refreshMonthBox(YearMonth.now());
        refreshSummary();
        applyFilter(false);
    }

    // =====================================================================
    //  Building the screen
    // =====================================================================

    /** Purple-to-blue gradient header with the title and the month selector. */
    private JPanel createHeader() {
        JPanel header = new GradientPanel(PURPLE, BLUE, new BorderLayout());
        header.setBorder(new EmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("Personal Finance Tracker");
        title.setFont(new Font(FONT, Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Track income and expenses, see where your money goes, and export reports");
        subtitle.setFont(new Font(FONT, Font.PLAIN, 14));
        subtitle.setForeground(new Color(230, 225, 255));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);

        JLabel monthLabel = new JLabel("Showing:");
        monthLabel.setFont(new Font(FONT, Font.BOLD, 14));
        monthLabel.setForeground(Color.WHITE);
        monthBox.setFont(new Font(FONT, Font.PLAIN, 14));
        monthBox.setPreferredSize(new Dimension(170, 32));
        monthBox.addActionListener(e -> {
            if (!updatingMonthBox) {
                refreshSummary();
            }
        });

        JPanel monthPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        monthPanel.setOpaque(false);
        monthPanel.add(monthLabel);
        monthPanel.add(monthBox);

        header.add(titles, BorderLayout.WEST);
        header.add(monthPanel, BorderLayout.EAST);
        return header;
    }

    /** Four colourful summary cards. */
    private JPanel createCardsRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.setOpaque(false);
        row.add(createCard("Total Income", incomeValue, new Color(46, 204, 113), GREEN));
        row.add(createCard("Total Expenses", expenseValue, new Color(255, 118, 117), RED));
        row.add(createCard("Net Cash Flow", netValue, new Color(84, 160, 255), BLUE));
        row.add(createCard("Savings Rate", savingsValue, new Color(253, 203, 110), ORANGE));
        return row;
    }

    private JPanel createCard(String title, JLabel valueLabel, Color light, Color dark) {
        JPanel card = new RoundedPanel(light, dark, 18, new BorderLayout(0, 4));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel titleLabel = new JLabel(title.toUpperCase());
        titleLabel.setFont(new Font(FONT, Font.BOLD, 12));
        titleLabel.setForeground(new Color(255, 255, 255, 220));
        valueLabel.setFont(new Font(FONT, Font.BOLD, 24));
        valueLabel.setForeground(Color.WHITE);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    /** Left side: the form for adding a transaction. */
    private JPanel createFormPanel() {
        JPanel panel = new RoundedPanel(Color.WHITE, Color.WHITE, 18, new GridBagLayout());
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));
        panel.setPreferredSize(new Dimension(300, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(4, 0, 4, 0);

        JLabel heading = new JLabel("Add Transaction");
        heading.setFont(new Font(FONT, Font.BOLD, 18));
        heading.setForeground(PURPLE);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 10, 0);
        panel.add(heading, gbc);
        gbc.insets = new Insets(4, 0, 4, 0);

        // Income / Expense choice
        styleRadio(incomeRadio, GREEN);
        styleRadio(expenseRadio, RED);
        ButtonGroup typeGroup = new ButtonGroup();
        typeGroup.add(incomeRadio);
        typeGroup.add(expenseRadio);
        incomeRadio.addActionListener(e -> updateCategoryOptions());
        expenseRadio.addActionListener(e -> updateCategoryOptions());
        JPanel typePanel = new JPanel(new GridLayout(1, 2, 8, 0));
        typePanel.setOpaque(false);
        typePanel.add(incomeRadio);
        typePanel.add(expenseRadio);

        int row = 1;
        row = addField(panel, gbc, row, "Type", typePanel);
        row = addField(panel, gbc, row, "Date (YYYY-MM-DD)", dateField);
        row = addField(panel, gbc, row, "Category", categoryBox);
        row = addField(panel, gbc, row, "Amount (₹)", amountField);
        row = addField(panel, gbc, row, "Remarks (optional)", remarksField);

        // Pressing Enter in the amount or remarks box also adds the transaction
        amountField.addActionListener(e -> addTransaction());
        remarksField.addActionListener(e -> addTransaction());

        JPanel buttons = new JPanel(new GridLayout(3, 1, 0, 8));
        buttons.setOpaque(false);
        buttons.add(createButton("Add Transaction", PURPLE, e -> addTransaction()));
        buttons.add(createButton("Delete Selected", RED, e -> deleteSelectedTransaction()));
        buttons.add(createButton("Clear Form", GREY, e -> clearForm()));
        gbc.gridy = row++;
        gbc.insets = new Insets(16, 0, 4, 0);
        panel.add(buttons, gbc);

        JLabel tip = new JLabel("<html>Tip: click a row in the Transactions table, then press Delete Selected.</html>");
        tip.setFont(new Font(FONT, Font.PLAIN, 12));
        tip.setForeground(GREY);
        gbc.gridy = row++;
        gbc.insets = new Insets(10, 0, 0, 0);
        panel.add(tip, gbc);

        gbc.gridy = row;
        gbc.weighty = 1;
        panel.add(Box.createVerticalGlue(), gbc);
        return panel;
    }

    /** Right side: two tabs, Transactions and Monthly Report. */
    private JTabbedPane createTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font(FONT, Font.BOLD, 14));
        tabs.addTab("  Transactions  ", createTransactionsTab());
        tabs.addTab("  Monthly Report  ", createReportTab());
        return tabs;
    }

    private JPanel createTransactionsTab() {
        // ----- Filter bar (two rows) -----
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterRow.setOpaque(false);
        filterRow.add(smallLabel("From"));
        filterRow.add(styleField(fromField));
        filterRow.add(smallLabel("To"));
        filterRow.add(styleField(toField));
        filterRow.add(smallLabel("Category"));
        filterCategoryBox.setFont(new Font(FONT, Font.PLAIN, 13));
        filterRow.add(filterCategoryBox);
        filterRow.add(smallLabel("Type"));
        filterTypeBox.setFont(new Font(FONT, Font.PLAIN, 13));
        filterRow.add(filterTypeBox);
        fromField.setToolTipText("YYYY-MM-DD (leave empty for no limit)");
        toField.setToolTipText("YYYY-MM-DD (leave empty for no limit)");

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttonRow.setOpaque(false);
        buttonRow.add(createSmallButton("Apply Filter", PURPLE, e -> applyFilter(true)));
        buttonRow.add(createSmallButton("Reset", GREY, e -> resetFilter()));
        buttonRow.add(createSmallButton("Export to CSV", TEAL, e -> exportShownTransactions()));
        recordInfo.setFont(new Font(FONT, Font.PLAIN, 13));
        recordInfo.setForeground(TEXT);
        buttonRow.add(Box.createHorizontalStrut(10));
        buttonRow.add(recordInfo);

        JPanel filterBar = new RoundedPanel(Color.WHITE, Color.WHITE, 14, new GridLayout(2, 1));
        filterBar.setBorder(new EmptyBorder(6, 8, 6, 8));
        filterBar.add(filterRow);
        filterBar.add(buttonRow);

        // ----- Table -----
        styleTable(transactionTable, new TransactionCellRenderer());
        transactionTable.getColumnModel().getColumn(0).setMaxWidth(50);
        transactionTable.getColumnModel().getColumn(1).setPreferredWidth(95);
        transactionTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        transactionTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        transactionTable.getColumnModel().getColumn(5).setPreferredWidth(220);

        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setBackground(BACKGROUND);
        tab.setBorder(new EmptyBorder(10, 0, 0, 0));
        tab.add(filterBar, BorderLayout.NORTH);
        tab.add(scroll(transactionTable), BorderLayout.CENTER);
        return tab;
    }

    private JPanel createReportTab() {
        // ----- Top bar: report title + export button -----
        reportTitle.setFont(new Font(FONT, Font.BOLD, 17));
        reportTitle.setForeground(TEXT);
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.add(reportTitle, BorderLayout.WEST);
        topBar.add(createSmallButton("Export Summary to CSV", TEAL, e -> exportSummary()), BorderLayout.EAST);

        // ----- Donut chart card -----
        JPanel chartCard = new RoundedPanel(Color.WHITE, Color.WHITE, 18, new BorderLayout());
        chartCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        chartCard.add(cardTitle("Spending by Category"), BorderLayout.NORTH);
        chartCard.add(pieChart, BorderLayout.CENTER);

        // ----- Category breakdown card -----
        styleTable(categoryTable, new ReportCellRenderer(true));
        JPanel categoryCard = new RoundedPanel(Color.WHITE, Color.WHITE, 18, new BorderLayout(0, 8));
        categoryCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        categoryCard.add(cardTitle("Category Breakdown"), BorderLayout.NORTH);
        categoryCard.add(scroll(categoryTable), BorderLayout.CENTER);

        JPanel middle = new JPanel(new GridLayout(1, 2, 14, 0));
        middle.setOpaque(false);
        middle.add(chartCard);
        middle.add(categoryCard);

        // ----- Month-by-month totals card -----
        styleTable(monthlyTable, new ReportCellRenderer(false));
        JPanel monthlyCard = new RoundedPanel(Color.WHITE, Color.WHITE, 18, new BorderLayout(0, 8));
        monthlyCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        monthlyCard.add(cardTitle("Monthly Totals"), BorderLayout.NORTH);
        JScrollPane monthlyScroll = scroll(monthlyTable);
        monthlyScroll.setPreferredSize(new Dimension(0, 150));
        monthlyCard.add(monthlyScroll, BorderLayout.CENTER);

        JPanel tab = new JPanel(new BorderLayout(0, 12));
        tab.setBackground(BACKGROUND);
        tab.setBorder(new EmptyBorder(10, 0, 0, 0));
        tab.add(topBar, BorderLayout.NORTH);
        tab.add(middle, BorderLayout.CENTER);
        tab.add(monthlyCard, BorderLayout.SOUTH);
        return tab;
    }

    // =====================================================================
    //  Button actions
    // =====================================================================

    private void addTransaction() {
        try {
            TransactionType type = incomeRadio.isSelected() ? TransactionType.INCOME : TransactionType.EXPENSE;
            LocalDate date = FinanceService.parseDate(dateField.getText(), "Date");
            String category = (String) categoryBox.getSelectedItem();
            BigDecimal amount = FinanceService.parseAmount(amountField.getText());

            service.addTransaction(date, type, category, amount, remarksField.getText());

            showInfo(type + " of " + Money.format(amount) + " (" + category + ") added successfully.");
            amountField.setText("");
            remarksField.setText("");
            amountField.requestFocus();
            refreshEverything(YearMonth.from(date));   // jump the cards to the month just added
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("Could not save the transaction to the file.\n\nDetails: " + e.getMessage());
        }
    }

    private void deleteSelectedTransaction() {
        int row = transactionTable.getSelectedRow();
        if (row == -1) {
            showError("Please click a transaction in the Transactions table first, then press Delete Selected.");
            return;
        }
        int id = (int) transactionModel.getValueAt(row, 0);
        String description = transactionModel.getValueAt(row, 1) + "  |  " + transactionModel.getValueAt(row, 3)
                + "  |  " + transactionModel.getValueAt(row, 4);

        int choice = JOptionPane.showConfirmDialog(this,
                "Delete this transaction?\n\n" + description,
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.deleteTransaction(id);
            showInfo("Transaction deleted.");
            refreshEverything(selectedMonth());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("Could not update the file.\n\nDetails: " + e.getMessage());
        }
    }

    private void clearForm() {
        dateField.setText(LocalDate.now().toString());
        amountField.setText("");
        remarksField.setText("");
        expenseRadio.setSelected(true);
        updateCategoryOptions();
        transactionTable.clearSelection();
        amountField.requestFocus();
    }

    /** Applies the filters. showErrors=false is used during automatic refreshes. */
    private void applyFilter(boolean showErrors) {
        try {
            LocalDate from = fromField.getText().isBlank() ? null : FinanceService.parseDate(fromField.getText(), "'From' date");
            LocalDate to = toField.getText().isBlank() ? null : FinanceService.parseDate(toField.getText(), "'To' date");
            String category = ALL.equals(filterCategoryBox.getSelectedItem()) ? null : (String) filterCategoryBox.getSelectedItem();
            Object typeChoice = filterTypeBox.getSelectedItem();
            TransactionType type = typeChoice instanceof TransactionType ? (TransactionType) typeChoice : null;

            shownTransactions = service.filter(from, to, category, type);
        } catch (IllegalArgumentException e) {
            if (showErrors) {
                showError(e.getMessage());
                return;
            }
            shownTransactions = service.getAllTransactions();
        }

        transactionModel.setRowCount(0);
        for (Transaction t : shownTransactions) {
            String sign = t.isIncome() ? "+ " : "- ";
            transactionModel.addRow(new Object[]{t.getId(), t.getDate().toString(), t.getType().toString(),
                    t.getCategory(), sign + Money.format(t.getAmount()), t.getRemarks()});
        }

        FinancialSummary summary = FinancialSummary.of(shownTransactions);
        recordInfo.setText(shownTransactions.size() + " records   |   In: " + Money.format(summary.getTotalIncome())
                + "   Out: " + Money.format(summary.getTotalExpense())
                + "   Net: " + Money.format(summary.getNetCashFlow()));
    }

    private void resetFilter() {
        fromField.setText("");
        toField.setText("");
        filterCategoryBox.setSelectedIndex(0);
        filterTypeBox.setSelectedIndex(0);
        applyFilter(false);
    }

    private void exportShownTransactions() {
        if (shownTransactions.isEmpty()) {
            showError("There are no transactions in the table to export.");
            return;
        }
        try {
            Path file = service.exportTransactions(shownTransactions, EXPORT_FOLDER);
            showExportDone(file, shownTransactions.size() + " transactions exported.");
        } catch (IOException e) {
            showError("Could not export the file.\n\nDetails: " + e.getMessage());
        }
    }

    private void exportSummary() {
        try {
            Path file = service.exportMonthlySummary(selectedMonth(), EXPORT_FOLDER);
            showExportDone(file, "Financial summary for " + monthLabel(selectedMonth()) + " exported.");
        } catch (IOException e) {
            showError("Could not export the file.\n\nDetails: " + e.getMessage());
        }
    }

    // =====================================================================
    //  Refreshing what is shown
    // =====================================================================

    /** Reloads the month list, cards, report and table after data changes. */
    private void refreshEverything(YearMonth monthToShow) {
        refreshMonthBox(monthToShow);
        refreshSummary();
        applyFilter(false);
    }

    /** Rebuilds the month drop-down: "All time" + every month with data. */
    private void refreshMonthBox(YearMonth monthToSelect) {
        updatingMonthBox = true;
        monthBox.removeAllItems();
        monthOptions.clear();

        monthBox.addItem(ALL_TIME);
        monthOptions.add(null);
        for (YearMonth month : service.getMonths()) {
            monthBox.addItem(monthLabel(month));
            monthOptions.add(month);
        }
        int index = monthOptions.indexOf(monthToSelect);
        monthBox.setSelectedIndex(index >= 0 ? index : 0);
        updatingMonthBox = false;
    }

    /** Updates the four cards, the donut chart and the report tables for the selected month. */
    private void refreshSummary() {
        YearMonth month = selectedMonth();
        FinancialSummary summary = FinancialSummary.of(service.getTransactionsForMonth(month));

        incomeValue.setText(Money.format(summary.getTotalIncome()));
        expenseValue.setText(Money.format(summary.getTotalExpense()));
        netValue.setText(Money.format(summary.getNetCashFlow()));
        savingsValue.setText(summary.getSavingsRate().toPlainString() + " %");

        reportTitle.setText("Report for " + monthLabel(month) + "   (" + summary.getTransactionCount() + " transactions)");
        pieChart.setData(summary.getExpenseByCategory());

        categoryModel.setRowCount(0);
        for (Map.Entry<String, BigDecimal> entry : summary.getExpenseByCategory().entrySet()) {
            categoryModel.addRow(new Object[]{entry.getKey(), Money.format(entry.getValue()),
                    summary.percentageOf(entry.getKey()).toPlainString() + " %"});
        }

        monthlyModel.setRowCount(0);
        for (Map.Entry<YearMonth, FinancialSummary> entry : service.getMonthlyTotals().entrySet()) {
            FinancialSummary s = entry.getValue();
            monthlyModel.addRow(new Object[]{monthLabel(entry.getKey()), Money.format(s.getTotalIncome()),
                    Money.format(s.getTotalExpense()), Money.format(s.getNetCashFlow())});
        }
    }

    /** Shows the right categories for the chosen type (Income or Expense). */
    private void updateCategoryOptions() {
        TransactionType type = incomeRadio.isSelected() ? TransactionType.INCOME : TransactionType.EXPENSE;
        categoryBox.removeAllItems();
        type.getCategories().forEach(categoryBox::addItem);
    }

    private YearMonth selectedMonth() {
        int index = monthBox.getSelectedIndex();
        return index >= 0 && index < monthOptions.size() ? monthOptions.get(index) : null;
    }

    private static String monthLabel(YearMonth month) {
        return month == null ? ALL_TIME : month.format(MONTH_NAME);
    }

    // =====================================================================
    //  Small helpers (avoid repeating code)
    // =====================================================================

    private int addField(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        JLabel jLabel = new JLabel(label);
        jLabel.setFont(new Font(FONT, Font.BOLD, 13));
        jLabel.setForeground(TEXT);
        gbc.gridy = row;
        gbc.insets = new Insets(8, 0, 2, 0);
        panel.add(jLabel, gbc);

        if (field instanceof JTextField) {
            styleField((JTextField) field);
        } else if (field instanceof JComboBox) {
            field.setFont(new Font(FONT, Font.PLAIN, 14));
            field.setPreferredSize(new Dimension(0, 34));
        }
        gbc.gridy = row + 1;
        gbc.insets = new Insets(0, 0, 2, 0);
        panel.add(field, gbc);
        return row + 2;
    }

    private JTextField styleField(JTextField field) {
        field.setFont(new Font(FONT, Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true), new EmptyBorder(5, 8, 5, 8)));
        return field;
    }

    private void styleRadio(JRadioButton radio, Color color) {
        radio.setFont(new Font(FONT, Font.BOLD, 14));
        radio.setForeground(color);
        radio.setOpaque(false);
        radio.setFocusPainted(false);
        radio.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private JButton createButton(String text, Color color, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(new Font(FONT, Font.BOLD, 14));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(0, 38));
        button.addActionListener(action);
        return button;
    }

    private JButton createSmallButton(String text, Color color, ActionListener action) {
        JButton button = createButton(text, color, action);
        button.setFont(new Font(FONT, Font.BOLD, 13));
        button.setPreferredSize(null);
        button.setBorder(new EmptyBorder(7, 14, 7, 14));
        return button;
    }

    private JLabel smallLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT, Font.BOLD, 13));
        label.setForeground(TEXT);
        return label;
    }

    private JLabel cardTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT, Font.BOLD, 15));
        label.setForeground(PURPLE);
        label.setBorder(new EmptyBorder(0, 0, 6, 0));
        return label;
    }

    private static DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;   // the table is for viewing only
            }
        };
    }

    private void styleTable(JTable table, DefaultTableCellRenderer renderer) {
        table.setFont(new Font(FONT, Font.PLAIN, 13));
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(236, 239, 245));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(225, 215, 252));
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, renderer);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
    }

    private JScrollPane scroll(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private void showExportDone(Path file, String message) {
        int choice = JOptionPane.showConfirmDialog(this,
                message + "\n\nSaved to:\n" + file.toAbsolutePath() + "\n\nOpen the exports folder now?",
                "Export Complete", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                Desktop.getDesktop().open(file.toAbsolutePath().getParent().toFile());
            } catch (Exception e) {
                showError("Could not open the folder automatically. Please open it from:\n" + file.toAbsolutePath().getParent());
            }
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check", JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    // =====================================================================
    //  Small custom-painted components and table renderers
    // =====================================================================

    /** A panel painted with a left-to-right colour gradient. */
    private static class GradientPanel extends JPanel {
        private final Color start;
        private final Color end;

        GradientPanel(Color start, Color end, LayoutManager layout) {
            super(layout);
            this.start = start;
            this.end = end;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, start, getWidth(), 0, end));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    /** A panel with rounded corners and a top-to-bottom gradient (same colour twice = plain). */
    private static class RoundedPanel extends JPanel {
        private final Color top;
        private final Color bottom;
        private final int radius;

        RoundedPanel(Color top, Color bottom, int radius, LayoutManager layout) {
            super(layout);
            this.top = top;
            this.bottom = bottom;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), bottom));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (top.equals(Color.WHITE)) {
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Purple table header with white bold text. */
    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setOpaque(true);
            label.setBackground(new Color(94, 53, 177));
            label.setForeground(Color.WHITE);
            label.setFont(new Font(FONT, Font.BOLD, 13));
            label.setBorder(new EmptyBorder(0, 10, 0, 10));
            return label;
        }
    }

    /** Transactions table: zebra rows, green income, red expenses. */
    private static class TransactionCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row, column);
            boolean income = TransactionType.INCOME.toString().equals(String.valueOf(table.getValueAt(row, 2)));

            label.setBorder(new EmptyBorder(0, 10, 0, 10));
            label.setFont(new Font(FONT, Font.PLAIN, 13));
            label.setForeground(TEXT);
            label.setHorizontalAlignment(SwingConstants.LEFT);
            if (!selected) {
                label.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 249, 253));
            }
            if (column == 2 || column == 4) {
                label.setForeground(income ? GREEN : RED);
                label.setFont(new Font(FONT, Font.BOLD, 13));
            }
            if (column == 4) {
                label.setHorizontalAlignment(SwingConstants.RIGHT);
            }
            return label;
        }
    }

    /** Report tables: zebra rows, coloured dots for categories, green/red net values. */
    private static class ReportCellRenderer extends DefaultTableCellRenderer {
        private final boolean showColourDots;

        ReportCellRenderer(boolean showColourDots) {
            this.showColourDots = showColourDots;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row, column);
            label.setBorder(new EmptyBorder(0, 10, 0, 10));
            label.setFont(new Font(FONT, column == 0 ? Font.BOLD : Font.PLAIN, 13));
            label.setForeground(TEXT);
            label.setIcon(null);
            label.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            if (!selected) {
                label.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 249, 253));
            }
            if (showColourDots && column == 0) {
                label.setIcon(new DotIcon(PieChartPanel.colorFor(row)));
                label.setIconTextGap(10);
            }
            if (!showColourDots && column == 1) {
                label.setForeground(GREEN);
            }
            if (!showColourDots && column == 2) {
                label.setForeground(RED);
            }
            if (!showColourDots && column == 3) {
                boolean negative = String.valueOf(value).startsWith("-");
                label.setForeground(negative ? RED : BLUE);
                label.setFont(new Font(FONT, Font.BOLD, 13));
            }
            return label;
        }
    }

    /** A small coloured circle shown next to each category (matches the donut colours). */
    private static class DotIcon implements Icon {
        private final Color color;

        DotIcon(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(x, y, 12, 12);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }
}
