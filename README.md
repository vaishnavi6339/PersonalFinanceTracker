# Personal Finance Tracker

A colourful desktop **Personal Finance Tracker** built with **Java Swing**. It records income and expenses, calculates monthly totals, net cash flow and category-wise spending percentages, filters the transaction history, and exports financial summaries to CSV files that open in Excel.

> CodeNova Java Programming Internship (Batch 02): **Task 2, Personal Finance Tracker**

![Dashboard](screenshots/dashboard.png)

---

## Features

| Feature | Description |
|---|---|
| Add transactions | Record income or expense with **date**, **category**, **amount** and **remarks** |
| Summary cards | Total Income, Total Expenses, Net Cash Flow and Savings Rate for the selected month (or all time) |
| Monthly report | Colourful **donut chart** of spending by category, a category breakdown with **percentages**, and a month-by-month totals table |
| Filter | Filter the history by **date range** (From / To), **category** and **type** |
| Export to CSV | Export the **monthly financial summary** or the **filtered transactions** to CSV (opens in Excel, Google Sheets, LibreOffice) |
| Delete | Select a row and delete it (with a confirmation dialog) |
| Persistent storage | All transactions are saved to `data/transactions.csv` and loaded automatically on start-up |
| Validation | Clear error messages for empty or invalid amounts, more than 2 decimals, invalid dates and wrong date ranges |

## Technologies Used

- **Java 17+** (tested with JDK 21)
- **Java Swing** for the GUI; the donut chart is drawn with **Java 2D** (no chart library)
- **`java.math.BigDecimal`** for all money calculations
- **`java.time`** (`LocalDate`, `YearMonth`) for dates and months
- **NIO.2 File API** (`java.nio.file.Files`, `Path`) for reading, saving and exporting files
- **Java Collections and Streams** (`ArrayList`, `Map`, `TreeMap`, `stream().filter()`)

**No external libraries or JAR files are needed.**

## Project Structure

```
PersonalFinanceTracker/
├── src/
│   ├── Main.java                 # Entry point: loads data and opens the window
│   ├── Transaction.java          # Model: one income/expense record (immutable)
│   ├── TransactionType.java      # Enum: INCOME / EXPENSE and their categories
│   ├── FinancialSummary.java     # Calculations: totals, net cash flow, percentages
│   ├── FinanceService.java       # Service: validation, add/delete, filters, CSV export
│   ├── TransactionStorage.java   # Storage: saves/loads data/transactions.csv with NIO.2
│   ├── CsvUtil.java              # Helper: safe CSV reading/writing (commas, quotes)
│   ├── Money.java                # Helper: formats amounts as ₹ for display
│   ├── PieChartPanel.java        # View: colourful donut chart (Java 2D)
│   └── FinanceTrackerGUI.java    # View: the Swing window, cards, tables, buttons
├── data/
│   └── transactions.csv          # Sample transaction log (42 records, Sep–Nov 2026)
├── sample-output/
│   └── summary_2026-11.csv       # Sample exported financial summary
├── screenshots/
├── .gitignore
└── README.md
```

The design separates responsibilities: **Model** (`Transaction`, `TransactionType`, `FinancialSummary`), **Service** (`FinanceService`), **Storage** (`TransactionStorage`, `CsvUtil`) and **View** (`FinanceTrackerGUI`, `PieChartPanel`).

## Mathematical Approach

### 1. Why BigDecimal instead of double
`double` stores numbers in binary, so many decimal values cannot be stored exactly:

```
double:      0.10 + 0.20 = 0.30000000000000004   ❌
BigDecimal:  0.10 + 0.20 = 0.30                  ✅
```

For money, even tiny errors add up. Every amount in this app is a `BigDecimal` with **2 decimal places** (rupees and paise). Amounts with more than 2 decimals are rejected at input.

### 2. Formulas

| Value | Formula |
|---|---|
| Total Income | Σ amounts of all INCOME transactions |
| Total Expenses | Σ amounts of all EXPENSE transactions |
| Net Cash Flow | Total Income − Total Expenses |
| Savings Rate (%) | Net Cash Flow ÷ Total Income × 100 |
| Category Share (%) | Category Expenses ÷ Total Expenses × 100 |

- Division uses `divide(value, 2, RoundingMode.HALF_UP)`: results are rounded to 2 decimal places, with .5 rounded up (normal school rounding).
- If there is no income, the savings rate is shown as 0. If there are no expenses, category shares are 0. This avoids division by zero.
- Because each percentage is rounded separately, the shares can occasionally add up to 99.99% or 100.01%. That's normal rounding behaviour.

### 3. Worked example (November 2026, sample data)

| | Amount (₹) |
|---|---|
| Total Income | 52,000.00 + 1,250.00 + 6,800.00 = **60,050.00** |
| Total Expenses | **29,023.40** |
| Net Cash Flow | 60,050.00 − 29,023.40 = **31,026.60** |
| Savings Rate | 31,026.60 ÷ 60,050.00 × 100 = **51.67 %** |
| Rent share | 14,000.00 ÷ 29,023.40 × 100 = **48.24 %** |

### 4. Monthly totals
Each transaction's date is converted to a `YearMonth` (for example, 2026-11-15 becomes 2026-11). Transactions are grouped by month, and the formulas above are applied to each group.

### 5. Filters
A transaction is shown only if it matches **all** selected conditions:
- `date >= From` (if From is given) and `date <= To` (if To is given). Both dates are **inclusive**.
- `category` equals the selected category (unless "All").
- `type` equals the selected type (unless "All").

## Data Storage

- File: `data/transactions.csv` (created automatically if it does not exist)
- Format:
  ```
  id,date,type,category,amount,remarks
  1,2026-09-01,INCOME,Salary,52000.00,September salary
  3,2026-09-03,EXPENSE,Food,2350.50,"Groceries, vegetables and milk"
  ```
- Values containing commas or quotes are wrapped in quotes (standard CSV), so remarks like `Groceries, vegetables` are stored safely.
- **Safe saving:** the app writes to a temporary file first, then replaces the real file in one step. If the app is closed while saving, the existing data is not corrupted.
- **Damaged lines:** if a line in the file is invalid, it is skipped with a warning and all other records still load.
- No passwords, API keys or secrets are used.

## How to Run

### Requirements
- **JDK 17 or newer**. Check with `java -version`. (Free download: [Eclipse Temurin](https://adoptium.net))

### Option A: VS Code
1. Install the **Extension Pack for Java** (Microsoft).
2. **File → Open Folder** and select the `PersonalFinanceTracker` folder (the one that contains `src` and `data`).
3. Open `src/Main.java` and press **Ctrl + F5** (Run Without Debugging).

### Option B: IntelliJ IDEA
1. **File → Open** and select the `PersonalFinanceTracker` folder.
2. Right-click `src` → **Mark Directory as → Sources Root**.
3. Open `Main.java` and click the green ▶ Run button.

### Option C: Command line
Run these from inside the `PersonalFinanceTracker` folder:

```bash
javac -d out src/*.java
java -cp out Main
```
(On Windows Command Prompt you can also use `src\*.java`.)

> Always run from the project folder, so the app finds `data/transactions.csv`.

## How to Use

1. **Add:** choose **Income** or **Expense**, check the date, pick a category, enter the amount (and optional remarks), then click **Add Transaction**.
2. **Choose a month:** use **Showing:** at the top right to change the summary cards and report.
3. **Filter:** in the **Transactions** tab, enter From/To dates (YYYY-MM-DD) and/or choose a category and type, then click **Apply Filter**. Click **Reset** to show everything.
4. **Monthly Report:** open the **Monthly Report** tab to see the donut chart, category percentages and monthly totals.
5. **Export:** click **Export to CSV** (filtered transactions) or **Export Summary to CSV** (monthly report). Files are saved in the `exports/` folder.
6. **Delete:** click a row in the Transactions table, then click **Delete Selected** and confirm.

## Testing Checklist

| # | Test | Expected result |
|---|---|---|
| 1 | Start the app | 42 sample transactions load; cards show November 2026 |
| 2 | Add an expense of `250.75` (Food) | Success message; row appears in red; cards update |
| 3 | Add an income of `5000` (Freelance) | Row appears in green; Net Cash Flow increases |
| 4 | Amount `abc`, `0`, `-5` or `10.555` | Clear error message; nothing saved |
| 5 | Date `2026-02-30` or `27/11/2026` | "Date must be a real date in the format YYYY-MM-DD" |
| 6 | Filter From `2026-10-01`, To `2026-10-31` | Only October transactions (14 records) |
| 7 | Filter Category `Food` | Only Food rows (9 in the sample data) |
| 8 | From date after To date | Error message |
| 9 | Monthly Report tab | Donut chart and percentages (Nov: Rent 48.24 %) |
| 10 | Export Summary to CSV, open it in Excel | Columns line up; amounts are numbers |
| 11 | Delete a row | Confirmation, then the row disappears |
| 12 | Close and reopen the app | All changes are still there |

## Sample Files

- **Transaction log:** [`data/transactions.csv`](data/transactions.csv), 42 transactions from September to November 2026
- **Exported summary:** [`sample-output/summary_2026-11.csv`](sample-output/summary_2026-11.csv), created by the app's **Export Summary to CSV** button

## Screenshots

### Transactions dashboard
![Dashboard](screenshots/dashboard.png)

### Monthly report with donut chart
![Monthly report](screenshots/monthly-report.png)

## Demo Video
[Watch the demo](https://1drv.ms/v/c/7ccdc1e2e7b639fb/IQBzQZffHJeDS582HvovGreEAa-iY5E9Aq8U-fLkYNN7YPk?e=oYWhJ2)

## Author

*Vaishnavi K* – CodeNova Java Programming Intern
