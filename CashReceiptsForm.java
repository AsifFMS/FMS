import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class CashReceiptsForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Header fields
    private JTextField receiptDateField;
    private JComboBox<String> routeCombo;
    private JTextField totalAmountField;

    // Bulk entry table
    private JTable receiptsTable;
    private DefaultTableModel tableModel;
    private JTextField customerField;
    private JTextField amountField;
    private JTextField remarksField;

    // Buttons
    private JButton saveButton, clearButton, printButton, loadRouteButton;

    // Store current customer info
    private String currentCustomerCode;
    private String currentCustomerName;
    private double currentCustomerBalance;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public CashReceiptsForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Cash Receipts - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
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
        loadRoutes();
    }

    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        headerPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Receipt Information",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        headerPanel.setBackground(Color.WHITE);

        // Date
        JLabel dateLabel = new JLabel("Date:");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 12));
        headerPanel.add(dateLabel);

        receiptDateField = new JTextField(12);
        receiptDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        headerPanel.add(receiptDateField);

        headerPanel.add(Box.createHorizontalStrut(20));

        // Route Filter
        JLabel routeLabel = new JLabel("Select Route:");
        routeLabel.setFont(new Font("Arial", Font.BOLD, 12));
        headerPanel.add(routeLabel);

        routeCombo = new JComboBox<>();
        routeCombo.setPreferredSize(new Dimension(200, 25));
        routeCombo.setBackground(Color.WHITE);
        headerPanel.add(routeCombo);

        loadRouteButton = new JButton("Load Route Customers");
        loadRouteButton.addActionListener(e -> loadCustomersByRoute());
        headerPanel.add(loadRouteButton);

        headerPanel.add(Box.createHorizontalStrut(20));

        // Edit Last Entries button
        JButton editLastButton = new JButton("Edit Last Entries");
        editLastButton.setFont(new Font("Arial", Font.BOLD, 11));
        editLastButton.addActionListener(e -> showEditLastEntries());
        headerPanel.add(editLastButton);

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
            "Customer Receipts",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        // Simple table with 4 columns as requested
        String[] columns = {"Customer Name", "Amount", "Remarks", "Balance"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 1 || column == 2; // Amount and Remarks editable
            }
        };

        receiptsTable = new JTable(tableModel);
        receiptsTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        receiptsTable.setForeground(Color.BLACK);
        receiptsTable.setBackground(Color.WHITE);
        receiptsTable.setGridColor(Color.LIGHT_GRAY);
        receiptsTable.setShowGrid(true);
        receiptsTable.setRowHeight(25);
        receiptsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        receiptsTable.setSelectionBackground(new Color(220, 220, 220));
        receiptsTable.setSelectionForeground(Color.BLACK);

        // Header styling
        JTableHeader header = receiptsTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 13));
        header.setForeground(Color.BLACK);
        header.setBackground(new Color(240, 240, 240));
        header.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        header.setReorderingAllowed(false);

        // Set column widths
        receiptsTable.getColumnModel().getColumn(0).setPreferredWidth(300); // Customer Name
        receiptsTable.getColumnModel().getColumn(1).setPreferredWidth(150); // Amount
        receiptsTable.getColumnModel().getColumn(2).setPreferredWidth(300); // Remarks
        receiptsTable.getColumnModel().getColumn(3).setPreferredWidth(150); // Balance

        // Right align amount and balance columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        receiptsTable.getColumnModel().getColumn(1).setCellRenderer(rightRenderer);
        receiptsTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        // Add listener for amount changes
        tableModel.addTableModelListener(e -> {
            if (e.getColumn() == 1) { // Amount column changed
                updateTotalAmount();
            }
        });

        // Add row selection listener for keyboard entry
        receiptsTable.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    int selectedRow = receiptsTable.getSelectedRow();
                    if (selectedRow >= 0) {
                        tableModel.removeRow(selectedRow);
                        updateTotalAmount();
                    }
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(receiptsTable);
        tableScroll.setBackground(Color.WHITE);
        tableScroll.getViewport().setBackground(Color.WHITE);

        tablePanel.add(tableScroll, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createQuickEntryPanel() {
        JPanel quickEntryPanel = new JPanel(new GridLayout(2, 1, 10, 5));
        quickEntryPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Quick Entry (Press Enter to Add)",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        quickEntryPanel.setBackground(Color.WHITE);

        // Row 1 - Customer field
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row1.setBackground(Color.WHITE);

        // Customer field (accepts code or name)
        JLabel custLabel = new JLabel("Customer Code/Name:");
        custLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row1.add(custLabel);

        customerField = new JTextField(50);
        customerField.setFont(new Font("Arial", Font.PLAIN, 12));
        customerField.addActionListener(e -> {
            // When Enter is pressed, load customer and display full name
            loadCustomerInfoOnEnter();
            if (currentCustomerCode != null) {
                amountField.requestFocus();
            }
        });
        row1.add(customerField);

        // Row 2 - Amount, Remarks, and buttons
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        row2.setBackground(Color.WHITE);

        // Amount field
        JLabel amtLabel = new JLabel("Amount:");
        amtLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(amtLabel);

        amountField = new JTextField(15);
        amountField.setFont(new Font("Arial", Font.PLAIN, 12));
        amountField.addActionListener(e -> remarksField.requestFocus());
        row2.add(amountField);

        // Remarks field
        JLabel remarksLabel = new JLabel("Remarks:");
        remarksLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(remarksLabel);

        remarksField = new JTextField(25);
        remarksField.setText("Payment Received");
        remarksField.setFont(new Font("Arial", Font.PLAIN, 12));
        remarksField.addActionListener(e -> addCustomerToTable());
        row2.add(remarksField);

        // Add button
        JButton addButton = new JButton("Add (Enter)");
        addButton.setFont(new Font("Arial", Font.BOLD, 12));
        addButton.addActionListener(e -> addCustomerToTable());
        row2.add(addButton);

        quickEntryPanel.add(row1);
        quickEntryPanel.add(row2);

        return quickEntryPanel;
    }

    private JPanel createFooterPanel() {
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        footerPanel.setBackground(Color.WHITE);

        saveButton = new JButton("Save All Receipts");
        saveButton.setFont(new Font("Arial", Font.BOLD, 13));
        saveButton.setBackground(new Color(50, 150, 50));
        saveButton.setForeground(Color.WHITE);
        saveButton.addActionListener(e -> saveAllReceipts());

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

    private void setCurrentDate() {
        receiptDateField.setText(dateFormat.format(new Date()));
    }

    private void loadRoutes() {
        try {
            routeCombo.removeAllItems();
            routeCombo.addItem("All Routes");

            String sql = "SELECT DISTINCT route FROM customers WHERE comp_code = ? AND route IS NOT NULL AND route != '' AND is_active = 'Y' ORDER BY route";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                routeCombo.addItem(rs.getString("route"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading routes: " + ex.getMessage());
        }
    }

    private void loadCustomersByRoute() {
        String selectedRoute = (String) routeCombo.getSelectedItem();
        if (selectedRoute == null) {
            JOptionPane.showMessageDialog(this, "Please select a route first!");
            return;
        }

        try {
            tableModel.setRowCount(0); // Clear existing data

            StringBuilder sql = new StringBuilder();
            sql.append("SELECT cust_code, cust_name, outstanding_balance ");
            sql.append("FROM customers WHERE comp_code = ? AND is_active = 'Y' ");

            if (!"All Routes".equals(selectedRoute)) {
                sql.append("AND route = ? ");
            }

            sql.append("ORDER BY cust_name");

            PreparedStatement stmt = connection.prepareStatement(sql.toString());
            stmt.setString(1, currentCompanyCode);
            if (!"All Routes".equals(selectedRoute)) {
                stmt.setString(2, selectedRoute);
            }

            ResultSet rs = stmt.executeQuery();

            int loadedCount = 0;
            while (rs.next()) {
                String custCode = rs.getString("cust_code");
                String custName = rs.getString("cust_name");
                double balance = rs.getDouble("outstanding_balance");

                // Add row: Customer Name (with code), Amount, Remarks, Balance
                Object[] row = {
                    custCode + " - " + custName,
                    "",  // Empty amount for user to fill
                    "Payment Received",
                    String.format("%.2f", balance)
                };
                tableModel.addRow(row);
                loadedCount++;
            }

            rs.close();
            stmt.close();

            JOptionPane.showMessageDialog(this,
                "Loaded " + loadedCount + " customers from route: " + selectedRoute);

            // Focus on first row amount field
            if (loadedCount > 0) {
                receiptsTable.setRowSelectionInterval(0, 0);
                receiptsTable.editCellAt(0, 1);
                receiptsTable.getEditorComponent().requestFocus();
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customers: " + ex.getMessage());
        }
    }

    private void loadCustomerInfoOnEnter() {
        String text = customerField.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        // Extract code if text is already in "CODE - NAME" format
        String searchTerm = text;
        if (text.contains(" - ")) {
            searchTerm = text.split(" - ")[0].trim();
        }

        // Search for customer by code or name
        try {
            String sql = "SELECT cust_code, cust_name, outstanding_balance " +
                        "FROM customers " +
                        "WHERE comp_code = ? AND (UPPER(cust_code) = UPPER(?) OR UPPER(cust_name) LIKE UPPER(?)) " +
                        "AND is_active = 'Y' " +
                        "ORDER BY CASE WHEN UPPER(cust_code) = UPPER(?) THEN 0 ELSE 1 END";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, searchTerm);
            stmt.setString(3, "%" + searchTerm + "%");
            stmt.setString(4, searchTerm);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentCustomerCode = rs.getString("cust_code");
                currentCustomerName = rs.getString("cust_name");
                currentCustomerBalance = rs.getDouble("outstanding_balance");

                // Update field to show "CODE - NAME" format
                String displayText = currentCustomerCode + " - " + currentCustomerName;
                customerField.setText(displayText);
                customerField.setCaretPosition(displayText.length());
            } else {
                // Customer not found
                JOptionPane.showMessageDialog(this,
                    "Customer not found: " + searchTerm,
                    "Customer Not Found",
                    JOptionPane.WARNING_MESSAGE);
                currentCustomerCode = null;
                currentCustomerName = null;
                currentCustomerBalance = 0;
                customerField.selectAll();
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading customer: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void addCustomerToTable() {
        // Check if customer is loaded
        if (currentCustomerCode == null || currentCustomerName == null) {
            JOptionPane.showMessageDialog(this, "Please select a valid customer first!");
            customerField.requestFocus();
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

            // Add to table (ALLOW MULTIPLE ENTRIES for same customer)
            Object[] row = {
                currentCustomerCode + " - " + currentCustomerName,
                String.format("%.2f", amount),
                remarksField.getText(),
                String.format("%.2f", currentCustomerBalance)
            };
            tableModel.addRow(row);

            // Clear all entry fields and reset for next customer
            customerField.setText("");
            amountField.setText("");

            // Reset customer info
            currentCustomerCode = null;
            currentCustomerName = null;
            currentCustomerBalance = 0;

            // Return focus to customer field for next entry
            customerField.requestFocus();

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
            Object amountObj = tableModel.getValueAt(i, 1);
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

    private void saveAllReceipts() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No customer receipts to save!");
            return;
        }

        // Confirm save
        int confirm = JOptionPane.showConfirmDialog(this,
            "Save " + tableModel.getRowCount() + " receipts with total amount " + totalAmountField.getText() + "?",
            "Confirm Save",
            JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            connection.setAutoCommit(false);
            int savedCount = 0;
            double totalSavedAmount = 0.0;

            // New format: CompanyName + "rcpt" + auto number (e.g., "ABCCompanyrcpt0001")
            String prefix = currentCompanyName + "rcpt";

            // Get the next receipt number for this company
            // Note: We wrap this in a transaction which provides isolation
            String countSql = "SELECT NVL(MAX(CAST(SUBSTR(receipt_number, LENGTH(?) + 1) AS NUMBER)), 0) AS max_num " +
                             "FROM payment_receipts WHERE receipt_number LIKE ? AND comp_code = ?";
            PreparedStatement countStmt = connection.prepareStatement(countSql);
            countStmt.setString(1, prefix);
            countStmt.setString(2, prefix + "%");
            countStmt.setString(3, currentCompanyCode);
            ResultSet countRs = countStmt.executeQuery();

            int startNum = 1;
            if (countRs.next()) {
                startNum = countRs.getInt("max_num") + 1;
            }
            countRs.close();
            countStmt.close();

            for (int i = 0; i < tableModel.getRowCount(); i++) {
                String customerInfo = (String) tableModel.getValueAt(i, 0);
                Object amountObj = tableModel.getValueAt(i, 1);
                String remarks = (String) tableModel.getValueAt(i, 2);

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

                // Extract customer code from "CODE - NAME" format
                String custCode = customerInfo.split(" - ")[0];

                // Generate unique receipt number with new format
                String receiptNumber = prefix + String.format("%04d", startNum + savedCount);

                // Insert receipt
                String sql = "INSERT INTO payment_receipts (receipt_id, receipt_number, receipt_date, cust_code, comp_code, " +
                            "total_amount, payment_mode, reference_no, bank_name, description, created_by) " +
                            "VALUES (seq_payment_receipts.NEXTVAL, ?, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, ?, 'CASH', '', '', ?, ?)";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, receiptNumber);
                stmt.setString(2, receiptDateField.getText());
                stmt.setString(3, custCode);
                stmt.setString(4, currentCompanyCode);
                stmt.setDouble(5, amount);
                stmt.setString(6, remarks);
                stmt.setString(7, currentUsername);

                stmt.executeUpdate();
                stmt.close();

                // Update customer outstanding balance
                sql = "UPDATE customers SET outstanding_balance = outstanding_balance - ? WHERE cust_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, amount);
                stmt.setString(2, custCode);
                stmt.executeUpdate();
                stmt.close();

                savedCount++;
                totalSavedAmount += amount;
            }

            connection.commit();

            if (savedCount > 0) {
                JOptionPane.showMessageDialog(this,
                    "Successfully saved " + savedCount + " receipts!\n" +
                    "Total Amount: " + String.format("%.2f", totalSavedAmount) + "\n" +
                    "Receipt Numbers: " + prefix + String.format("%04d", startNum) + " to " +
                    prefix + String.format("%04d", startNum + savedCount - 1),
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

                // Clear form for new batch
                clearAll();
            } else {
                JOptionPane.showMessageDialog(this, "No valid receipts to save (all amounts are zero or empty)!");
            }

        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error saving receipts: " + ex.getMessage());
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
        customerField.setText("");
        amountField.setText("");
        remarksField.setText("Payment Received");
        totalAmountField.setText("0.00");
        routeCombo.setSelectedIndex(0);
        setCurrentDate();

        // Reset current customer info
        currentCustomerCode = null;
        currentCustomerName = null;
        currentCustomerBalance = 0;

        customerField.requestFocus();
    }

    private void showEditLastEntries() {
        // Create dialog for selecting date
        JDialog editDialog = new JDialog(this, "Edit Last Entries", true);
        editDialog.setSize(1000, 600);
        editDialog.setLocationRelativeTo(this);
        editDialog.setLayout(new BorderLayout(10, 10));

        // Date selection panel
        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        datePanel.setBackground(Color.WHITE);
        datePanel.setBorder(BorderFactory.createTitledBorder("Select Date"));

        JLabel dateLabel = new JLabel("Select Date:");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 12));
        datePanel.add(dateLabel);

        JTextField dateField = new JTextField(12);
        dateField.setText(dateFormat.format(new Date()));
        datePanel.add(dateField);

        JButton loadButton = new JButton("Load Entries");
        datePanel.add(loadButton);

        // Table to show receipts
        String[] columns = {"Receipt No", "Customer Name", "Amount", "Remarks", "Date", "Action"};
        DefaultTableModel editTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 3 || column == 5; // Amount, Remarks, Action
            }
        };

        JTable editTable = new JTable(editTableModel);
        editTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        editTable.setRowHeight(25);
        editTable.setBackground(Color.WHITE);

        // Set column widths
        editTable.getColumnModel().getColumn(0).setPreferredWidth(150); // Receipt No
        editTable.getColumnModel().getColumn(1).setPreferredWidth(250); // Customer Name
        editTable.getColumnModel().getColumn(2).setPreferredWidth(100); // Amount
        editTable.getColumnModel().getColumn(3).setPreferredWidth(200); // Remarks
        editTable.getColumnModel().getColumn(4).setPreferredWidth(100); // Date
        editTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Action

        // Button renderer for delete
        editTable.getColumnModel().getColumn(5).setCellRenderer(new ButtonRenderer());
        editTable.getColumnModel().getColumn(5).setCellEditor(new DeleteButtonEditor(new JCheckBox(), editTableModel));

        JScrollPane scrollPane = new JScrollPane(editTable);
        scrollPane.setBackground(Color.WHITE);

        // Buttons panel
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonsPanel.setBackground(Color.WHITE);

        JButton saveChangesButton = new JButton("Save Changes");
        saveChangesButton.setFont(new Font("Arial", Font.BOLD, 13));
        saveChangesButton.setBackground(new Color(50, 150, 50));
        saveChangesButton.setForeground(Color.WHITE);

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 13));
        closeButton.addActionListener(e -> editDialog.dispose());

        buttonsPanel.add(saveChangesButton);
        buttonsPanel.add(closeButton);

        editDialog.add(datePanel, BorderLayout.NORTH);
        editDialog.add(scrollPane, BorderLayout.CENTER);
        editDialog.add(buttonsPanel, BorderLayout.SOUTH);

        // Load button action
        loadButton.addActionListener(e -> {
            loadReceiptsByDate(dateField.getText(), editTableModel);
        });

        // Save changes action
        saveChangesButton.addActionListener(e -> {
            saveReceiptChanges(editTableModel);
            JOptionPane.showMessageDialog(editDialog, "Changes saved successfully!");
            loadReceiptsByDate(dateField.getText(), editTableModel); // Reload
        });

        editDialog.setVisible(true);
    }

    private void loadReceiptsByDate(String dateStr, DefaultTableModel model) {
        try {
            model.setRowCount(0);

            String sql = "SELECT pr.receipt_id, pr.receipt_number, pr.receipt_date, " +
                        "c.cust_code || ' - ' || c.cust_name as customer, " +
                        "pr.total_amount, pr.description " +
                        "FROM payment_receipts pr " +
                        "JOIN customers c ON pr.cust_code = c.cust_code " +
                        "WHERE pr.receipt_date = TO_DATE(?, 'dd-MM-yyyy') " +
                        "AND pr.comp_code = ? " +
                        "ORDER BY pr.receipt_number";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, dateStr);
            stmt.setString(2, currentCompanyCode);

            ResultSet rs = stmt.executeQuery();

            int count = 0;
            while (rs.next()) {
                Object[] row = {
                    rs.getString("receipt_number"),
                    rs.getString("customer"),
                    String.format("%.2f", rs.getDouble("total_amount")),
                    rs.getString("description"),
                    dateFormat.format(rs.getDate("receipt_date")),
                    "Delete"
                };
                model.addRow(row);
                count++;
            }

            rs.close();
            stmt.close();

            if (count == 0) {
                JOptionPane.showMessageDialog(this, "No receipts found for date: " + dateStr);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading receipts: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void saveReceiptChanges(DefaultTableModel model) {
        try {
            connection.setAutoCommit(false);

            for (int i = 0; i < model.getRowCount(); i++) {
                String receiptNumber = (String) model.getValueAt(i, 0);
                String amountStr = model.getValueAt(i, 2).toString();
                String remarks = (String) model.getValueAt(i, 3);

                double newAmount = Double.parseDouble(amountStr);

                // Get old amount first
                String selectSql = "SELECT total_amount, cust_code FROM payment_receipts WHERE receipt_number = ?";
                PreparedStatement selectStmt = connection.prepareStatement(selectSql);
                selectStmt.setString(1, receiptNumber);
                ResultSet rs = selectStmt.executeQuery();

                if (rs.next()) {
                    double oldAmount = rs.getDouble("total_amount");
                    String custCode = rs.getString("cust_code");

                    // Update receipt
                    String updateSql = "UPDATE payment_receipts SET total_amount = ?, description = ? WHERE receipt_number = ?";
                    PreparedStatement updateStmt = connection.prepareStatement(updateSql);
                    updateStmt.setDouble(1, newAmount);
                    updateStmt.setString(2, remarks);
                    updateStmt.setString(3, receiptNumber);
                    updateStmt.executeUpdate();
                    updateStmt.close();

                    // Adjust customer balance (reverse old, apply new)
                    double balanceChange = oldAmount - newAmount;
                    String balanceSql = "UPDATE customers SET outstanding_balance = outstanding_balance + ? WHERE cust_code = ?";
                    PreparedStatement balanceStmt = connection.prepareStatement(balanceSql);
                    balanceStmt.setDouble(1, balanceChange);
                    balanceStmt.setString(2, custCode);
                    balanceStmt.executeUpdate();
                    balanceStmt.close();
                }

                rs.close();
                selectStmt.close();
            }

            connection.commit();

        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error saving changes: " + ex.getMessage());
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void printSummary() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No receipts to print!");
            return;
        }

        StringBuilder summary = new StringBuilder();
        summary.append("CASH RECEIPTS SUMMARY\n");
        summary.append("======================\n\n");
        summary.append("Date: ").append(receiptDateField.getText()).append("\n");
        summary.append("Route: ").append(routeCombo.getSelectedItem()).append("\n");
        summary.append("Company: ").append(currentCompanyCode).append("\n");
        summary.append("Created By: ").append(currentUsername).append("\n\n");

        summary.append(String.format("%-40s %15s %30s %15s\n",
            "Customer Name", "Amount", "Remarks", "Balance"));
        summary.append("=".repeat(100)).append("\n");

        double grandTotal = 0;
        int receiptCount = 0;

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String customer = (String) tableModel.getValueAt(i, 0);
            Object amountObj = tableModel.getValueAt(i, 1);
            String remarks = (String) tableModel.getValueAt(i, 2);
            String balance = (String) tableModel.getValueAt(i, 3);

            if (amountObj != null && !amountObj.toString().isEmpty()) {
                try {
                    double amount = Double.parseDouble(amountObj.toString());
                    if (amount > 0) {
                        summary.append(String.format("%-40s %15.2f %30s %15s\n",
                            customer.length() > 40 ? customer.substring(0, 37) + "..." : customer,
                            amount, remarks, balance));
                        grandTotal += amount;
                        receiptCount++;
                    }
                } catch (NumberFormatException e) {
                    // Skip invalid amounts
                }
            }
        }

        summary.append("\n").append("=".repeat(100)).append("\n");
        summary.append(String.format("TOTAL RECEIPTS: %d\n", receiptCount));
        summary.append(String.format("GRAND TOTAL: %.2f\n", grandTotal));
        summary.append("\nGenerated on: ").append(new Date());

        // Print the summary
        JTextArea textArea = new JTextArea(summary.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        textArea.setEditable(false);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(800, 600));

        JOptionPane.showMessageDialog(this, scrollPane, "Receipt Summary", JOptionPane.PLAIN_MESSAGE);
    }

    // Button Renderer for table buttons
    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setText((value == null) ? "Delete" : value.toString());
            return this;
        }
    }

    // Delete Button Editor for Edit Dialog
    class DeleteButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean isPushed;
        private int editingRow;
        private DefaultTableModel model;

        public DeleteButtonEditor(JCheckBox checkBox, DefaultTableModel tableModel) {
            super(checkBox);
            this.model = tableModel;
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            label = (value == null) ? "Delete" : value.toString();
            button.setText(label);
            this.editingRow = row;
            isPushed = true;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            if (isPushed) {
                // Confirm deletion
                int confirm = JOptionPane.showConfirmDialog(CashReceiptsForm.this,
                    "Delete this receipt entry?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION);

                if (confirm == JOptionPane.YES_OPTION) {
                    String receiptNumber = (String) model.getValueAt(editingRow, 0);
                    deleteReceipt(receiptNumber);
                    model.removeRow(editingRow);
                }
            }
            isPushed = false;
            return label;
        }

        @Override
        public boolean stopCellEditing() {
            isPushed = false;
            return super.stopCellEditing();
        }

        private void deleteReceipt(String receiptNumber) {
            try {
                connection.setAutoCommit(false);

                // Get receipt details for reversing customer balance
                String selectSql = "SELECT total_amount, cust_code FROM payment_receipts WHERE receipt_number = ?";
                PreparedStatement selectStmt = connection.prepareStatement(selectSql);
                selectStmt.setString(1, receiptNumber);
                ResultSet rs = selectStmt.executeQuery();

                if (rs.next()) {
                    double amount = rs.getDouble("total_amount");
                    String custCode = rs.getString("cust_code");

                    // Delete receipt
                    String deleteSql = "DELETE FROM payment_receipts WHERE receipt_number = ?";
                    PreparedStatement deleteStmt = connection.prepareStatement(deleteSql);
                    deleteStmt.setString(1, receiptNumber);
                    deleteStmt.executeUpdate();
                    deleteStmt.close();

                    // Reverse customer balance
                    String balanceSql = "UPDATE customers SET outstanding_balance = outstanding_balance + ? WHERE cust_code = ?";
                    PreparedStatement balanceStmt = connection.prepareStatement(balanceSql);
                    balanceStmt.setDouble(1, amount);
                    balanceStmt.setString(2, custCode);
                    balanceStmt.executeUpdate();
                    balanceStmt.close();
                }

                rs.close();
                selectStmt.close();

                connection.commit();

                JOptionPane.showMessageDialog(CashReceiptsForm.this, "Receipt deleted successfully!");

            } catch (SQLException ex) {
                try {
                    connection.rollback();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
                JOptionPane.showMessageDialog(CashReceiptsForm.this,
                    "Error deleting receipt: " + ex.getMessage(),
                    "Delete Error",
                    JOptionPane.ERROR_MESSAGE);
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
