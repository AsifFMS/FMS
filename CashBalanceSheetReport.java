import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class CashBalanceSheetReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;

    // Date fields
    private JTextField fromDateField;
    private JTextField toDateField;

    // Report display
    private JTextArea reportArea;
    private JTable detailTable;
    private DefaultTableModel tableModel;

    // Summary labels
    private JLabel openingBalanceLabel;
    private JLabel totalReceiptsLabel;
    private JLabel totalPaymentsLabel;
    private JLabel closingBalanceLabel;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public CashBalanceSheetReport(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Cash Balance Sheet Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
        setDefaultDates();
    }

    private void initializeForm() {
        setSize(1200, 750);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Header panel with date selection
        JPanel headerPanel = createHeaderPanel();

        // Summary panel
        JPanel summaryPanel = createSummaryPanel();

        // Detail table panel
        JPanel detailPanel = createDetailPanel();

        // Button panel
        JPanel buttonPanel = createButtonPanel();

        // Top panel (header + summary)
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBackground(Color.WHITE);
        topPanel.add(headerPanel, BorderLayout.NORTH);
        topPanel.add(summaryPanel, BorderLayout.CENTER);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(detailPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout(10, 10));
        headerPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Report Period Selection",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 13),
            Color.BLACK));
        headerPanel.setBackground(Color.WHITE);

        // Company info
        JPanel companyPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        companyPanel.setBackground(Color.WHITE);
        JLabel companyLabel = new JLabel("Company: " + currentCompanyName + " (" + currentCompanyCode + ")");
        companyLabel.setFont(new Font("Arial", Font.BOLD, 14));
        companyPanel.add(companyLabel);

        // Date selection panel
        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        datePanel.setBackground(Color.WHITE);

        JLabel fromLabel = new JLabel("From Date:");
        fromLabel.setFont(new Font("Arial", Font.BOLD, 12));
        datePanel.add(fromLabel);

        fromDateField = new JTextField(12);
        fromDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        datePanel.add(fromDateField);

        datePanel.add(Box.createHorizontalStrut(20));

        JLabel toLabel = new JLabel("To Date:");
        toLabel.setFont(new Font("Arial", Font.BOLD, 12));
        datePanel.add(toLabel);

        toDateField = new JTextField(12);
        toDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        datePanel.add(toDateField);

        datePanel.add(Box.createHorizontalStrut(20));

        JButton generateButton = new JButton("Generate Report");
        generateButton.setFont(new Font("Arial", Font.BOLD, 13));
        generateButton.setBackground(new Color(34, 139, 34));
        generateButton.setForeground(Color.WHITE);
        generateButton.addActionListener(e -> generateReport());
        datePanel.add(generateButton);

        headerPanel.add(companyPanel, BorderLayout.NORTH);
        headerPanel.add(datePanel, BorderLayout.CENTER);

        return headerPanel;
    }

    private JPanel createSummaryPanel() {
        JPanel summaryPanel = new JPanel(new GridLayout(2, 4, 15, 10));
        summaryPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Cash Balance Summary",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 13),
            Color.BLACK));
        summaryPanel.setBackground(Color.WHITE);
        summaryPanel.setBorder(BorderFactory.createCompoundBorder(
            summaryPanel.getBorder(),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)));

        // Row 1 - Labels
        JLabel lblOpening = new JLabel("Opening Balance:", JLabel.CENTER);
        lblOpening.setFont(new Font("Arial", Font.BOLD, 12));
        summaryPanel.add(lblOpening);

        JLabel lblReceipts = new JLabel("Total Receipts (+):", JLabel.CENTER);
        lblReceipts.setFont(new Font("Arial", Font.BOLD, 12));
        summaryPanel.add(lblReceipts);

        JLabel lblPayments = new JLabel("Total Payments (-):", JLabel.CENTER);
        lblPayments.setFont(new Font("Arial", Font.BOLD, 12));
        summaryPanel.add(lblPayments);

        JLabel lblClosing = new JLabel("Closing Balance:", JLabel.CENTER);
        lblClosing.setFont(new Font("Arial", Font.BOLD, 12));
        summaryPanel.add(lblClosing);

        // Row 2 - Values
        openingBalanceLabel = new JLabel("0.00", JLabel.CENTER);
        openingBalanceLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        openingBalanceLabel.setForeground(new Color(0, 100, 0));
        openingBalanceLabel.setOpaque(true);
        openingBalanceLabel.setBackground(new Color(240, 248, 255));
        openingBalanceLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        summaryPanel.add(openingBalanceLabel);

        totalReceiptsLabel = new JLabel("0.00", JLabel.CENTER);
        totalReceiptsLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        totalReceiptsLabel.setForeground(new Color(0, 128, 0));
        totalReceiptsLabel.setOpaque(true);
        totalReceiptsLabel.setBackground(new Color(240, 255, 240));
        totalReceiptsLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        summaryPanel.add(totalReceiptsLabel);

        totalPaymentsLabel = new JLabel("0.00", JLabel.CENTER);
        totalPaymentsLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        totalPaymentsLabel.setForeground(new Color(178, 34, 34));
        totalPaymentsLabel.setOpaque(true);
        totalPaymentsLabel.setBackground(new Color(255, 240, 240));
        totalPaymentsLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        summaryPanel.add(totalPaymentsLabel);

        closingBalanceLabel = new JLabel("0.00", JLabel.CENTER);
        closingBalanceLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        closingBalanceLabel.setForeground(new Color(0, 0, 139));
        closingBalanceLabel.setOpaque(true);
        closingBalanceLabel.setBackground(new Color(255, 255, 224));
        closingBalanceLabel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        summaryPanel.add(closingBalanceLabel);

        return summaryPanel;
    }

    private JPanel createDetailPanel() {
        JPanel detailPanel = new JPanel(new BorderLayout());
        detailPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Transaction Details",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 13),
            Color.BLACK));
        detailPanel.setBackground(Color.WHITE);

        String[] columns = {"Date", "Type", "Reference", "Description", "Receipts (+)", "Payments (-)", "Balance"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        detailTable = new JTable(tableModel);
        detailTable.setFont(new Font("Monospaced", Font.PLAIN, 11));
        detailTable.setRowHeight(23);
        detailTable.setBackground(Color.WHITE);
        detailTable.setSelectionBackground(new Color(220, 220, 220));

        // Header styling
        JTableHeader header = detailTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 11));
        header.setBackground(new Color(240, 240, 240));

        // Column widths
        detailTable.getColumnModel().getColumn(0).setPreferredWidth(100);  // Date
        detailTable.getColumnModel().getColumn(1).setPreferredWidth(120);  // Type
        detailTable.getColumnModel().getColumn(2).setPreferredWidth(150);  // Reference
        detailTable.getColumnModel().getColumn(3).setPreferredWidth(250);  // Description
        detailTable.getColumnModel().getColumn(4).setPreferredWidth(120);  // Receipts
        detailTable.getColumnModel().getColumn(5).setPreferredWidth(120);  // Payments
        detailTable.getColumnModel().getColumn(6).setPreferredWidth(120);  // Balance

        // Right align amount columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        detailTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
        detailTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);
        detailTable.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(detailTable);
        scrollPane.setBackground(Color.WHITE);

        detailPanel.add(scrollPane, BorderLayout.CENTER);

        return detailPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(Color.WHITE);

        JButton printButton = new JButton("Print Report");
        printButton.setFont(new Font("Arial", Font.BOLD, 13));
        printButton.setBackground(new Color(70, 130, 180));
        printButton.setForeground(Color.WHITE);
        printButton.addActionListener(e -> printReport());

        JButton exportButton = new JButton("Export to Text");
        exportButton.setFont(new Font("Arial", Font.BOLD, 13));
        exportButton.addActionListener(e -> exportReport());

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 13));
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(printButton);
        buttonPanel.add(exportButton);
        buttonPanel.add(closeButton);

        return buttonPanel;
    }

    private void setDefaultDates() {
        // Set default dates - current month (1st to today)
        Date today = new Date();
        fromDateField.setText("01-" + dateFormat.format(today).substring(3));
        toDateField.setText(dateFormat.format(today));
    }

    private void generateReport() {
        String fromDate = fromDateField.getText().trim();
        String toDate = toDateField.getText().trim();

        if (fromDate.isEmpty() || toDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both From Date and To Date!");
            return;
        }

        try {
            // Clear previous data
            tableModel.setRowCount(0);

            // 1. Get Opening Balance (before from date)
            double openingBalance = getOpeningBalance(fromDate);
            openingBalanceLabel.setText(String.format("%.2f", openingBalance));

            // 2. Get all transactions and calculate
            double totalReceipts = 0.0;
            double totalPayments = 0.0;
            double runningBalance = openingBalance;

            // Add opening balance row
            Object[] openingRow = {
                fromDate,
                "OPENING BALANCE",
                "-",
                "Balance brought forward",
                "",
                "",
                String.format("%.2f", openingBalance)
            };
            tableModel.addRow(openingRow);

            // Get cash receipts
            String receiptSql = "SELECT receipt_date, receipt_number, " +
                               "c.cust_name, total_amount, description " +
                               "FROM payment_receipts pr " +
                               "LEFT JOIN customers c ON pr.cust_code = c.cust_code " +
                               "WHERE pr.comp_code = ? " +
                               "AND pr.receipt_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                               "ORDER BY pr.receipt_date, pr.receipt_number";

            PreparedStatement receiptStmt = connection.prepareStatement(receiptSql);
            receiptStmt.setString(1, currentCompanyCode);
            receiptStmt.setString(2, fromDate);
            receiptStmt.setString(3, toDate);
            ResultSet receiptRs = receiptStmt.executeQuery();

            while (receiptRs.next()) {
                String date = dateFormat.format(receiptRs.getDate("receipt_date"));
                String receiptNo = receiptRs.getString("receipt_number");
                String customer = receiptRs.getString("cust_name");
                double amount = receiptRs.getDouble("total_amount");
                String desc = receiptRs.getString("description");

                totalReceipts += amount;
                runningBalance += amount;

                Object[] row = {
                    date,
                    "CASH RECEIPT",
                    receiptNo,
                    (customer != null ? customer : "") + (desc != null ? " - " + desc : ""),
                    String.format("%.2f", amount),
                    "",
                    String.format("%.2f", runningBalance)
                };
                tableModel.addRow(row);
            }
            receiptRs.close();
            receiptStmt.close();

            // Get cash payments/expenses
            String expenseSql = "SELECT e.expense_date, e.expense_id, " +
                               "eh.head_name, e.amount, e.remarks " +
                               "FROM expenses e " +
                               "LEFT JOIN expense_heads eh ON e.head_code = eh.head_code AND e.comp_code = eh.comp_code " +
                               "WHERE e.comp_code = ? " +
                               "AND e.expense_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                               "ORDER BY e.expense_date, e.expense_id";

            PreparedStatement expenseStmt = connection.prepareStatement(expenseSql);
            expenseStmt.setString(1, currentCompanyCode);
            expenseStmt.setString(2, fromDate);
            expenseStmt.setString(3, toDate);
            ResultSet expenseRs = expenseStmt.executeQuery();

            while (expenseRs.next()) {
                String date = dateFormat.format(expenseRs.getDate("expense_date"));
                String expenseId = "EXP-" + expenseRs.getInt("expense_id");
                String headName = expenseRs.getString("head_name");
                double amount = expenseRs.getDouble("amount");
                String remarks = expenseRs.getString("remarks");

                totalPayments += amount;
                runningBalance -= amount;

                Object[] row = {
                    date,
                    "CASH PAYMENT",
                    expenseId,
                    (headName != null ? headName : "") + (remarks != null ? " - " + remarks : ""),
                    "",
                    String.format("%.2f", amount),
                    String.format("%.2f", runningBalance)
                };
                tableModel.addRow(row);
            }
            expenseRs.close();
            expenseStmt.close();

            // Get supplier payments (money paid - reduces cash)
            try {
                String supplierPaymentSql = "SELECT sp.payment_date, sp.payment_id, " +
                                           "s.supplier_name, sp.payment_amount, sp.remarks, sp.invoice_no " +
                                           "FROM supplier_payments sp " +
                                           "LEFT JOIN suppliers s ON sp.supplier_code = s.supplier_code AND sp.comp_code = s.comp_code " +
                                           "WHERE sp.comp_code = ? " +
                                           "AND sp.payment_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                                           "ORDER BY sp.payment_date, sp.payment_id";

                PreparedStatement supplierPaymentStmt = connection.prepareStatement(supplierPaymentSql);
                supplierPaymentStmt.setString(1, currentCompanyCode);
                supplierPaymentStmt.setString(2, fromDate);
                supplierPaymentStmt.setString(3, toDate);
                ResultSet supplierPaymentRs = supplierPaymentStmt.executeQuery();

                while (supplierPaymentRs.next()) {
                    String date = dateFormat.format(supplierPaymentRs.getDate("payment_date"));
                    String paymentId = "SP-" + supplierPaymentRs.getInt("payment_id");
                    String supplierName = supplierPaymentRs.getString("supplier_name");
                    double amount = supplierPaymentRs.getDouble("payment_amount");
                    String remarks = supplierPaymentRs.getString("remarks");
                    String invoiceNo = supplierPaymentRs.getString("invoice_no");

                    totalPayments += amount;
                    runningBalance -= amount;

                    String description = "Payment to: " + (supplierName != null ? supplierName : "");
                    if (invoiceNo != null && !invoiceNo.trim().isEmpty()) {
                        description += " (Inv: " + invoiceNo + ")";
                    }
                    if (remarks != null && !remarks.trim().isEmpty()) {
                        description += " - " + remarks;
                    }

                    Object[] row = {
                        date,
                        "SUPPLIER PAYMENT",
                        paymentId,
                        description,
                        "",
                        String.format("%.2f", amount),
                        String.format("%.2f", runningBalance)
                    };
                    tableModel.addRow(row);
                }
                supplierPaymentRs.close();
                supplierPaymentStmt.close();
            } catch (SQLException ex) {
                // Table might not exist yet - skip supplier payments
                System.err.println("Supplier payments table not found or error: " + ex.getMessage());
            }

            // Get loan taken (money received - adds to cash)
            try {
                String loanTakenSql = "SELECT loan_date, loan_id, party_name, amount, remarks " +
                                     "FROM loan_taken " +
                                     "WHERE comp_code = ? " +
                                     "AND loan_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                                     "ORDER BY loan_date, loan_id";

                PreparedStatement loanTakenStmt = connection.prepareStatement(loanTakenSql);
                loanTakenStmt.setString(1, currentCompanyCode);
                loanTakenStmt.setString(2, fromDate);
                loanTakenStmt.setString(3, toDate);
                ResultSet loanTakenRs = loanTakenStmt.executeQuery();

                while (loanTakenRs.next()) {
                    String date = dateFormat.format(loanTakenRs.getDate("loan_date"));
                    String loanId = "LOAN-" + loanTakenRs.getInt("loan_id");
                    String partyName = loanTakenRs.getString("party_name");
                    double amount = loanTakenRs.getDouble("amount");
                    String remarks = loanTakenRs.getString("remarks");

                    totalReceipts += amount;
                    runningBalance += amount;

                    Object[] row = {
                        date,
                        "LOAN TAKEN",
                        loanId,
                        "From: " + (partyName != null ? partyName : "") + (remarks != null ? " - " + remarks : ""),
                        String.format("%.2f", amount),
                        "",
                        String.format("%.2f", runningBalance)
                    };
                    tableModel.addRow(row);
                }
                loanTakenRs.close();
                loanTakenStmt.close();
            } catch (SQLException ex) {
                // Table might not exist yet
            }

            // Get loan returns (money paid back - reduces cash)
            try {
                String loanReturnSql = "SELECT return_date, return_id, party_name, amount, remarks " +
                                      "FROM loan_return " +
                                      "WHERE comp_code = ? " +
                                      "AND return_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                                      "ORDER BY return_date, return_id";

                PreparedStatement loanReturnStmt = connection.prepareStatement(loanReturnSql);
                loanReturnStmt.setString(1, currentCompanyCode);
                loanReturnStmt.setString(2, fromDate);
                loanReturnStmt.setString(3, toDate);
                ResultSet loanReturnRs = loanReturnStmt.executeQuery();

                while (loanReturnRs.next()) {
                    String date = dateFormat.format(loanReturnRs.getDate("return_date"));
                    String returnId = "LRET-" + loanReturnRs.getInt("return_id");
                    String partyName = loanReturnRs.getString("party_name");
                    double amount = loanReturnRs.getDouble("amount");
                    String remarks = loanReturnRs.getString("remarks");

                    totalPayments += amount;
                    runningBalance -= amount;

                    Object[] row = {
                        date,
                        "LOAN RETURN",
                        returnId,
                        "To: " + (partyName != null ? partyName : "") + (remarks != null ? " - " + remarks : ""),
                        "",
                        String.format("%.2f", amount),
                        String.format("%.2f", runningBalance)
                    };
                    tableModel.addRow(row);
                }
                loanReturnRs.close();
                loanReturnStmt.close();
            } catch (SQLException ex) {
                // Table might not exist yet
            }

            // Add closing balance row
            Object[] closingRow = {
                toDate,
                "CLOSING BALANCE",
                "-",
                "Balance carried forward",
                "",
                "",
                String.format("%.2f", runningBalance)
            };
            tableModel.addRow(closingRow);

            // Update summary labels
            totalReceiptsLabel.setText(String.format("%.2f", totalReceipts));
            totalPaymentsLabel.setText(String.format("%.2f", totalPayments));
            closingBalanceLabel.setText(String.format("%.2f", runningBalance));

            JOptionPane.showMessageDialog(this,
                "Report generated successfully!\n" +
                "Transactions: " + (tableModel.getRowCount() - 2) +
                "\nPeriod: " + fromDate + " to " + toDate,
                "Success",
                JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error generating report: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private double getOpeningBalance(String beforeDate) {
        try {
            // Get the most recent opening balance on or before the from date
            // This ensures we use the opening balance set in the Opening Cash Balance Form
            String sql = "SELECT amount, balance_date FROM opening_cash_balance " +
                        "WHERE comp_code = ? " +
                        "AND balance_date <= TO_DATE(?, 'dd-MM-yyyy') " +
                        "ORDER BY balance_date DESC, balance_id DESC " +
                        "FETCH FIRST 1 ROWS ONLY";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, beforeDate);
            ResultSet rs = stmt.executeQuery();

            double balance = 0.0;
            if (rs.next()) {
                balance = rs.getDouble("amount");
                System.out.println("Opening balance found: " + balance + " dated: " + rs.getDate("balance_date"));
            } else {
                System.out.println("No opening balance found for company: " + currentCompanyCode);
            }

            rs.close();
            stmt.close();
            return balance;

        } catch (SQLException ex) {
            System.out.println("Error getting opening balance: " + ex.getMessage());
            return 0.0;
        }
    }

    private void printReport() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please generate a report first!");
            return;
        }

        StringBuilder report = new StringBuilder();
        report.append("=".repeat(120)).append("\n");
        report.append("CASH BALANCE SHEET REPORT\n");
        report.append("=".repeat(120)).append("\n\n");
        report.append("Company: ").append(currentCompanyName).append(" (").append(currentCompanyCode).append(")\n");
        report.append("Period: ").append(fromDateField.getText()).append(" to ").append(toDateField.getText()).append("\n");
        report.append("Generated: ").append(dateFormat.format(new Date())).append("\n\n");

        report.append("=".repeat(120)).append("\n");
        report.append("SUMMARY\n");
        report.append("=".repeat(120)).append("\n");
        report.append(String.format("Opening Balance:    %15s\n", openingBalanceLabel.getText()));
        report.append(String.format("Total Receipts:   + %15s\n", totalReceiptsLabel.getText()));
        report.append(String.format("Total Payments:   - %15s\n", totalPaymentsLabel.getText()));
        report.append("-".repeat(120)).append("\n");
        report.append(String.format("Closing Balance:    %15s\n", closingBalanceLabel.getText()));
        report.append("=".repeat(120)).append("\n\n");

        report.append("TRANSACTION DETAILS\n");
        report.append("=".repeat(120)).append("\n");
        report.append(String.format("%-12s %-18s %-20s %-35s %15s %15s %15s\n",
            "Date", "Type", "Reference", "Description", "Receipts(+)", "Payments(-)", "Balance"));
        report.append("=".repeat(120)).append("\n");

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            report.append(String.format("%-12s %-18s %-20s %-35s %15s %15s %15s\n",
                tableModel.getValueAt(i, 0),
                tableModel.getValueAt(i, 1),
                tableModel.getValueAt(i, 2),
                truncate(tableModel.getValueAt(i, 3).toString(), 35),
                tableModel.getValueAt(i, 4),
                tableModel.getValueAt(i, 5),
                tableModel.getValueAt(i, 6)));
        }

        report.append("=".repeat(120)).append("\n");

        // Display in a dialog
        JTextArea textArea = new JTextArea(report.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        textArea.setEditable(false);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(1000, 700));

        JOptionPane.showMessageDialog(this, scrollPane, "Cash Balance Sheet Report", JOptionPane.PLAIN_MESSAGE);
    }

    private void exportReport() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please generate a report first!");
            return;
        }

        printReport(); // For now, just show the print dialog
    }

    private String truncate(String str, int maxLength) {
        if (str == null) return "";
        return str.length() > maxLength ? str.substring(0, maxLength - 3) + "..." : str;
    }
}
