import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.util.Date;

public class VoucherFilterForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Filter fields
    private JTextField fromDateField;
    private JTextField toDateField;
    private JComboBox<String> voucherTypeCombo;
    private JTextField voucherNameField;
    private JTextField remarksField;
    private JTextField minAmountField;
    private JTextField maxAmountField;
    private JButton searchButton;

    // Results table
    private JTable resultsTable;
    private DefaultTableModel tableModel;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public VoucherFilterForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Voucher Filter - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
    }

    private void initializeForm() {
        setSize(1400, 800);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Filter panel at top
        JPanel filterPanel = createFilterPanel();

        // Results panel in center
        JPanel resultsPanel = createResultsPanel();

        // Button panel at bottom
        JPanel buttonPanel = createButtonPanel();

        mainPanel.add(filterPanel, BorderLayout.NORTH);
        mainPanel.add(resultsPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);

        // Set default dates to current month
        setDefaultDates();
    }

    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setBorder(BorderFactory.createTitledBorder("Selection Frame - Filter Criteria"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1 - Date Range
        gbc.gridx = 0; gbc.gridy = 0;
        filterPanel.add(new JLabel("From Date:"), gbc);

        gbc.gridx = 1;
        fromDateField = new JTextField(12);
        fromDateField.setToolTipText("Format: dd-MM-yyyy");
        filterPanel.add(fromDateField, gbc);

        gbc.gridx = 2;
        filterPanel.add(new JLabel("To Date:"), gbc);

        gbc.gridx = 3;
        toDateField = new JTextField(12);
        toDateField.setToolTipText("Format: dd-MM-yyyy");
        filterPanel.add(toDateField, gbc);

        // Row 2 - Voucher Type and Name
        gbc.gridx = 0; gbc.gridy = 1;
        filterPanel.add(new JLabel("Voucher Type:"), gbc);

        gbc.gridx = 1;
        String[] voucherTypes = {
            "All",
            "Sales Invoice",
            "Purchase Invoice",
            "Discount",
            "Cash Receipt",
            "Expense",
            "Loans Taken",
            "Loan Return"
        };
        voucherTypeCombo = new JComboBox<>(voucherTypes);
        filterPanel.add(voucherTypeCombo, gbc);

        gbc.gridx = 2;
        filterPanel.add(new JLabel("Voucher Name:"), gbc);

        gbc.gridx = 3;
        voucherNameField = new JTextField(15);
        voucherNameField.setToolTipText("Leave empty for all");
        filterPanel.add(voucherNameField, gbc);

        // Row 3 - Remarks and Amount Range
        gbc.gridx = 0; gbc.gridy = 2;
        filterPanel.add(new JLabel("Remarks:"), gbc);

        gbc.gridx = 1;
        remarksField = new JTextField(15);
        remarksField.setToolTipText("Leave empty for all");
        filterPanel.add(remarksField, gbc);

        gbc.gridx = 2;
        filterPanel.add(new JLabel("Min Amount:"), gbc);

        gbc.gridx = 3;
        minAmountField = new JTextField(12);
        minAmountField.setToolTipText("Leave empty for no minimum");
        filterPanel.add(minAmountField, gbc);

        // Row 4 - Max Amount and Search Button
        gbc.gridx = 0; gbc.gridy = 3;
        filterPanel.add(new JLabel("Max Amount:"), gbc);

        gbc.gridx = 1;
        maxAmountField = new JTextField(12);
        maxAmountField.setToolTipText("Leave empty for no maximum");
        filterPanel.add(maxAmountField, gbc);

        gbc.gridx = 2;
        gbc.gridwidth = 2;
        searchButton = new JButton("🔍 SEARCH");
        searchButton.setFont(new Font("Arial", Font.BOLD, 14));
        searchButton.setBackground(new Color(0, 120, 215));
        searchButton.setForeground(Color.WHITE);
        searchButton.setFocusPainted(false);
        searchButton.addActionListener(e -> performSearch());
        filterPanel.add(searchButton, gbc);

        return filterPanel;
    }

    private JPanel createResultsPanel() {
        JPanel resultsPanel = new JPanel(new BorderLayout());
        resultsPanel.setBorder(BorderFactory.createTitledBorder("Search Results"));

        // Create table model
        String[] columns = {"DATE", "VOUCHER-NO", "VOUCHER-NAME", "AMOUNT", "REMARKS", "ACTION"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5; // Only the VIEW button column is editable
            }
        };

        resultsTable = new JTable(tableModel);
        resultsTable.setRowHeight(30);
        resultsTable.setFont(new Font("Arial", Font.PLAIN, 12));
        resultsTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        resultsTable.getTableHeader().setBackground(new Color(0, 120, 215));
        resultsTable.getTableHeader().setForeground(Color.WHITE);

        // Set column widths
        resultsTable.getColumnModel().getColumn(0).setPreferredWidth(100); // Date
        resultsTable.getColumnModel().getColumn(1).setPreferredWidth(150); // Voucher No
        resultsTable.getColumnModel().getColumn(2).setPreferredWidth(200); // Voucher Name
        resultsTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Amount
        resultsTable.getColumnModel().getColumn(4).setPreferredWidth(200); // Remarks
        resultsTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Action

        // Add button renderer and editor for VIEW column
        resultsTable.getColumnModel().getColumn(5).setCellRenderer(new ViewButtonRenderer());
        resultsTable.getColumnModel().getColumn(5).setCellEditor(new ViewButtonEditor(new JCheckBox()));

        // Format amount column to right align
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        resultsTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(resultsTable);
        resultsPanel.add(scrollPane, BorderLayout.CENTER);

        // Add summary label
        JLabel summaryLabel = new JLabel("Total Records: 0");
        summaryLabel.setFont(new Font("Arial", Font.BOLD, 12));
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        resultsPanel.add(summaryLabel, BorderLayout.SOUTH);

        return resultsPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton clearButton = new JButton("Clear Filters");
        clearButton.addActionListener(e -> clearFilters());

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(clearButton);
        buttonPanel.add(closeButton);

        return buttonPanel;
    }

    private void setDefaultDates() {
        // Set from date to first day of current month
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
        fromDateField.setText(dateFormat.format(cal.getTime()));

        // Set to date to current date
        toDateField.setText(dateFormat.format(new Date()));
    }

    private void clearFilters() {
        fromDateField.setText("");
        toDateField.setText("");
        voucherTypeCombo.setSelectedIndex(0);
        voucherNameField.setText("");
        remarksField.setText("");
        minAmountField.setText("");
        maxAmountField.setText("");
        tableModel.setRowCount(0);
        updateSummary();
    }

    private void performSearch() {
        // Validate date inputs
        String fromDate = fromDateField.getText().trim();
        String toDate = toDateField.getText().trim();

        if (fromDate.isEmpty() || toDate.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please enter both From Date and To Date!",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate date format
        try {
            dateFormat.parse(fromDate);
            dateFormat.parse(toDate);
        } catch (ParseException e) {
            JOptionPane.showMessageDialog(this,
                "Invalid date format! Please use dd-MM-yyyy format.",
                "Date Format Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Clear previous results
        tableModel.setRowCount(0);

        // Get filter values
        String voucherType = (String) voucherTypeCombo.getSelectedItem();
        String voucherName = voucherNameField.getText().trim();
        String remarks = remarksField.getText().trim();
        String minAmount = minAmountField.getText().trim();
        String maxAmount = maxAmountField.getText().trim();

        try {
            // Search based on voucher type
            if ("All".equals(voucherType)) {
                searchAllVouchers(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
            } else {
                searchByVoucherType(voucherType, fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
            }

            updateSummary();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Database error: " + ex.getMessage(),
                "Search Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void searchByVoucherType(String voucherType, String fromDate, String toDate,
                                     String voucherName, String remarks, String minAmount, String maxAmount)
                                     throws SQLException {
        switch (voucherType) {
            case "Sales Invoice":
                searchSalesInvoices(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
            case "Purchase Invoice":
                searchPurchaseInvoices(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
            case "Cash Receipt":
                searchCashReceipts(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
            case "Expense":
                searchExpenses(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
            case "Discount":
                searchDiscounts(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
            case "Loans Taken":
                searchLoansTaken(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
            case "Loan Return":
                searchLoanReturns(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
                break;
        }
    }

    private void searchAllVouchers(String fromDate, String toDate, String voucherName,
                                   String remarks, String minAmount, String maxAmount) throws SQLException {
        searchSalesInvoices(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
        searchPurchaseInvoices(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
        searchCashReceipts(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
        searchExpenses(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
        searchDiscounts(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
        searchLoansTaken(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
        searchLoanReturns(fromDate, toDate, voucherName, remarks, minAmount, maxAmount);
    }

    private void searchSalesInvoices(String fromDate, String toDate, String voucherName,
                                     String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT inv_date, inv_number, 'Sales Invoice' as voucher_type, total_amount, '' as remarks ");
        sql.append("FROM sales_invoices ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER(inv_number) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND total_amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND total_amount <= ? ");
        }

        sql.append("ORDER BY inv_date DESC, inv_number");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRow(rs, "Sales Invoice");
        }
        rs.close();
        stmt.close();
    }

    private void searchPurchaseInvoices(String fromDate, String toDate, String voucherName,
                                        String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT inv_date, inv_number, 'Purchase Invoice' as voucher_type, total_amount, '' as remarks ");
        sql.append("FROM purchase_invoices ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER(inv_number) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND total_amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND total_amount <= ? ");
        }

        sql.append("ORDER BY inv_date DESC, inv_number");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRow(rs, "Purchase Invoice");
        }
        rs.close();
        stmt.close();
    }

    private void searchCashReceipts(String fromDate, String toDate, String voucherName,
                                    String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT receipt_date, receipt_number, 'Cash Receipt' as voucher_type, total_amount, description ");
        sql.append("FROM payment_receipts ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND receipt_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER(receipt_number) LIKE UPPER(?) ");
        }
        if (!remarks.isEmpty()) {
            sql.append("AND UPPER(description) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND total_amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND total_amount <= ? ");
        }

        sql.append("ORDER BY receipt_date DESC, receipt_number");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!remarks.isEmpty()) {
            stmt.setString(paramIndex++, "%" + remarks + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRowWithRemarks(rs, "Cash Receipt");
        }
        rs.close();
        stmt.close();
    }

    private void searchExpenses(String fromDate, String toDate, String voucherName,
                                String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT expense_date, 'EXP-' || expense_id as expense_id, 'Expense' as voucher_type, amount, remarks ");
        sql.append("FROM expenses ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND expense_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER('EXP-' || expense_id) LIKE UPPER(?) ");
        }
        if (!remarks.isEmpty()) {
            sql.append("AND UPPER(remarks) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND amount <= ? ");
        }

        sql.append("ORDER BY expense_date DESC, expense_id");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!remarks.isEmpty()) {
            stmt.setString(paramIndex++, "%" + remarks + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRowWithRemarks(rs, "Expense");
        }
        rs.close();
        stmt.close();
    }

    private void searchDiscounts(String fromDate, String toDate, String voucherName,
                                 String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT voucher_date, voucher_number, 'Discount' as voucher_type, discount_amount, reason ");
        sql.append("FROM discount_vouchers ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND voucher_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER(voucher_number) LIKE UPPER(?) ");
        }
        if (!remarks.isEmpty()) {
            sql.append("AND UPPER(reason) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND discount_amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND discount_amount <= ? ");
        }

        sql.append("ORDER BY voucher_date DESC, voucher_number");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!remarks.isEmpty()) {
            stmt.setString(paramIndex++, "%" + remarks + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRowWithRemarks(rs, "Discount");
        }
        rs.close();
        stmt.close();
    }

    private void searchLoansTaken(String fromDate, String toDate, String voucherName,
                                  String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT loan_date, 'LOAN-' || loan_id as loan_id, 'Loans Taken' as voucher_type, amount, remarks ");
        sql.append("FROM loan_taken ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND loan_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER('LOAN-' || loan_id) LIKE UPPER(?) ");
        }
        if (!remarks.isEmpty()) {
            sql.append("AND UPPER(remarks) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND amount <= ? ");
        }

        sql.append("ORDER BY loan_date DESC, loan_id");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!remarks.isEmpty()) {
            stmt.setString(paramIndex++, "%" + remarks + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRowWithRemarks(rs, "Loans Taken");
        }
        rs.close();
        stmt.close();
    }

    private void searchLoanReturns(String fromDate, String toDate, String voucherName,
                                   String remarks, String minAmount, String maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT return_date, 'RETURN-' || return_id as return_id, 'Loan Return' as voucher_type, amount, remarks ");
        sql.append("FROM loan_return ");
        sql.append("WHERE comp_code = ? ");
        sql.append("AND return_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!voucherName.isEmpty()) {
            sql.append("AND UPPER('RETURN-' || return_id) LIKE UPPER(?) ");
        }
        if (!remarks.isEmpty()) {
            sql.append("AND UPPER(remarks) LIKE UPPER(?) ");
        }
        if (!minAmount.isEmpty()) {
            sql.append("AND amount >= ? ");
        }
        if (!maxAmount.isEmpty()) {
            sql.append("AND amount <= ? ");
        }

        sql.append("ORDER BY return_date DESC, return_id");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        int paramIndex = 1;
        stmt.setString(paramIndex++, currentCompanyCode);
        stmt.setString(paramIndex++, fromDate);
        stmt.setString(paramIndex++, toDate);

        if (!voucherName.isEmpty()) {
            stmt.setString(paramIndex++, "%" + voucherName + "%");
        }
        if (!remarks.isEmpty()) {
            stmt.setString(paramIndex++, "%" + remarks + "%");
        }
        if (!minAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(minAmount));
        }
        if (!maxAmount.isEmpty()) {
            stmt.setDouble(paramIndex++, Double.parseDouble(maxAmount));
        }

        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            addResultRowWithRemarks(rs, "Loan Return");
        }
        rs.close();
        stmt.close();
    }

    private void addResultRow(ResultSet rs, String voucherType) throws SQLException {
        Date date = rs.getDate(1);
        String voucherNo = rs.getString(2);
        double amount = rs.getDouble(4);
        String remarks = "no";

        Object[] row = {
            dateFormat.format(date),
            voucherNo,
            voucherType,
            String.format("%,.0f", amount),
            remarks,
            "VIEW"
        };
        tableModel.addRow(row);
    }

    private void addResultRowWithRemarks(ResultSet rs, String voucherType) throws SQLException {
        Date date = rs.getDate(1);
        String voucherNo = rs.getString(2);
        double amount = rs.getDouble(4);
        String remarks = rs.getString(5);
        if (remarks == null || remarks.trim().isEmpty()) {
            remarks = "no";
        }

        Object[] row = {
            dateFormat.format(date),
            voucherNo,
            voucherType,
            String.format("%,.0f", amount),
            remarks,
            "VIEW"
        };
        tableModel.addRow(row);
    }

    private void updateSummary() {
        JLabel summaryLabel = (JLabel) ((JPanel) ((BorderLayout)
            ((JPanel) getContentPane().getComponent(0)).getLayout())
            .getLayoutComponent((JPanel) getContentPane().getComponent(0), BorderLayout.CENTER))
            .getComponent(1);
        summaryLabel.setText("Total Records: " + tableModel.getRowCount());
    }

    private void showVoucherPreview(int row) {
        String voucherType = (String) tableModel.getValueAt(row, 2);
        String voucherNo = (String) tableModel.getValueAt(row, 1);

        try {
            switch (voucherType) {
                case "Sales Invoice":
                    showSalesInvoicePreview(voucherNo);
                    break;
                case "Purchase Invoice":
                    showPurchaseInvoicePreview(voucherNo);
                    break;
                case "Cash Receipt":
                    showCashReceiptPreview(voucherNo);
                    break;
                case "Expense":
                    showExpensePreview(voucherNo);
                    break;
                case "Discount":
                    showDiscountPreview(voucherNo);
                    break;
                case "Loans Taken":
                    showLoanTakenPreview(voucherNo);
                    break;
                case "Loan Return":
                    showLoanReturnPreview(voucherNo);
                    break;
                default:
                    JOptionPane.showMessageDialog(this,
                        "Preview not available for this voucher type.",
                        "Preview",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading voucher: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void showSalesInvoicePreview(String invoiceNo) throws SQLException {
        // Load invoice data
        String sql = "SELECT si.*, c.cust_name, c.city " +
                    "FROM sales_invoices si " +
                    "LEFT JOIN customers c ON si.cust_code = c.cust_code " +
                    "WHERE si.inv_number = ? AND si.comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, invoiceNo);
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            // Load invoice items
            String itemsSql = "SELECT sii.*, p.prod_name " +
                            "FROM sales_invoice_items sii " +
                            "LEFT JOIN products p ON sii.prod_code = p.prod_code " +
                            "WHERE sii.inv_id = ?";

            PreparedStatement itemsStmt = connection.prepareStatement(itemsSql);
            itemsStmt.setInt(1, rs.getInt("inv_id"));
            ResultSet itemsRs = itemsStmt.executeQuery();

            DefaultTableModel itemsModel = new DefaultTableModel(
                new String[]{"Product Code", "Product Name", "Quantity", "Unit Price", "Discount", "Rate", "Line Total"}, 0);

            while (itemsRs.next()) {
                Object[] row = {
                    itemsRs.getString("prod_code"),
                    itemsRs.getString("prod_name"),
                    itemsRs.getDouble("quantity"),
                    itemsRs.getDouble("unit_price"),
                    itemsRs.getDouble("discount_percent"),
                    itemsRs.getDouble("unit_price") - itemsRs.getDouble("discount_percent"),
                    itemsRs.getDouble("line_total")
                };
                itemsModel.addRow(row);
            }

            // Create preview dialog
            showInvoicePreviewDialog(
                "Sales Invoice - " + invoiceNo,
                rs.getString("inv_number"),
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("inv_date")),
                rs.getString("cust_name"),
                rs.getString("city") != null ? rs.getString("city") : "",
                itemsModel,
                rs.getDouble("sub_total"),
                rs.getDouble("discount_amount"),
                rs.getDouble("tax_amount"),
                rs.getDouble("total_amount")
            );

            itemsRs.close();
            itemsStmt.close();
        } else {
            JOptionPane.showMessageDialog(this, "Invoice not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showPurchaseInvoicePreview(String invoiceNo) throws SQLException {
        String sql = "SELECT pi.*, s.supplier_name, s.city " +
                    "FROM purchase_invoices pi " +
                    "LEFT JOIN suppliers s ON pi.supplier_code = s.supplier_code " +
                    "WHERE pi.inv_number = ? AND pi.comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, invoiceNo);
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            String itemsSql = "SELECT pii.*, p.prod_name " +
                            "FROM purchase_invoice_items pii " +
                            "LEFT JOIN products p ON pii.prod_code = p.prod_code " +
                            "WHERE pii.inv_id = ?";

            PreparedStatement itemsStmt = connection.prepareStatement(itemsSql);
            itemsStmt.setInt(1, rs.getInt("inv_id"));
            ResultSet itemsRs = itemsStmt.executeQuery();

            DefaultTableModel itemsModel = new DefaultTableModel(
                new String[]{"Product Code", "Product Name", "Quantity", "Unit Price", "Discount", "Rate", "Line Total"}, 0);

            while (itemsRs.next()) {
                Object[] row = {
                    itemsRs.getString("prod_code"),
                    itemsRs.getString("prod_name"),
                    itemsRs.getDouble("quantity"),
                    itemsRs.getDouble("unit_price"),
                    itemsRs.getDouble("discount_percent"),
                    itemsRs.getDouble("unit_price") - itemsRs.getDouble("discount_percent"),
                    itemsRs.getDouble("line_total")
                };
                itemsModel.addRow(row);
            }

            showInvoicePreviewDialog(
                "Purchase Invoice - " + invoiceNo,
                rs.getString("inv_number"),
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("inv_date")),
                rs.getString("supplier_name"),
                rs.getString("city") != null ? rs.getString("city") : "",
                itemsModel,
                rs.getDouble("sub_total"),
                rs.getDouble("discount_amount"),
                rs.getDouble("tax_amount"),
                rs.getDouble("total_amount")
            );

            itemsRs.close();
            itemsStmt.close();
        } else {
            JOptionPane.showMessageDialog(this, "Invoice not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showCashReceiptPreview(String receiptNo) throws SQLException {
        String sql = "SELECT pr.*, c.cust_name " +
                    "FROM payment_receipts pr " +
                    "LEFT JOIN customers c ON pr.cust_code = c.cust_code " +
                    "WHERE pr.receipt_number = ? AND pr.comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, receiptNo);
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            showSimpleVoucherPreviewDialog(
                "Cash Receipt - " + receiptNo,
                receiptNo,
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("receipt_date")),
                "Customer: " + rs.getString("cust_name"),
                rs.getDouble("total_amount"),
                rs.getString("description") != null ? rs.getString("description") : ""
            );
        } else {
            JOptionPane.showMessageDialog(this, "Receipt not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showExpensePreview(String expenseId) throws SQLException {
        // Extract numeric ID from "EXP-123" format
        String numericId = expenseId.replace("EXP-", "");

        String sql = "SELECT e.*, eh.head_name " +
                    "FROM expenses e " +
                    "LEFT JOIN expense_heads eh ON e.head_code = eh.head_code " +
                    "WHERE e.expense_id = ? AND e.comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, Integer.parseInt(numericId));
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            showSimpleVoucherPreviewDialog(
                "Expense Voucher - " + expenseId,
                expenseId,
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("expense_date")),
                "Expense Head: " + rs.getString("head_name"),
                rs.getDouble("amount"),
                rs.getString("remarks") != null ? rs.getString("remarks") : ""
            );
        } else {
            JOptionPane.showMessageDialog(this, "Expense not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showDiscountPreview(String voucherNo) throws SQLException {
        String sql = "SELECT dv.*, c.cust_name " +
                    "FROM discount_vouchers dv " +
                    "LEFT JOIN customers c ON dv.cust_code = c.cust_code " +
                    "WHERE dv.voucher_number = ? AND dv.comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, voucherNo);
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            showSimpleVoucherPreviewDialog(
                "Discount Voucher - " + voucherNo,
                voucherNo,
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("voucher_date")),
                "Customer: " + rs.getString("cust_name"),
                rs.getDouble("discount_amount"),
                rs.getString("reason") != null ? rs.getString("reason") : ""
            );
        } else {
            JOptionPane.showMessageDialog(this, "Discount voucher not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showLoanTakenPreview(String loanId) throws SQLException {
        String numericId = loanId.replace("LOAN-", "");

        String sql = "SELECT * FROM loan_taken " +
                    "WHERE loan_id = ? AND comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, Integer.parseInt(numericId));
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            showSimpleVoucherPreviewDialog(
                "Loan Taken - " + loanId,
                loanId,
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("loan_date")),
                "Party: " + rs.getString("party_name"),
                rs.getDouble("amount"),
                rs.getString("remarks") != null ? rs.getString("remarks") : ""
            );
        } else {
            JOptionPane.showMessageDialog(this, "Loan not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showLoanReturnPreview(String returnId) throws SQLException {
        String numericId = returnId.replace("RETURN-", "");

        String sql = "SELECT * FROM loan_return " +
                    "WHERE return_id = ? AND comp_code = ?";

        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, Integer.parseInt(numericId));
        stmt.setString(2, currentCompanyCode);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            showSimpleVoucherPreviewDialog(
                "Loan Return - " + returnId,
                returnId,
                new SimpleDateFormat("dd/MM/yyyy").format(rs.getDate("return_date")),
                "Party: " + rs.getString("party_name"),
                rs.getDouble("amount"),
                rs.getString("remarks") != null ? rs.getString("remarks") : ""
            );
        } else {
            JOptionPane.showMessageDialog(this, "Loan return not found!", "Error", JOptionPane.ERROR_MESSAGE);
        }

        rs.close();
        stmt.close();
    }

    private void showInvoicePreviewDialog(String title, String invoiceNo, String invoiceDate,
                                         String partyName, String city, DefaultTableModel itemsModel,
                                         double subTotal, double discount, double tax, double total) {
        JDialog previewDialog = new JDialog(this, title, true);
        previewDialog.setSize(900, 700);
        previewDialog.setLocationRelativeTo(this);
        previewDialog.setLayout(new BorderLayout());

        // Create printable panel
        JPanel printablePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int y = 20;
                int x = 40;
                int lineHeight = 20;

                // Title
                g2d.setFont(new Font("Arial", Font.BOLD, 18));
                g2d.drawString(title.contains("Sales") ? "SALES INVOICE" : "PURCHASE INVOICE", x + 200, y);
                y += 30;

                // Company name
                g2d.setFont(new Font("Arial", Font.BOLD, 14));
                g2d.drawString(currentCompanyName, x, y);
                y += 25;

                // Invoice details
                g2d.setFont(new Font("Arial", Font.PLAIN, 12));
                g2d.drawString("Invoice No: " + invoiceNo, x, y);
                g2d.drawString("Date: " + invoiceDate, x + 350, y);
                y += lineHeight + 10;

                // Party details
                g2d.setFont(new Font("Arial", Font.BOLD, 12));
                g2d.drawString("Bill To:", x, y);
                y += lineHeight;
                g2d.setFont(new Font("Arial", Font.PLAIN, 12));
                g2d.drawString(partyName, x + 10, y);
                y += lineHeight;
                if (!city.isEmpty()) {
                    g2d.drawString("City: " + city, x + 10, y);
                    y += lineHeight;
                }
                y += 10;

                // Table header
                g2d.setFont(new Font("Arial", Font.BOLD, 11));
                g2d.drawString("Product", x, y);
                g2d.drawString("Qty", x + 200, y);
                g2d.drawString("Price", x + 260, y);
                g2d.drawString("Disc", x + 330, y);
                g2d.drawString("Rate", x + 390, y);
                g2d.drawString("Total", x + 460, y);
                y += 5;
                g2d.drawLine(x, y, x + 520, y);
                y += 15;

                // Table items
                g2d.setFont(new Font("Arial", Font.PLAIN, 10));
                for (int i = 0; i < itemsModel.getRowCount(); i++) {
                    String prodName = itemsModel.getValueAt(i, 1).toString();
                    if (prodName.length() > 25) prodName = prodName.substring(0, 22) + "...";

                    g2d.drawString(prodName, x, y);
                    g2d.drawString(String.format("%.2f", itemsModel.getValueAt(i, 2)), x + 200, y);
                    g2d.drawString(String.format("%.2f", itemsModel.getValueAt(i, 3)), x + 260, y);
                    g2d.drawString(String.format("%.2f", itemsModel.getValueAt(i, 4)), x + 330, y);
                    g2d.drawString(String.format("%.2f", itemsModel.getValueAt(i, 5)), x + 390, y);
                    g2d.drawString(String.format("%.2f", itemsModel.getValueAt(i, 6)), x + 460, y);
                    y += lineHeight;
                }

                y += 10;
                g2d.drawLine(x, y, x + 520, y);
                y += 20;

                // Totals
                g2d.setFont(new Font("Arial", Font.PLAIN, 12));
                int labelX = x + 320;
                int valueX = x + 460;

                g2d.drawString("Sub Total:", labelX, y);
                g2d.drawString(String.format("%.2f", subTotal), valueX, y);
                y += lineHeight;

                g2d.drawString("Discount:", labelX, y);
                g2d.drawString(String.format("%.2f", discount), valueX, y);
                y += lineHeight;

                g2d.drawString("Tax:", labelX, y);
                g2d.drawString(String.format("%.2f", tax), valueX, y);
                y += lineHeight + 5;

                g2d.drawLine(labelX - 10, y, x + 520, y);
                y += 15;

                g2d.setFont(new Font("Arial", Font.BOLD, 14));
                g2d.drawString("TOTAL:", labelX, y);
                g2d.drawString(String.format("%.2f", total), valueX, y);
            }
        };
        printablePanel.setBackground(Color.WHITE);
        printablePanel.setPreferredSize(new Dimension(600, 550));

        JScrollPane scrollPane = new JScrollPane(printablePanel);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton printButton = new JButton("🖨 Print");
        printButton.setFont(new Font("Arial", Font.BOLD, 12));
        printButton.addActionListener(e -> {
            printComponent(printablePanel, title);
        });

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 12));
        closeButton.addActionListener(e -> previewDialog.dispose());

        buttonPanel.add(printButton);
        buttonPanel.add(closeButton);

        previewDialog.add(scrollPane, BorderLayout.CENTER);
        previewDialog.add(buttonPanel, BorderLayout.SOUTH);

        previewDialog.setVisible(true);
    }

    private void showSimpleVoucherPreviewDialog(String title, String voucherNo, String date,
                                               String partyInfo, double amount, String remarks) {
        JDialog previewDialog = new JDialog(this, title, true);
        previewDialog.setSize(700, 500);
        previewDialog.setLocationRelativeTo(this);
        previewDialog.setLayout(new BorderLayout());

        JPanel printablePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int y = 30;
                int x = 50;
                int lineHeight = 25;

                // Title
                g2d.setFont(new Font("Arial", Font.BOLD, 20));
                String voucherTitle = title.split(" - ")[0].toUpperCase();
                g2d.drawString(voucherTitle, x + 150, y);
                y += 40;

                // Company name
                g2d.setFont(new Font("Arial", Font.BOLD, 14));
                g2d.drawString(currentCompanyName, x, y);
                y += 30;

                // Draw border
                g2d.setStroke(new BasicStroke(2));
                g2d.drawRect(x - 20, y, 550, 200);

                y += 30;

                // Voucher details
                g2d.setFont(new Font("Arial", Font.PLAIN, 13));
                g2d.drawString("Voucher No:", x, y);
                g2d.setFont(new Font("Arial", Font.BOLD, 13));
                g2d.drawString(voucherNo, x + 120, y);
                y += lineHeight;

                g2d.setFont(new Font("Arial", Font.PLAIN, 13));
                g2d.drawString("Date:", x, y);
                g2d.setFont(new Font("Arial", Font.BOLD, 13));
                g2d.drawString(date, x + 120, y);
                y += lineHeight;

                g2d.setFont(new Font("Arial", Font.PLAIN, 13));
                g2d.drawString(partyInfo, x, y);
                y += lineHeight;

                // Amount
                y += 10;
                g2d.setFont(new Font("Arial", Font.PLAIN, 14));
                g2d.drawString("Amount:", x, y);
                g2d.setFont(new Font("Arial", Font.BOLD, 16));
                g2d.drawString("Rs. " + String.format("%,.2f", amount), x + 120, y);
                y += lineHeight + 5;

                // Remarks
                if (!remarks.isEmpty() && !remarks.equals("no")) {
                    g2d.setFont(new Font("Arial", Font.PLAIN, 12));
                    g2d.drawString("Remarks: " + remarks, x, y);
                }

                y += 40;

                // Signature line
                g2d.setFont(new Font("Arial", Font.PLAIN, 11));
                g2d.drawLine(x + 350, y + 30, x + 500, y + 30);
                g2d.drawString("Authorized Signature", x + 370, y + 45);
            }
        };
        printablePanel.setBackground(Color.WHITE);
        printablePanel.setPreferredSize(new Dimension(600, 400));

        JScrollPane scrollPane = new JScrollPane(printablePanel);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton printButton = new JButton("🖨 Print");
        printButton.setFont(new Font("Arial", Font.BOLD, 12));
        printButton.addActionListener(e -> {
            printComponent(printablePanel, title);
        });

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 12));
        closeButton.addActionListener(e -> previewDialog.dispose());

        buttonPanel.add(printButton);
        buttonPanel.add(closeButton);

        previewDialog.add(scrollPane, BorderLayout.CENTER);
        previewDialog.add(buttonPanel, BorderLayout.SOUTH);

        previewDialog.setVisible(true);
    }

    private void printComponent(JPanel component, String jobName) {
        java.awt.print.PrinterJob printerJob = java.awt.print.PrinterJob.getPrinterJob();
        printerJob.setJobName(jobName);

        java.awt.print.PageFormat pageFormat = printerJob.defaultPage();
        pageFormat.setOrientation(java.awt.print.PageFormat.PORTRAIT);

        printerJob.setPrintable((graphics, pf, pageIndex) -> {
            if (pageIndex > 0) {
                return java.awt.print.Printable.NO_SUCH_PAGE;
            }

            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pf.getImageableX(), pf.getImageableY());

            // Scale to fit page
            double scaleX = pf.getImageableWidth() / component.getWidth();
            double scaleY = pf.getImageableHeight() / component.getHeight();
            double scale = Math.min(scaleX, scaleY);
            g2d.scale(scale, scale);

            component.printAll(g2d);

            return java.awt.print.Printable.PAGE_EXISTS;
        }, pageFormat);

        if (printerJob.printDialog()) {
            try {
                printerJob.print();
                JOptionPane.showMessageDialog(this,
                    "Document sent to printer successfully!",
                    "Print Success",
                    JOptionPane.INFORMATION_MESSAGE);
            } catch (java.awt.print.PrinterException e) {
                JOptionPane.showMessageDialog(this,
                    "Print error: " + e.getMessage(),
                    "Print Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Inner class for VIEW button renderer
    class ViewButtonRenderer extends JButton implements TableCellRenderer {
        public ViewButtonRenderer() {
            setOpaque(true);
            setFont(new Font("Arial", Font.BOLD, 10));
            setBackground(new Color(0, 150, 0));
            setForeground(Color.WHITE);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setText("VIEW");
            return this;
        }
    }

    // Inner class for VIEW button editor
    class ViewButtonEditor extends DefaultCellEditor {
        private JButton button;
        private boolean isPushed;
        private int currentRow;

        public ViewButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.setFont(new Font("Arial", Font.BOLD, 10));
            button.setBackground(new Color(0, 150, 0));
            button.setForeground(Color.WHITE);
            button.addActionListener(e -> fireEditingStopped());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            button.setText("VIEW");
            currentRow = row;
            isPushed = true;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            if (isPushed) {
                showVoucherPreview(currentRow);
            }
            isPushed = false;
            return "VIEW";
        }

        @Override
        public boolean stopCellEditing() {
            isPushed = false;
            return super.stopCellEditing();
        }
    }
}
