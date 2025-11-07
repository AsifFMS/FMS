import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class SupplierPaymentForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Header fields
    private JTextField paymentDateField;
    private JTextField totalAmountField;

    // Bulk entry table
    private JTable paymentsTable;
    private DefaultTableModel tableModel;
    private JTextField supplierField;
    private JTextField amountField;
    private JTextField remarksField;
    private JTextField invoiceNoField;

    // Buttons
    private JButton saveButton, clearButton, printButton;

    // Store current supplier info
    private String currentSupplierCode;
    private String currentSupplierName;
    private double currentSupplierBalance;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public SupplierPaymentForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Supplier Payments - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;

        // Check permissions before initializing
        if (!checkUserPermissions()) {
            return;
        }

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

        // Header panel
        JPanel headerPanel = createHeaderPanel();

        // Table panel for bulk entry
        JPanel tablePanel = createTablePanel();

        // Quick entry panel
        JPanel quickEntryPanel = createQuickEntryPanel();

        // Footer panel with buttons
        JPanel footerPanel = createFooterPanel();

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(quickEntryPanel, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);
        add(footerPanel, BorderLayout.SOUTH);

        // Set current date
        setCurrentDate();
    }

    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        headerPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Payment Information",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        headerPanel.setBackground(Color.WHITE);

        // Date
        JLabel dateLabel = new JLabel("Payment Date:");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 12));
        headerPanel.add(dateLabel);

        paymentDateField = new JTextField(12);
        paymentDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        headerPanel.add(paymentDateField);

        headerPanel.add(Box.createHorizontalStrut(20));

        // Total Amount
        JLabel totalLabel = new JLabel("Total Amount:");
        totalLabel.setFont(new Font("Arial", Font.BOLD, 12));
        headerPanel.add(totalLabel);

        totalAmountField = new JTextField("0.00", 10);
        totalAmountField.setEditable(false);
        totalAmountField.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalAmountField.setBackground(new Color(240, 240, 240));
        totalAmountField.setHorizontalAlignment(JTextField.RIGHT);
        headerPanel.add(totalAmountField);

        return headerPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Supplier Payments",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        // Table with columns
        String[] columns = {"Supplier Name", "Invoice No", "Amount", "Remarks", "Balance"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 1 || column == 2 || column == 3; // Invoice No, Amount, Remarks editable
            }
        };

        paymentsTable = new JTable(tableModel);
        paymentsTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        paymentsTable.setForeground(Color.BLACK);
        paymentsTable.setBackground(Color.WHITE);
        paymentsTable.setGridColor(Color.LIGHT_GRAY);
        paymentsTable.setShowGrid(true);
        paymentsTable.setRowHeight(25);
        paymentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        paymentsTable.setSelectionBackground(new Color(220, 220, 220));
        paymentsTable.setSelectionForeground(Color.BLACK);

        // Header styling
        JTableHeader header = paymentsTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 13));
        header.setForeground(Color.BLACK);
        header.setBackground(new Color(240, 240, 240));
        header.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        header.setReorderingAllowed(false);

        // Set column widths
        paymentsTable.getColumnModel().getColumn(0).setPreferredWidth(300); // Supplier Name
        paymentsTable.getColumnModel().getColumn(1).setPreferredWidth(150); // Invoice No
        paymentsTable.getColumnModel().getColumn(2).setPreferredWidth(150); // Amount
        paymentsTable.getColumnModel().getColumn(3).setPreferredWidth(300); // Remarks
        paymentsTable.getColumnModel().getColumn(4).setPreferredWidth(150); // Balance

        // Right align amount and balance columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        paymentsTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
        paymentsTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        // Add listener for amount changes
        tableModel.addTableModelListener(e -> {
            if (e.getColumn() == 2) { // Amount column changed
                updateTotalAmount();
            }
        });

        // Add row selection listener for keyboard entry
        paymentsTable.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    int selectedRow = paymentsTable.getSelectedRow();
                    if (selectedRow >= 0) {
                        tableModel.removeRow(selectedRow);
                        updateTotalAmount();
                    }
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(paymentsTable);
        tableScroll.setBackground(Color.WHITE);
        tableScroll.getViewport().setBackground(Color.WHITE);

        tablePanel.add(tableScroll, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createQuickEntryPanel() {
        JPanel quickEntryPanel = new JPanel(new GridLayout(3, 1, 10, 5));
        quickEntryPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Quick Entry (Press Enter to Add)",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        quickEntryPanel.setBackground(Color.WHITE);

        // Row 1 - Supplier field
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row1.setBackground(Color.WHITE);

        JLabel suppLabel = new JLabel("Supplier Code/Name:");
        suppLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row1.add(suppLabel);

        supplierField = new JTextField(50);
        supplierField.setFont(new Font("Arial", Font.PLAIN, 12));
        supplierField.addActionListener(e -> {
            loadSupplierInfoOnEnter();
            if (currentSupplierCode != null) {
                invoiceNoField.requestFocus();
            }
        });
        row1.add(supplierField);

        // Row 2 - Invoice No and Amount
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row2.setBackground(Color.WHITE);

        JLabel invLabel = new JLabel("Invoice No:");
        invLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(invLabel);

        invoiceNoField = new JTextField(15);
        invoiceNoField.setFont(new Font("Arial", Font.PLAIN, 12));
        invoiceNoField.addActionListener(e -> amountField.requestFocus());
        row2.add(invoiceNoField);

        JLabel amtLabel = new JLabel("Amount:");
        amtLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(amtLabel);

        amountField = new JTextField(15);
        amountField.setFont(new Font("Arial", Font.PLAIN, 12));
        amountField.addActionListener(e -> remarksField.requestFocus());
        row2.add(amtLabel);
        row2.add(amountField);

        // Row 3 - Remarks and Add button
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row3.setBackground(Color.WHITE);

        JLabel remarksLabel = new JLabel("Remarks:");
        remarksLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row3.add(remarksLabel);

        remarksField = new JTextField(25);
        remarksField.setText("Payment to Supplier");
        remarksField.setFont(new Font("Arial", Font.PLAIN, 12));
        remarksField.addActionListener(e -> addSupplierToTable());
        row3.add(remarksField);

        // Add button
        JButton addButton = new JButton("Add (Enter)");
        addButton.setFont(new Font("Arial", Font.BOLD, 12));
        addButton.addActionListener(e -> addSupplierToTable());
        row3.add(addButton);

        quickEntryPanel.add(row1);
        quickEntryPanel.add(row2);
        quickEntryPanel.add(row3);

        return quickEntryPanel;
    }

    private JPanel createFooterPanel() {
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        footerPanel.setBackground(Color.WHITE);

        saveButton = new JButton("Save All Payments");
        saveButton.setFont(new Font("Arial", Font.BOLD, 13));
        saveButton.setBackground(new Color(50, 150, 50));
        saveButton.setForeground(Color.WHITE);
        saveButton.addActionListener(e -> saveAllPayments());

        clearButton = new JButton("Clear All");
        clearButton.setFont(new Font("Arial", Font.BOLD, 13));
        clearButton.addActionListener(e -> clearAll());

        printButton = new JButton("Print Summary");
        printButton.setFont(new Font("Arial", Font.BOLD, 13));
        printButton.addActionListener(e -> printSummary());

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 13));
        closeButton.addActionListener(e -> dispose());

        footerPanel.add(saveButton);
        footerPanel.add(clearButton);
        footerPanel.add(printButton);
        footerPanel.add(closeButton);

        return footerPanel;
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
            String permSql = "SELECT COUNT(*) FROM user_permissions WHERE username = ? AND permission_code = 'access_supplier_payment' AND granted = 'Y'";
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
                    "You don't have permission to access Supplier Payment.\n" +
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

    private void setCurrentDate() {
        paymentDateField.setText(dateFormat.format(new Date()));
    }

    private void loadSupplierInfoOnEnter() {
        String text = supplierField.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        // Extract code if text is already in "CODE - NAME" format
        String searchTerm = text;
        if (text.contains(" - ")) {
            searchTerm = text.split(" - ")[0].trim();
        }

        // Search for supplier by code or name
        try {
            String sql = "SELECT supplier_code, supplier_name, outstanding_balance " +
                        "FROM suppliers " +
                        "WHERE comp_code = ? AND (UPPER(supplier_code) = UPPER(?) OR UPPER(supplier_name) LIKE UPPER(?)) " +
                        "AND is_active = 'Y' " +
                        "ORDER BY CASE WHEN UPPER(supplier_code) = UPPER(?) THEN 0 ELSE 1 END";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, searchTerm);
            stmt.setString(3, "%" + searchTerm + "%");
            stmt.setString(4, searchTerm);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentSupplierCode = rs.getString("supplier_code");
                currentSupplierName = rs.getString("supplier_name");
                currentSupplierBalance = rs.getDouble("outstanding_balance");

                // Update field to show "CODE - NAME" format
                String displayText = currentSupplierCode + " - " + currentSupplierName;
                supplierField.setText(displayText);
                supplierField.setCaretPosition(displayText.length());
            } else {
                // Supplier not found
                JOptionPane.showMessageDialog(this,
                    "Supplier not found: " + searchTerm,
                    "Supplier Not Found",
                    JOptionPane.WARNING_MESSAGE);
                currentSupplierCode = null;
                currentSupplierName = null;
                currentSupplierBalance = 0;
                supplierField.selectAll();
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading supplier: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void addSupplierToTable() {
        // Check if supplier is loaded
        if (currentSupplierCode == null || currentSupplierName == null) {
            JOptionPane.showMessageDialog(this, "Please select a valid supplier first!");
            supplierField.requestFocus();
            return;
        }

        String amountStr = amountField.getText().trim();
        if (amountStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter amount!");
            amountField.requestFocus();
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "Amount must be greater than zero!");
                amountField.requestFocus();
                return;
            }

            // Add to table
            Object[] row = {
                currentSupplierCode + " - " + currentSupplierName,
                invoiceNoField.getText().trim(),
                String.format("%.2f", amount),
                remarksField.getText(),
                String.format("%.2f", currentSupplierBalance)
            };
            tableModel.addRow(row);

            // Clear entry fields and reset for next supplier
            supplierField.setText("");
            invoiceNoField.setText("");
            amountField.setText("");

            // Reset supplier info
            currentSupplierCode = null;
            currentSupplierName = null;
            currentSupplierBalance = 0;

            // Return focus to supplier field for next entry
            supplierField.requestFocus();

            // Update total
            updateTotalAmount();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid amount format!");
            amountField.requestFocus();
        }
    }

    private void updateTotalAmount() {
        double total = 0.0;

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            Object amountObj = tableModel.getValueAt(i, 2);
            if (amountObj != null && !amountObj.toString().isEmpty()) {
                try {
                    total += Double.parseDouble(amountObj.toString());
                } catch (NumberFormatException e) {
                    // Skip invalid amounts
                }
            }
        }

        totalAmountField.setText(String.format("%.2f", total));
    }

    private void saveAllPayments() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No supplier payments to save!");
            return;
        }

        // Confirm save
        int confirm = JOptionPane.showConfirmDialog(this,
            "Save " + tableModel.getRowCount() + " payments with total amount " + totalAmountField.getText() + "?",
            "Confirm Save",
            JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            connection.setAutoCommit(false);
            int savedCount = 0;
            double totalSavedAmount = 0.0;

            String paymentDate = paymentDateField.getText();

            for (int i = 0; i < tableModel.getRowCount(); i++) {
                String supplierInfo = (String) tableModel.getValueAt(i, 0);
                String invoiceNo = (String) tableModel.getValueAt(i, 1);
                Object amountObj = tableModel.getValueAt(i, 2);
                String remarks = (String) tableModel.getValueAt(i, 3);

                if (amountObj == null || amountObj.toString().isEmpty()) {
                    continue; // Skip empty amounts
                }

                double amount = 0;
                try {
                    amount = Double.parseDouble(amountObj.toString());
                } catch (NumberFormatException e) {
                    continue; // Skip invalid amounts
                }

                if (amount <= 0) continue;

                // Extract supplier code from "CODE - NAME" format
                String supplierCode = supplierInfo.split(" - ")[0];

                // Insert payment record
                String sql = "INSERT INTO supplier_payments (payment_id, payment_date, supplier_code, comp_code, " +
                            "invoice_no, payment_amount, payment_mode, remarks, created_by) " +
                            "VALUES (seq_supplier_payments.NEXTVAL, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, ?, ?, 'CASH', ?, ?)";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, paymentDate);
                stmt.setString(2, supplierCode);
                stmt.setString(3, currentCompanyCode);
                stmt.setString(4, invoiceNo);
                stmt.setDouble(5, amount);
                stmt.setString(6, remarks);
                stmt.setString(7, currentUsername);

                stmt.executeUpdate();
                stmt.close();

                // Update supplier outstanding balance (reduce it)
                sql = "UPDATE suppliers SET outstanding_balance = outstanding_balance - ? WHERE supplier_code = ? AND comp_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, amount);
                stmt.setString(2, supplierCode);
                stmt.setString(3, currentCompanyCode);
                stmt.executeUpdate();
                stmt.close();

                // Record in cash balance sheet (payment OUT reduces cash)
                sql = "INSERT INTO cash_balance (trans_id, trans_date, trans_type, description, debit_amount, credit_amount, comp_code, created_by) " +
                      "VALUES (seq_cash_balance.NEXTVAL, TO_DATE(?, 'dd-MM-yyyy'), 'SUPPLIER_PAYMENT', ?, 0, ?, ?, ?)";
                stmt = connection.prepareStatement(sql);
                stmt.setString(1, paymentDate);
                stmt.setString(2, "Payment to " + supplierInfo + " - Inv: " + invoiceNo);
                stmt.setDouble(3, amount);
                stmt.setString(4, currentCompanyCode);
                stmt.setString(5, currentUsername);
                stmt.executeUpdate();
                stmt.close();

                savedCount++;
                totalSavedAmount += amount;
            }

            connection.commit();

            if (savedCount > 0) {
                JOptionPane.showMessageDialog(this,
                    "Successfully saved " + savedCount + " payments!\n" +
                    "Total Amount Paid: " + String.format("%.2f", totalSavedAmount),
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

                // Clear form for new batch
                clearAll();
            } else {
                JOptionPane.showMessageDialog(this, "No valid payments to save (all amounts are zero or empty)!");
            }

        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error saving payments: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void clearAll() {
        tableModel.setRowCount(0);
        supplierField.setText("");
        invoiceNoField.setText("");
        amountField.setText("");
        remarksField.setText("Payment to Supplier");
        totalAmountField.setText("0.00");
        setCurrentDate();

        // Reset current supplier info
        currentSupplierCode = null;
        currentSupplierName = null;
        currentSupplierBalance = 0;

        supplierField.requestFocus();
    }

    private void printSummary() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No payments to print!");
            return;
        }

        StringBuilder summary = new StringBuilder();
        summary.append("SUPPLIER PAYMENTS SUMMARY\n");
        summary.append("=========================\n\n");
        summary.append("Date: ").append(paymentDateField.getText()).append("\n");
        summary.append("Company: ").append(currentCompanyCode).append("\n");
        summary.append("Created By: ").append(currentUsername).append("\n\n");

        summary.append(String.format("%-40s %-20s %15s %30s %15s\n",
            "Supplier Name", "Invoice No", "Amount", "Remarks", "Balance"));
        summary.append("=".repeat(120)).append("\n");

        double grandTotal = 0;
        int paymentCount = 0;

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String supplier = (String) tableModel.getValueAt(i, 0);
            String invoiceNo = (String) tableModel.getValueAt(i, 1);
            Object amountObj = tableModel.getValueAt(i, 2);
            String remarks = (String) tableModel.getValueAt(i, 3);
            String balance = (String) tableModel.getValueAt(i, 4);

            if (amountObj != null && !amountObj.toString().isEmpty()) {
                try {
                    double amount = Double.parseDouble(amountObj.toString());
                    if (amount > 0) {
                        summary.append(String.format("%-40s %-20s %15.2f %30s %15s\n",
                            supplier.length() > 40 ? supplier.substring(0, 37) + "..." : supplier,
                            invoiceNo, amount, remarks, balance));
                        grandTotal += amount;
                        paymentCount++;
                    }
                } catch (NumberFormatException e) {
                    // Skip invalid amounts
                }
            }
        }

        summary.append("\n").append("=".repeat(120)).append("\n");
        summary.append(String.format("TOTAL PAYMENTS: %d\n", paymentCount));
        summary.append(String.format("GRAND TOTAL: %.2f\n", grandTotal));
        summary.append("\nGenerated on: ").append(new Date());

        // Print the summary
        JTextArea textArea = new JTextArea(summary.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        textArea.setEditable(false);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(800, 600));

        JOptionPane.showMessageDialog(this, scrollPane, "Payment Summary", JOptionPane.PLAIN_MESSAGE);
    }
}
