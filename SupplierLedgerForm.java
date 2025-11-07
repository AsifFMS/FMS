import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class SupplierLedgerForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // UI Components
    private JComboBox<String> supplierCombo;
    private JTextField fromDateField, toDateField;
    private JTable ledgerTable;
    private DefaultTableModel tableModel;
    private JLabel openingBalanceLabel, closingBalanceLabel;
    private JLabel totalInvoiceLabel, totalPaymentLabel;
    private JButton loadButton, printButton, exportButton;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
    private SimpleDateFormat displayFormat = new SimpleDateFormat("dd-MMM-yyyy");

    public SupplierLedgerForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Supplier Ledger - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;

        // Check permissions before initializing
        if (!checkUserPermissions()) {
            return;
        }

        initializeForm();
        loadSuppliers();
    }

    private void initializeForm() {
        setSize(1400, 800);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Filter panel
        JPanel filterPanel = createFilterPanel();

        // Table panel
        JPanel tablePanel = createTablePanel();

        // Summary panel
        JPanel summaryPanel = createSummaryPanel();

        // Button panel
        JPanel buttonPanel = createButtonPanel();

        mainPanel.add(filterPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(summaryPanel, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        // Set default dates (current month)
        setDefaultDates();
    }

    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Filter Options",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        filterPanel.setBackground(Color.WHITE);

        // Row 1 - Supplier selection
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row1.setBackground(Color.WHITE);

        JLabel supplierLabel = new JLabel("Select Supplier:");
        supplierLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row1.add(supplierLabel);

        supplierCombo = new JComboBox<>();
        supplierCombo.setPreferredSize(new Dimension(400, 25));
        supplierCombo.setFont(new Font("Arial", Font.PLAIN, 12));
        row1.add(supplierCombo);

        // Row 2 - Date range
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row2.setBackground(Color.WHITE);

        JLabel fromLabel = new JLabel("From Date:");
        fromLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(fromLabel);

        fromDateField = new JTextField(12);
        fromDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        row2.add(fromDateField);

        JLabel toLabel = new JLabel("To Date:");
        toLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(toLabel);

        toDateField = new JTextField(12);
        toDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        row2.add(toDateField);

        // Row 3 - Load button
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row3.setBackground(Color.WHITE);

        loadButton = new JButton("Load Ledger");
        loadButton.setFont(new Font("Arial", Font.BOLD, 13));
        loadButton.setBackground(new Color(50, 150, 50));
        loadButton.setForeground(Color.WHITE);
        loadButton.addActionListener(e -> loadLedger());
        row3.add(loadButton);

        JButton clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.BOLD, 13));
        clearButton.addActionListener(e -> clearLedger());
        row3.add(clearButton);

        filterPanel.add(row1);
        filterPanel.add(row2);
        filterPanel.add(row3);

        return filterPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Ledger Entries",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        // Table columns
        String[] columns = {"Date", "Supplier Inv No", "Invoice Amount", "Payments", "Payment Remarks", "Balance"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Read-only table
            }
        };

        ledgerTable = new JTable(tableModel);
        ledgerTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        ledgerTable.setForeground(Color.BLACK);
        ledgerTable.setBackground(Color.WHITE);
        ledgerTable.setGridColor(Color.LIGHT_GRAY);
        ledgerTable.setShowGrid(true);
        ledgerTable.setRowHeight(25);
        ledgerTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Header styling
        JTableHeader header = ledgerTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 13));
        header.setForeground(Color.BLACK);
        header.setBackground(new Color(240, 240, 240));
        header.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        header.setReorderingAllowed(false);

        // Set column widths
        ledgerTable.getColumnModel().getColumn(0).setPreferredWidth(100); // Date
        ledgerTable.getColumnModel().getColumn(1).setPreferredWidth(150); // Inv No
        ledgerTable.getColumnModel().getColumn(2).setPreferredWidth(120); // Invoice Amount
        ledgerTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Payments
        ledgerTable.getColumnModel().getColumn(4).setPreferredWidth(250); // Remarks
        ledgerTable.getColumnModel().getColumn(5).setPreferredWidth(120); // Balance

        // Right align numeric columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        ledgerTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
        ledgerTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);
        ledgerTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(ledgerTable);
        scrollPane.setBackground(Color.WHITE);
        scrollPane.getViewport().setBackground(Color.WHITE);

        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createSummaryPanel() {
        JPanel summaryPanel = new JPanel(new GridLayout(2, 2, 15, 10));
        summaryPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Summary",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        summaryPanel.setBackground(Color.WHITE);
        summaryPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        // Row 1
        JPanel openingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        openingPanel.setBackground(Color.WHITE);
        JLabel openingLabel = new JLabel("Opening Balance:");
        openingLabel.setFont(new Font("Arial", Font.BOLD, 13));
        openingPanel.add(openingLabel);
        openingBalanceLabel = new JLabel("0.00");
        openingBalanceLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        openingBalanceLabel.setForeground(new Color(0, 100, 0));
        openingPanel.add(openingBalanceLabel);

        JPanel closingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        closingPanel.setBackground(Color.WHITE);
        JLabel closingLabel = new JLabel("Closing Balance:");
        closingLabel.setFont(new Font("Arial", Font.BOLD, 13));
        closingPanel.add(closingLabel);
        closingBalanceLabel = new JLabel("0.00");
        closingBalanceLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        closingBalanceLabel.setForeground(new Color(200, 0, 0));
        closingPanel.add(closingBalanceLabel);

        // Row 2
        JPanel invoicePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        invoicePanel.setBackground(Color.WHITE);
        JLabel invoiceLabel = new JLabel("Total Invoices:");
        invoiceLabel.setFont(new Font("Arial", Font.BOLD, 13));
        invoicePanel.add(invoiceLabel);
        totalInvoiceLabel = new JLabel("0.00");
        totalInvoiceLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalInvoiceLabel.setForeground(new Color(200, 0, 0));
        invoicePanel.add(totalInvoiceLabel);

        JPanel paymentPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        paymentPanel.setBackground(Color.WHITE);
        JLabel paymentLabel = new JLabel("Total Payments:");
        paymentLabel.setFont(new Font("Arial", Font.BOLD, 13));
        paymentPanel.add(paymentLabel);
        totalPaymentLabel = new JLabel("0.00");
        totalPaymentLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalPaymentLabel.setForeground(new Color(0, 100, 0));
        paymentPanel.add(totalPaymentLabel);

        summaryPanel.add(openingPanel);
        summaryPanel.add(closingPanel);
        summaryPanel.add(invoicePanel);
        summaryPanel.add(paymentPanel);

        return summaryPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(Color.WHITE);

        printButton = new JButton("Print Ledger");
        printButton.setFont(new Font("Arial", Font.BOLD, 13));
        printButton.addActionListener(e -> printLedger());

        exportButton = new JButton("Export to CSV");
        exportButton.setFont(new Font("Arial", Font.BOLD, 13));
        exportButton.addActionListener(e -> exportLedger());

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 13));
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(printButton);
        buttonPanel.add(exportButton);
        buttonPanel.add(closeButton);

        return buttonPanel;
    }

    private boolean checkUserPermissions() {
        try {
            // First check if user is ADMIN - ADMINs have access to everything
            String userTypeSql = "SELECT user_type FROM users WHERE username = ?";
            PreparedStatement userTypeStmt = connection.prepareStatement(userTypeSql);
            userTypeStmt.setString(1, currentUsername);
            ResultSet userTypeRs = userTypeStmt.executeQuery();

            if (userTypeRs.next()) {
                String userType = userTypeRs.getString("user_type");
                userTypeRs.close();
                userTypeStmt.close();

                // If ADMIN, grant access without checking permissions
                if ("ADMIN".equals(userType)) {
                    return true;
                }
            } else {
                // User not found in database
                userTypeRs.close();
                userTypeStmt.close();
                JOptionPane.showMessageDialog(this,
                    "❌ Error: User not found in database!\n\n" +
                    "Please contact your system administrator.",
                    "Authentication Error", JOptionPane.ERROR_MESSAGE);
                dispose();
                return false;
            }

            // For non-ADMIN users, check specific permission
            String permSql = "SELECT COUNT(*) FROM user_permissions WHERE username = ? AND permission_code = 'access_supplier_ledger' AND granted = 'Y'";
            PreparedStatement permStmt = connection.prepareStatement(permSql);
            permStmt.setString(1, currentUsername);
            ResultSet permRs = permStmt.executeQuery();
            permRs.next();
            int count = permRs.getInt(1);
            permRs.close();
            permStmt.close();

            if (count == 0) {
                JOptionPane.showMessageDialog(this,
                    "❌ Access Denied!\n\n" +
                    "You don't have permission to access Supplier Ledger.\n" +
                    "Please contact your system administrator.",
                    "Permission Denied", JOptionPane.WARNING_MESSAGE);
                dispose();
                return false;
            }

            return true;

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "❌ Error checking permissions: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
            dispose();
            return false;
        }
    }

    private void setDefaultDates() {
        // Set to current month
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
        fromDateField.setText(dateFormat.format(cal.getTime()));
        toDateField.setText(dateFormat.format(new Date()));
    }

    private void loadSuppliers() {
        try {
            supplierCombo.removeAllItems();
            supplierCombo.addItem("-- Select Supplier --");

            String sql = "SELECT supplier_code, supplier_name FROM suppliers " +
                        "WHERE comp_code = ? AND is_active = 'Y' ORDER BY supplier_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String display = rs.getString("supplier_code") + " - " + rs.getString("supplier_name");
                supplierCombo.addItem(display);
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading suppliers: " + ex.getMessage());
        }
    }

    private void loadLedger() {
        if (supplierCombo.getSelectedIndex() == 0) {
            JOptionPane.showMessageDialog(this, "Please select a supplier!");
            return;
        }

        String selectedSupplier = (String) supplierCombo.getSelectedItem();
        String supplierCode = selectedSupplier.split(" - ")[0];
        String fromDate = fromDateField.getText();
        String toDate = toDateField.getText();

        try {
            tableModel.setRowCount(0);

            // Get opening balance (balance before from_date)
            double openingBalance = getOpeningBalance(supplierCode, fromDate);
            openingBalanceLabel.setText(String.format("%.2f", openingBalance));

            double runningBalance = openingBalance;
            double totalInvoices = 0;
            double totalPayments = 0;

            // Create a combined query for both invoices and payments, ordered by date
            String sql =
                "SELECT * FROM (" +
                "  SELECT pi.inv_date as trans_date, pi.inv_number as inv_no, pi.total_amount as amount, " +
                "         0 as payment, '' as remarks, 'INVOICE' as type " +
                "  FROM purchase_invoices pi " +
                "  WHERE pi.supplier_code = ? AND pi.comp_code = ? " +
                "    AND pi.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                "  UNION ALL " +
                "  SELECT sp.payment_date as trans_date, sp.invoice_no as inv_no, 0 as amount, " +
                "         sp.payment_amount as payment, sp.remarks, 'PAYMENT' as type " +
                "  FROM supplier_payments sp " +
                "  WHERE sp.supplier_code = ? AND sp.comp_code = ? " +
                "    AND sp.payment_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                ") ORDER BY trans_date, type DESC";  // DESC to show PAYMENT before INVOICE on same date

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, supplierCode);
            stmt.setString(2, currentCompanyCode);
            stmt.setString(3, fromDate);
            stmt.setString(4, toDate);
            stmt.setString(5, supplierCode);
            stmt.setString(6, currentCompanyCode);
            stmt.setString(7, fromDate);
            stmt.setString(8, toDate);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Date transDate = rs.getDate("trans_date");
                String invNo = rs.getString("inv_no");
                double invoiceAmount = rs.getDouble("amount");
                double paymentAmount = rs.getDouble("payment");
                String remarks = rs.getString("remarks");

                // Update running balance
                runningBalance += invoiceAmount;  // Invoices increase balance
                runningBalance -= paymentAmount;  // Payments decrease balance

                // Update totals
                totalInvoices += invoiceAmount;
                totalPayments += paymentAmount;

                // Add row to table
                Object[] row = {
                    displayFormat.format(transDate),
                    invNo != null ? invNo : "-",
                    invoiceAmount > 0 ? String.format("%.2f", invoiceAmount) : "-",
                    paymentAmount > 0 ? String.format("%.2f", paymentAmount) : "-",
                    remarks != null ? remarks : "-",
                    String.format("%.2f", runningBalance)
                };
                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

            // Update summary labels
            closingBalanceLabel.setText(String.format("%.2f", runningBalance));
            totalInvoiceLabel.setText(String.format("%.2f", totalInvoices));
            totalPaymentLabel.setText(String.format("%.2f", totalPayments));

            if (tableModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No transactions found for the selected period!");
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading ledger: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private double getOpeningBalance(String supplierCode, String fromDate) {
        try {
            // Calculate opening balance = all invoices minus all payments before fromDate
            String sql =
                "SELECT " +
                "  NVL(SUM(pi.total_amount), 0) - NVL(SUM(sp.payment_amount), 0) as opening_balance " +
                "FROM suppliers s " +
                "LEFT JOIN purchase_invoices pi ON s.supplier_code = pi.supplier_code AND pi.comp_code = s.comp_code " +
                "  AND pi.inv_date < TO_DATE(?, 'dd-MM-yyyy') " +
                "LEFT JOIN supplier_payments sp ON s.supplier_code = sp.supplier_code AND sp.comp_code = s.comp_code " +
                "  AND sp.payment_date < TO_DATE(?, 'dd-MM-yyyy') " +
                "WHERE s.supplier_code = ? AND s.comp_code = ?";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, fromDate);
            stmt.setString(2, fromDate);
            stmt.setString(3, supplierCode);
            stmt.setString(4, currentCompanyCode);

            ResultSet rs = stmt.executeQuery();
            double balance = 0;
            if (rs.next()) {
                balance = rs.getDouble("opening_balance");
            }

            rs.close();
            stmt.close();
            return balance;

        } catch (SQLException ex) {
            ex.printStackTrace();
            return 0;
        }
    }

    private void clearLedger() {
        tableModel.setRowCount(0);
        supplierCombo.setSelectedIndex(0);
        openingBalanceLabel.setText("0.00");
        closingBalanceLabel.setText("0.00");
        totalInvoiceLabel.setText("0.00");
        totalPaymentLabel.setText("0.00");
        setDefaultDates();
    }

    private void printLedger() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No ledger data to print!");
            return;
        }

        String selectedSupplier = (String) supplierCombo.getSelectedItem();

        StringBuilder ledger = new StringBuilder();
        ledger.append("=".repeat(100)).append("\n");
        ledger.append("                    SUPPLIER LEDGER\n");
        ledger.append("=".repeat(100)).append("\n");
        ledger.append("Company: ").append(currentCompanyName).append("\n");
        ledger.append("Supplier: ").append(selectedSupplier).append("\n");
        ledger.append("Period: ").append(fromDateField.getText()).append(" to ").append(toDateField.getText()).append("\n");
        ledger.append("=".repeat(100)).append("\n\n");

        ledger.append("Opening Balance: ").append(openingBalanceLabel.getText()).append("\n\n");

        ledger.append(String.format("%-12s %-20s %15s %15s %-30s %15s\n",
            "Date", "Inv No", "Invoice Amt", "Payment", "Remarks", "Balance"));
        ledger.append("-".repeat(100)).append("\n");

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String date = (String) tableModel.getValueAt(i, 0);
            String invNo = (String) tableModel.getValueAt(i, 1);
            String invAmt = (String) tableModel.getValueAt(i, 2);
            String payment = (String) tableModel.getValueAt(i, 3);
            String remarks = (String) tableModel.getValueAt(i, 4);
            String balance = (String) tableModel.getValueAt(i, 5);

            ledger.append(String.format("%-12s %-20s %15s %15s %-30s %15s\n",
                date, invNo, invAmt, payment,
                remarks.length() > 30 ? remarks.substring(0, 27) + "..." : remarks,
                balance));
        }

        ledger.append("=".repeat(100)).append("\n");
        ledger.append(String.format("Total Invoices: %15s\n", totalInvoiceLabel.getText()));
        ledger.append(String.format("Total Payments: %15s\n", totalPaymentLabel.getText()));
        ledger.append(String.format("Closing Balance: %15s\n", closingBalanceLabel.getText()));
        ledger.append("=".repeat(100)).append("\n");
        ledger.append("\nGenerated on: ").append(new Date()).append("\n");

        JTextArea textArea = new JTextArea(ledger.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        textArea.setEditable(false);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(900, 700));

        JOptionPane.showMessageDialog(this, scrollPane, "Supplier Ledger", JOptionPane.PLAIN_MESSAGE);
    }

    private void exportLedger() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No ledger data to export!");
            return;
        }

        JOptionPane.showMessageDialog(this,
            "CSV Export feature will be implemented in next version.\n" +
            "For now, please use the Print option.",
            "Export to CSV",
            JOptionPane.INFORMATION_MESSAGE);
    }
}
