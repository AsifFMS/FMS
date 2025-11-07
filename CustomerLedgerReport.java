import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Vector;

public class CustomerLedgerReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;

    // Filter fields
    private JComboBox<String> customerCombo;
    private JComboBox<String> routeCombo;
    private JTextField fromDateField, toDateField;
    private JTextField customerSearchField;

    // Report table
    private JTable reportTable;
    private DefaultTableModel tableModel;

    // Summary labels
    private JLabel totalDebitLabel, totalCreditLabel, balanceLabel;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public CustomerLedgerReport(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Customer Ledger Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
    }

    private void initializeForm() {
        setSize(1200, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Main panel with white background
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Filter panel
        JPanel filterPanel = createFilterPanel();

        // Report table panel
        JPanel tablePanel = createTablePanel();

        // Summary panel
        JPanel summaryPanel = createSummaryPanel();

        mainPanel.add(filterPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(summaryPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Set default dates
        setDefaultDates();
        loadCustomers();
        loadRoutes();
    }

    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel();
        filterPanel.setLayout(new BoxLayout(filterPanel, BoxLayout.Y_AXIS));
        filterPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Report Filters",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        filterPanel.setBackground(Color.WHITE);

        // Row 1
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        row1.setBackground(Color.WHITE);

        row1.add(new JLabel("Search Customer:"));
        customerSearchField = new JTextField(20);
        customerSearchField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                filterCustomerCombo(customerSearchField.getText());
            }
        });
        row1.add(customerSearchField);

        row1.add(new JLabel("Customer:"));
        customerCombo = new JComboBox<>();
        customerCombo.setPreferredSize(new Dimension(300, 25));
        customerCombo.addItem("All Customers");
        customerCombo.setEditable(true);
        row1.add(customerCombo);

        row1.add(Box.createHorizontalStrut(20));
        row1.add(new JLabel("Route:"));
        routeCombo = new JComboBox<>();
        routeCombo.setPreferredSize(new Dimension(150, 25));
        routeCombo.addItem("All Routes");
        row1.add(routeCombo);

        // Row 2
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        row2.setBackground(Color.WHITE);
        row2.add(new JLabel("From Date:"));
        fromDateField = new JTextField(12);
        row2.add(fromDateField);

        row2.add(Box.createHorizontalStrut(20));
        row2.add(new JLabel("To Date:"));
        toDateField = new JTextField(12);
        row2.add(toDateField);

        // Buttons
        JButton generateButton = new JButton("Generate Report");
        JButton showReceiptsButton = new JButton("Show Receipts");
        JButton showInvoicesButton = new JButton("Show Invoices");
        JButton printButton = new JButton("Print (A4)");
        JButton clearButton = new JButton("Clear");
        JButton closeButton = new JButton("Close");

        generateButton.addActionListener(e -> generateReport());
        showReceiptsButton.addActionListener(e -> showReceiptDetails());
        showInvoicesButton.addActionListener(e -> showInvoiceDetails());
        printButton.addActionListener(e -> printReport());
        clearButton.addActionListener(e -> clearReport());
        closeButton.addActionListener(e -> dispose());

        row2.add(Box.createHorizontalStrut(20));
        row2.add(generateButton);
        row2.add(showReceiptsButton);
        row2.add(showInvoicesButton);
        row2.add(printButton);
        row2.add(clearButton);
        row2.add(closeButton);

        filterPanel.add(row1);
        filterPanel.add(row2);

        return filterPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Transaction Ledger",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        // Create table model with proper columns like manual ledger
        String[] columns = {"Date", "Inv#", "Debit", "Credit", "Balance"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        reportTable = new JTable(tableModel);
        reportTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        reportTable.setForeground(Color.BLACK);
        reportTable.setBackground(Color.WHITE);
        reportTable.setGridColor(Color.LIGHT_GRAY);
        reportTable.setShowGrid(true);
        reportTable.setRowHeight(25);
        reportTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reportTable.setSelectionBackground(new Color(220, 220, 220));
        reportTable.setSelectionForeground(Color.BLACK);

        // Header styling
        JTableHeader header = reportTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 13));
        header.setForeground(Color.BLACK);
        header.setBackground(new Color(240, 240, 240));
        header.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        header.setReorderingAllowed(false);

        // Set column widths
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(120); // Date
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(200); // Inv#
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(150); // Debit
        reportTable.getColumnModel().getColumn(3).setPreferredWidth(150); // Credit
        reportTable.getColumnModel().getColumn(4).setPreferredWidth(150); // Balance

        // Right align numeric columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        reportTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
        reportTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);
        reportTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        // Center align date column
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        reportTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

        JScrollPane scrollPane = new JScrollPane(reportTable);
        scrollPane.setBackground(Color.WHITE);
        scrollPane.getViewport().setBackground(Color.WHITE);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createSummaryPanel() {
        JPanel summaryPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 10));
        summaryPanel.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        summaryPanel.setBackground(Color.WHITE);

        JLabel debitLabelText = new JLabel("Total Debit:");
        debitLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        debitLabelText.setForeground(Color.BLACK);
        summaryPanel.add(debitLabelText);

        totalDebitLabel = new JLabel("0.00");
        totalDebitLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalDebitLabel.setForeground(Color.BLACK);
        totalDebitLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalDebitLabel.setBackground(Color.WHITE);
        totalDebitLabel.setOpaque(true);
        summaryPanel.add(totalDebitLabel);

        JLabel creditLabelText = new JLabel("Total Credit:");
        creditLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        creditLabelText.setForeground(Color.BLACK);
        summaryPanel.add(creditLabelText);

        totalCreditLabel = new JLabel("0.00");
        totalCreditLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalCreditLabel.setForeground(Color.BLACK);
        totalCreditLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalCreditLabel.setBackground(Color.WHITE);
        totalCreditLabel.setOpaque(true);
        summaryPanel.add(totalCreditLabel);

        JLabel balanceLabelText = new JLabel("Net Balance:");
        balanceLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        balanceLabelText.setForeground(Color.BLACK);
        summaryPanel.add(balanceLabelText);

        balanceLabel = new JLabel("0.00");
        balanceLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        balanceLabel.setForeground(Color.BLACK);
        balanceLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.BLACK, 2),
            BorderFactory.createEmptyBorder(5, 15, 5, 15)));
        balanceLabel.setBackground(Color.WHITE);
        balanceLabel.setOpaque(true);
        summaryPanel.add(balanceLabel);

        return summaryPanel;
    }

    private void setDefaultDates() {
        Date today = new Date();
        fromDateField.setText("01-" + new SimpleDateFormat("MM-yyyy").format(today));
        toDateField.setText(dateFormat.format(today));
    }

    private void loadCustomers() {
        try {
            customerCombo.removeAllItems();
            customerCombo.addItem("All Customers");

            String sql = "SELECT cust_code, cust_name FROM customers " +
                        "WHERE is_active = 'Y' AND comp_code = ? " +
                        "ORDER BY cust_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                customerCombo.addItem(rs.getString("cust_code") + " - " + rs.getString("cust_name"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customers: " + ex.getMessage());
        }
    }

    private void loadRoutes() {
        try {
            routeCombo.removeAllItems();
            routeCombo.addItem("All Routes");

            String sql = "SELECT DISTINCT route FROM customers " +
                        "WHERE route IS NOT NULL AND route != '' AND comp_code = ? " +
                        "ORDER BY route";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                routeCombo.addItem(rs.getString("route"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            // Routes might not exist yet
        }
    }

    private void generateReport() {
        try {
            tableModel.setRowCount(0); // Clear existing data

            String selectedCustomer = (String) customerCombo.getSelectedItem();
            String selectedRoute = (String) routeCombo.getSelectedItem();
            String fromDate = fromDateField.getText();
            String toDate = toDateField.getText();

            // Get opening balance
            double openingBalance = getOpeningBalance(selectedCustomer, fromDate);

            if (openingBalance != 0) {
                tableModel.addRow(new Object[]{
                    "",
                    "Opening Balance",
                    openingBalance > 0 ? String.format("%.2f", openingBalance) : "",
                    openingBalance < 0 ? String.format("%.2f", Math.abs(openingBalance)) : "",
                    String.format("%.2f", Math.abs(openingBalance))
                });
            }

            // Build the query based on filters
            StringBuilder sql = new StringBuilder();

            // Sales invoices (Debit - increases customer balance)
            sql.append("SELECT inv_date as trans_date, inv_number as doc_no, ");
            sql.append("'SALES' as trans_type, c.cust_name, '' as description, ");
            sql.append("si.total_amount as debit, 0 as credit ");
            sql.append("FROM sales_invoices si ");
            sql.append("JOIN customers c ON si.cust_code = c.cust_code ");
            sql.append("WHERE si.comp_code = ? ");
            sql.append("AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            if (!selectedCustomer.equals("All Customers")) {
                String custCode = selectedCustomer.split(" - ")[0];
                sql.append("AND si.cust_code = '").append(custCode).append("' ");
            }

            if (!selectedRoute.equals("All Routes")) {
                sql.append("AND c.route = '").append(selectedRoute).append("' ");
            }

            sql.append("UNION ALL ");

            // Payment receipts (Credit - decreases customer balance)
            sql.append("SELECT receipt_date as trans_date, receipt_number as doc_no, ");
            sql.append("'RECEIPT' as trans_type, c.cust_name, pr.description, ");
            sql.append("0 as debit, pr.total_amount as credit ");
            sql.append("FROM payment_receipts pr ");
            sql.append("JOIN customers c ON pr.cust_code = c.cust_code ");
            sql.append("WHERE pr.comp_code = ? ");
            sql.append("AND pr.receipt_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            if (!selectedCustomer.equals("All Customers")) {
                String custCode = selectedCustomer.split(" - ")[0];
                sql.append("AND pr.cust_code = '").append(custCode).append("' ");
            }

            if (!selectedRoute.equals("All Routes")) {
                sql.append("AND c.route = '").append(selectedRoute).append("' ");
            }

            // Add sales returns (Credit - decreases customer balance)
            sql.append("UNION ALL ");
            sql.append("SELECT return_date as trans_date, return_number as doc_no, ");
            sql.append("'RETURN' as trans_type, c.cust_name, '' as description, ");
            sql.append("0 as debit, sr.total_amount as credit ");
            sql.append("FROM sales_returns sr ");
            sql.append("JOIN customers c ON sr.cust_code = c.cust_code ");
            sql.append("WHERE sr.comp_code = ? ");
            sql.append("AND sr.return_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            if (!selectedCustomer.equals("All Customers")) {
                String custCode = selectedCustomer.split(" - ")[0];
                sql.append("AND sr.cust_code = '").append(custCode).append("' ");
            }

            if (!selectedRoute.equals("All Routes")) {
                sql.append("AND c.route = '").append(selectedRoute).append("' ");
            }

            // Add discount vouchers (Credit - decreases customer balance)
            sql.append("UNION ALL ");
            sql.append("SELECT voucher_date as trans_date, voucher_number as doc_no, ");
            sql.append("'DISCOUNT' as trans_type, c.cust_name, dv.reason as description, ");
            sql.append("0 as debit, dv.discount_amount as credit ");
            sql.append("FROM discount_vouchers dv ");
            sql.append("JOIN customers c ON dv.cust_code = c.cust_code ");
            sql.append("WHERE dv.comp_code = ? ");
            sql.append("AND dv.voucher_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            if (!selectedCustomer.equals("All Customers")) {
                String custCode = selectedCustomer.split(" - ")[0];
                sql.append("AND dv.cust_code = '").append(custCode).append("' ");
            }

            if (!selectedRoute.equals("All Routes")) {
                sql.append("AND c.route = '").append(selectedRoute).append("' ");
            }

            sql.append("ORDER BY trans_date, trans_type");

            PreparedStatement stmt = connection.prepareStatement(sql.toString());
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, fromDate);
            stmt.setString(3, toDate);
            stmt.setString(4, currentCompanyCode);
            stmt.setString(5, fromDate);
            stmt.setString(6, toDate);
            stmt.setString(7, currentCompanyCode);
            stmt.setString(8, fromDate);
            stmt.setString(9, toDate);
            stmt.setString(10, currentCompanyCode);
            stmt.setString(11, fromDate);
            stmt.setString(12, toDate);

            ResultSet rs = stmt.executeQuery();

            double totalDebit = 0;
            double totalCredit = 0;
            double runningBalance = openingBalance;
            int rowCount = 0;

            while (rs.next()) {
                String transDate = dateFormat.format(rs.getDate("trans_date"));
                String docNo = rs.getString("doc_no");
                String transType = rs.getString("trans_type");
                String custName = rs.getString("cust_name");
                String description = rs.getString("description");
                if (description == null) description = "";

                double debit = rs.getDouble("debit");
                double credit = rs.getDouble("credit");

                runningBalance += (debit - credit);

                // Format the invoice/document description
                String invDescription = docNo + " - " + custName;
                if (transType.equals("RECEIPT")) {
                    // Check if it's a discount voucher
                    if (description.toLowerCase().contains("discount")) {
                        invDescription = "RCP-" + docNo + " - Discount Voucher - " + custName;
                    } else if (!description.trim().isEmpty()) {
                        invDescription = "RCP-" + docNo + " - " + description + " - " + custName;
                    } else {
                        invDescription = "RCP-" + docNo + " - Payment - " + custName;
                    }
                } else if (transType.equals("RETURN")) {
                    invDescription = docNo + " - Return from " + custName;
                } else if (transType.equals("DISCOUNT")) {
                    if (!description.trim().isEmpty()) {
                        invDescription = docNo + " - Discount: " + description + " - " + custName;
                    } else {
                        invDescription = docNo + " - Discount Voucher - " + custName;
                    }
                }

                tableModel.addRow(new Object[]{
                    transDate,
                    invDescription,
                    debit > 0 ? String.format("%.2f", debit) : "",
                    credit > 0 ? String.format("%.2f", credit) : "",
                    String.format("%.2f", Math.abs(runningBalance))
                });

                totalDebit += debit;
                totalCredit += credit;
                rowCount++;
            }

            rs.close();
            stmt.close();

            // Update summary
            updateSummary(totalDebit, totalCredit, runningBalance);

            if (rowCount == 0) {
                JOptionPane.showMessageDialog(this, "No transactions found for the selected criteria.");
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error generating report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private double getOpeningBalance(String selectedCustomer, String fromDate) {
        if (selectedCustomer.equals("All Customers")) {
            return 0; // Can't calculate opening balance for all customers
        }

        try {
            String custCode = selectedCustomer.split(" - ")[0];

            // Calculate opening balance from all transactions before the from date
            String sql = "SELECT " +
                        "COALESCE(SUM(si.total_amount), 0) - " +
                        "COALESCE(SUM(pr.total_amount), 0) + " +
                        "COALESCE(SUM(sr.total_amount), 0) as opening_balance " +
                        "FROM dual " +
                        "LEFT JOIN sales_invoices si ON si.cust_code = ? AND si.comp_code = ? AND si.inv_date < TO_DATE(?, 'dd-MM-yyyy') " +
                        "LEFT JOIN payment_receipts pr ON pr.cust_code = ? AND pr.comp_code = ? AND pr.receipt_date < TO_DATE(?, 'dd-MM-yyyy') " +
                        "LEFT JOIN sales_returns sr ON sr.cust_code = ? AND sr.comp_code = ? AND sr.return_date < TO_DATE(?, 'dd-MM-yyyy')";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, custCode);
            stmt.setString(2, currentCompanyCode);
            stmt.setString(3, fromDate);
            stmt.setString(4, custCode);
            stmt.setString(5, currentCompanyCode);
            stmt.setString(6, fromDate);
            stmt.setString(7, custCode);
            stmt.setString(8, currentCompanyCode);
            stmt.setString(9, fromDate);

            ResultSet rs = stmt.executeQuery();
            double openingBalance = 0;
            if (rs.next()) {
                openingBalance = rs.getDouble("opening_balance");
            }

            rs.close();
            stmt.close();

            return openingBalance;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return 0;
        }
    }

    private void updateSummary(double totalDebit, double totalCredit, double balance) {
        totalDebitLabel.setText(String.format("%.2f", totalDebit));
        totalCreditLabel.setText(String.format("%.2f", totalCredit));
        balanceLabel.setText(String.format("%.2f", Math.abs(balance)));
    }

    private void clearReport() {
        tableModel.setRowCount(0);
        totalDebitLabel.setText("0.00");
        totalCreditLabel.setText("0.00");
        balanceLabel.setText("0.00");
        customerCombo.setSelectedIndex(0);
        routeCombo.setSelectedIndex(0);
        setDefaultDates();
    }

    private void printReport() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data to print!");
            return;
        }

        PrinterJob printerJob = PrinterJob.getPrinterJob();

        // Set up A4 page format
        PageFormat pageFormat = printerJob.defaultPage();
        Paper paper = pageFormat.getPaper();

        // A4 size in points (72 points = 1 inch)
        // A4 = 210mm x 297mm = 8.27" x 11.69" = 595 x 842 points
        double width = 595;
        double height = 842;
        paper.setSize(width, height);

        // Set margins (0.5 inch = 36 points on each side)
        double margin = 36;
        paper.setImageableArea(margin, margin, width - 2 * margin, height - 2 * margin);

        pageFormat.setPaper(paper);
        pageFormat.setOrientation(PageFormat.PORTRAIT);

        printerJob.setPrintable(new LedgerPrintable(), pageFormat);

        if (printerJob.printDialog()) {
            try {
                printerJob.print();
                JOptionPane.showMessageDialog(this, "Print job sent successfully!");
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error printing: " + ex.getMessage(),
                    "Print Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void filterCustomerCombo(String searchText) {
        if (searchText == null || searchText.trim().isEmpty()) {
            loadCustomers(); // Reload all customers
            return;
        }

        try {
            customerCombo.removeAllItems();
            customerCombo.addItem("All Customers");

            String search = searchText.trim().toUpperCase();

            String sql = "SELECT cust_code, cust_name FROM customers " +
                        "WHERE is_active = 'Y' AND comp_code = ? " +
                        "AND (UPPER(cust_code) LIKE ? OR UPPER(cust_name) LIKE ?) " +
                        "ORDER BY cust_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, "%" + search + "%");
            stmt.setString(3, "%" + search + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                customerCombo.addItem(rs.getString("cust_code") + " - " + rs.getString("cust_name"));
            }

            rs.close();
            stmt.close();

            // Show dropdown automatically
            if (customerCombo.getItemCount() > 1) {
                customerCombo.showPopup();
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error filtering customers: " + ex.getMessage());
        }
    }

    private void showReceiptDetails() {
        String selectedCustomer = (String) customerCombo.getSelectedItem();
        String fromDate = fromDateField.getText();
        String toDate = toDateField.getText();

        if (selectedCustomer.equals("All Customers")) {
            JOptionPane.showMessageDialog(this, "Please select a specific customer first!");
            return;
        }

        try {
            String custCode = selectedCustomer.split(" - ")[0];

            // Query to get receipt details
            String sql = "SELECT pr.receipt_date, pr.total_amount, pr.description " +
                        "FROM payment_receipts pr " +
                        "WHERE pr.cust_code = ? AND pr.comp_code = ? " +
                        "AND pr.receipt_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                        "ORDER BY pr.receipt_date";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, custCode);
            stmt.setString(2, currentCompanyCode);
            stmt.setString(3, fromDate);
            stmt.setString(4, toDate);

            ResultSet rs = stmt.executeQuery();

            // Create dialog to display receipt details
            JDialog receiptDialog = new JDialog(this, "Receipt Details - " + selectedCustomer, true);
            receiptDialog.setSize(800, 500);
            receiptDialog.setLocationRelativeTo(this);
            receiptDialog.setLayout(new BorderLayout());

            // Create table
            String[] columns = {"Date", "Receipt Amount", "Description"};
            DefaultTableModel receiptModel = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            JTable receiptTable = new JTable(receiptModel);
            receiptTable.setFont(new Font("Arial", Font.PLAIN, 12));
            receiptTable.setRowHeight(25);

            // Set column widths
            receiptTable.getColumnModel().getColumn(0).setPreferredWidth(150); // Date
            receiptTable.getColumnModel().getColumn(1).setPreferredWidth(150); // Amount
            receiptTable.getColumnModel().getColumn(2).setPreferredWidth(400); // Description

            // Right align amount column
            DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
            rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
            receiptTable.getColumnModel().getColumn(1).setCellRenderer(rightRenderer);

            // Center align date column
            DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
            centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
            receiptTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

            double totalAmount = 0;
            int recordCount = 0;

            // Populate table
            while (rs.next()) {
                String receiptDate = dateFormat.format(rs.getDate("receipt_date"));
                double amount = rs.getDouble("total_amount");
                String description = rs.getString("description");
                if (description == null) description = "";

                receiptModel.addRow(new Object[]{
                    receiptDate,
                    String.format("%.2f", amount),
                    description
                });

                totalAmount += amount;
                recordCount++;
            }

            rs.close();
            stmt.close();

            // Add total row
            if (recordCount > 0) {
                receiptModel.addRow(new Object[]{"", "", ""});
                Vector<Object> totalRow = new Vector<>();
                totalRow.add("");
                totalRow.add(String.format("Total: %.2f", totalAmount));
                totalRow.add("");
                receiptModel.addRow(totalRow);
            }

            JScrollPane scrollPane = new JScrollPane(receiptTable);
            receiptDialog.add(scrollPane, BorderLayout.CENTER);

            // Add close button
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
            JButton closeButton = new JButton("Close");
            closeButton.addActionListener(e -> receiptDialog.dispose());
            buttonPanel.add(closeButton);
            receiptDialog.add(buttonPanel, BorderLayout.SOUTH);

            if (recordCount == 0) {
                JOptionPane.showMessageDialog(this, "No receipts found for the selected customer and date range!");
            } else {
                receiptDialog.setVisible(true);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading receipt details: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void showInvoiceDetails() {
        String selectedCustomer = (String) customerCombo.getSelectedItem();
        String fromDate = fromDateField.getText();
        String toDate = toDateField.getText();

        if (selectedCustomer.equals("All Customers")) {
            JOptionPane.showMessageDialog(this, "Please select a specific customer first!");
            return;
        }

        try {
            String custCode = selectedCustomer.split(" - ")[0];

            // Query to get invoice details
            String sql = "SELECT si.inv_date, si.inv_number, si.total_amount " +
                        "FROM sales_invoices si " +
                        "WHERE si.cust_code = ? AND si.comp_code = ? " +
                        "AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') " +
                        "ORDER BY si.inv_date";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, custCode);
            stmt.setString(2, currentCompanyCode);
            stmt.setString(3, fromDate);
            stmt.setString(4, toDate);

            ResultSet rs = stmt.executeQuery();

            // Create dialog to display invoice details
            JDialog invoiceDialog = new JDialog(this, "Invoice Details - " + selectedCustomer, true);
            invoiceDialog.setSize(700, 500);
            invoiceDialog.setLocationRelativeTo(this);
            invoiceDialog.setLayout(new BorderLayout());

            // Create table
            String[] columns = {"Date", "Invoice Number", "Invoice Amount"};
            DefaultTableModel invoiceModel = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            JTable invoiceTable = new JTable(invoiceModel);
            invoiceTable.setFont(new Font("Arial", Font.PLAIN, 12));
            invoiceTable.setRowHeight(25);

            // Set column widths
            invoiceTable.getColumnModel().getColumn(0).setPreferredWidth(150); // Date
            invoiceTable.getColumnModel().getColumn(1).setPreferredWidth(200); // Invoice Number
            invoiceTable.getColumnModel().getColumn(2).setPreferredWidth(150); // Amount

            // Right align amount column
            DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
            rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
            invoiceTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);

            // Center align date column
            DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
            centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
            invoiceTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

            double totalAmount = 0;
            int recordCount = 0;

            // Populate table
            while (rs.next()) {
                String invoiceDate = dateFormat.format(rs.getDate("inv_date"));
                String invoiceNumber = rs.getString("inv_number");
                double amount = rs.getDouble("total_amount");

                invoiceModel.addRow(new Object[]{
                    invoiceDate,
                    invoiceNumber,
                    String.format("%.2f", amount)
                });

                totalAmount += amount;
                recordCount++;
            }

            rs.close();
            stmt.close();

            // Add total row
            if (recordCount > 0) {
                invoiceModel.addRow(new Object[]{"", "", ""});
                Vector<Object> totalRow = new Vector<>();
                totalRow.add("");
                totalRow.add("Total:");
                totalRow.add(String.format("%.2f", totalAmount));
                invoiceModel.addRow(totalRow);
            }

            JScrollPane scrollPane = new JScrollPane(invoiceTable);
            invoiceDialog.add(scrollPane, BorderLayout.CENTER);

            // Add close button
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
            JButton closeButton = new JButton("Close");
            closeButton.addActionListener(e -> invoiceDialog.dispose());
            buttonPanel.add(closeButton);
            invoiceDialog.add(buttonPanel, BorderLayout.SOUTH);

            if (recordCount == 0) {
                JOptionPane.showMessageDialog(this, "No invoices found for the selected customer and date range!");
            } else {
                invoiceDialog.setVisible(true);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading invoice details: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // Inner class for printing
    private class LedgerPrintable implements Printable {
        @Override
        public int print(Graphics g, PageFormat pageFormat, int pageIndex) throws PrinterException {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }

            Graphics2D g2d = (Graphics2D) g;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

            int y = 20;
            int lineHeight = 20;

            // Set font
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            g2d.setColor(Color.BLACK);

            // Title
            String title = "CUSTOMER LEDGER REPORT";
            FontMetrics fm = g2d.getFontMetrics();
            int titleWidth = fm.stringWidth(title);
            int pageWidth = (int) pageFormat.getImageableWidth();
            g2d.drawString(title, (pageWidth - titleWidth) / 2, y);
            y += lineHeight + 10;

            // Header info
            g2d.setFont(new Font("Arial", Font.PLAIN, 10));
            g2d.drawString("Period: " + fromDateField.getText() + " to " + toDateField.getText(), 20, y);
            y += lineHeight;
            g2d.drawString("Customer: " + customerCombo.getSelectedItem(), 20, y);
            y += lineHeight;
            g2d.drawString("Route: " + routeCombo.getSelectedItem(), 20, y);
            y += lineHeight;
            g2d.drawString("Generated: " + new SimpleDateFormat("dd-MM-yyyy HH:mm").format(new Date()), 20, y);
            y += lineHeight + 5;

            // Draw horizontal line
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 10;

            // Column headers
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString("Date", 20, y);
            g2d.drawString("Inv#", 100, y);
            g2d.drawString("Debit", 300, y);
            g2d.drawString("Credit", 380, y);
            g2d.drawString("Balance", 470, y);
            y += 5;

            // Draw horizontal line under headers
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 15;

            // Data rows
            g2d.setFont(new Font("Monospaced", Font.PLAIN, 9));
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                if (y > pageFormat.getImageableHeight() - 100) {
                    break; // Avoid printing beyond page
                }

                String date = (String) tableModel.getValueAt(i, 0);
                String invNo = (String) tableModel.getValueAt(i, 1);
                String debit = (String) tableModel.getValueAt(i, 2);
                String credit = (String) tableModel.getValueAt(i, 3);
                String balance = (String) tableModel.getValueAt(i, 4);

                g2d.drawString(date, 20, y);

                // Truncate invoice number if too long
                if (invNo.length() > 25) {
                    invNo = invNo.substring(0, 22) + "...";
                }
                g2d.drawString(invNo, 100, y);

                g2d.drawString(debit, 300, y);
                g2d.drawString(credit, 380, y);
                g2d.drawString(balance, 470, y);

                y += lineHeight;
            }

            // Draw line before totals
            y += 5;
            g2d.setStroke(new BasicStroke(2));
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 15;

            // Totals
            g2d.setFont(new Font("Arial", Font.BOLD, 11));
            g2d.drawString("TOTALS:", 150, y);
            g2d.drawString(totalDebitLabel.getText(), 300, y);
            g2d.drawString(totalCreditLabel.getText(), 380, y);
            g2d.drawString(balanceLabel.getText(), 470, y);
            y += lineHeight + 10;

            // Footer
            g2d.setFont(new Font("Arial", Font.ITALIC, 8));
            g2d.drawString("Financial Management System - Page 1 | Developed by: ASIF RAZA", 20,
                (int) pageFormat.getImageableHeight() - 10);

            return PAGE_EXISTS;
        }
    }
}
