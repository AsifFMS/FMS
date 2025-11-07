import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public class SalesReturnForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;
    private PermissionManager permissionManager;

    // Header Components
    private JTextField returnNumberField;
    private JTextField returnDateField;
    private JTextField originalInvNumberField;
    private JTextField custCodeField;
    private JTextField custNameField;
    private JTextField custBalanceField;
    private JTextArea reasonTextArea;

    // Items Panel Components
    private JTable itemsTable;
    private DefaultTableModel itemsModel;
    private JTextField prodCodeField;
    private JTextField quantityField;

    // Footer Components
    private JLabel subTotalLabel;
    private JLabel discountLabel;
    private JTextField taxField;
    private JLabel totalLabel;

    // Buttons
    private JButton saveButton;
    private JButton clearButton;
    private JButton loadInvoiceButton;
    private JButton printButton;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public SalesReturnForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Sales Return - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        this.permissionManager = new PermissionManager(connection);

        initializeForm();
        generateReturnNumber();
        setReturnDateToday();
    }

    private void initializeForm() {
        setLayout(new BorderLayout(10, 10));
        setSize(1200, 700);
        setLocationRelativeTo(getParent());

        // Main Panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        // Add panels
        mainPanel.add(createHeaderPanel(), BorderLayout.NORTH);
        mainPanel.add(createItemsPanel(), BorderLayout.CENTER);
        mainPanel.add(createFooterPanel(), BorderLayout.SOUTH);

        add(mainPanel);

        // Check permissions
        if (!permissionManager.hasPermission(currentUsername, "can_create_return")) {
            saveButton.setEnabled(false);
            JOptionPane.showMessageDialog(this,
                "You don't have permission to create sales returns.",
                "Permission Denied",
                JOptionPane.WARNING_MESSAGE);
        }
    }

    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new GridBagLayout());
        headerPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            "Return Information",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1
        gbc.gridx = 0; gbc.gridy = 0;
        headerPanel.add(new JLabel("Return Number:"), gbc);

        gbc.gridx = 1;
        returnNumberField = new JTextField(20);
        returnNumberField.setEditable(false);
        returnNumberField.setBackground(Color.LIGHT_GRAY);
        headerPanel.add(returnNumberField, gbc);

        gbc.gridx = 2;
        headerPanel.add(new JLabel("Return Date:"), gbc);

        gbc.gridx = 3;
        JPanel datePanel = new JPanel(new BorderLayout());
        returnDateField = new JTextField(15);
        JButton calendarButton = new JButton("...");
        calendarButton.setPreferredSize(new Dimension(30, 25));
        calendarButton.addActionListener(e -> showCalendar());
        datePanel.add(returnDateField, BorderLayout.CENTER);
        datePanel.add(calendarButton, BorderLayout.EAST);
        headerPanel.add(datePanel, gbc);

        // Row 2
        gbc.gridx = 0; gbc.gridy = 1;
        headerPanel.add(new JLabel("Original Invoice:"), gbc);

        gbc.gridx = 1;
        JPanel invPanel = new JPanel(new BorderLayout());
        originalInvNumberField = new JTextField(20);
        loadInvoiceButton = new JButton("Load");
        loadInvoiceButton.addActionListener(e -> loadOriginalInvoice());
        invPanel.add(originalInvNumberField, BorderLayout.CENTER);
        invPanel.add(loadInvoiceButton, BorderLayout.EAST);
        headerPanel.add(invPanel, gbc);

        gbc.gridx = 2;
        headerPanel.add(new JLabel("Customer Code:"), gbc);

        gbc.gridx = 3;
        JPanel custPanel = new JPanel(new BorderLayout());
        custCodeField = new JTextField(15);
        JButton custSearchButton = new JButton("...");
        custSearchButton.setPreferredSize(new Dimension(30, 25));
        custSearchButton.addActionListener(e -> searchCustomer());
        custPanel.add(custCodeField, BorderLayout.CENTER);
        custPanel.add(custSearchButton, BorderLayout.EAST);
        custCodeField.addActionListener(e -> loadCustomerDetails());
        headerPanel.add(custPanel, gbc);

        // Row 3
        gbc.gridx = 0; gbc.gridy = 2;
        headerPanel.add(new JLabel("Customer Name:"), gbc);

        gbc.gridx = 1;
        custNameField = new JTextField(20);
        custNameField.setEditable(false);
        custNameField.setBackground(Color.LIGHT_GRAY);
        headerPanel.add(custNameField, gbc);

        gbc.gridx = 2;
        headerPanel.add(new JLabel("Outstanding Balance:"), gbc);

        gbc.gridx = 3;
        custBalanceField = new JTextField(15);
        custBalanceField.setEditable(false);
        custBalanceField.setBackground(Color.LIGHT_GRAY);
        headerPanel.add(custBalanceField, gbc);

        // Row 4 - Reason for Return
        gbc.gridx = 0; gbc.gridy = 3;
        headerPanel.add(new JLabel("Reason for Return:"), gbc);

        gbc.gridx = 1; gbc.gridwidth = 3;
        reasonTextArea = new JTextArea(3, 20);
        reasonTextArea.setLineWrap(true);
        reasonTextArea.setWrapStyleWord(true);
        JScrollPane reasonScroll = new JScrollPane(reasonTextArea);
        headerPanel.add(reasonScroll, gbc);

        return headerPanel;
    }

    private JPanel createItemsPanel() {
        JPanel itemsPanel = new JPanel(new BorderLayout(5, 5));
        itemsPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            "Return Items",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)));

        // Input Panel
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        inputPanel.add(new JLabel("Product Code:"));
        prodCodeField = new JTextField(15);
        prodCodeField.addActionListener(e -> addReturnItem());
        inputPanel.add(prodCodeField);

        inputPanel.add(new JLabel("Quantity:"));
        quantityField = new JTextField(10);
        quantityField.addActionListener(e -> addReturnItem());
        inputPanel.add(quantityField);

        JButton addButton = new JButton("Add Item");
        addButton.addActionListener(e -> addReturnItem());
        inputPanel.add(addButton);

        // Table
        String[] columns = {"Product Code", "Product Name", "Quantity", "Unit Price", "Discount %", "Line Total", "Action"};
        itemsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 4 || column == 6; // Quantity, Discount, Action
            }
        };

        itemsTable = new JTable(itemsModel);
        itemsTable.setRowHeight(30);
        itemsTable.getTableHeader().setReorderingAllowed(false);

        // Set column widths
        itemsTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        itemsTable.getColumnModel().getColumn(1).setPreferredWidth(250);
        itemsTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        itemsTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        itemsTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        itemsTable.getColumnModel().getColumn(5).setPreferredWidth(120);
        itemsTable.getColumnModel().getColumn(6).setPreferredWidth(80);

        // Delete button column
        itemsTable.getColumnModel().getColumn(6).setCellRenderer(new ButtonRenderer());
        itemsTable.getColumnModel().getColumn(6).setCellEditor(new ButtonEditor(new JCheckBox()));

        // Update totals on quantity or discount change
        itemsModel.addTableModelListener(e -> {
            if (e.getColumn() == 2 || e.getColumn() == 4) {
                updateLineTotal(e.getFirstRow());
                updateTotals();
            }
        });

        JScrollPane tableScroll = new JScrollPane(itemsTable);

        itemsPanel.add(inputPanel, BorderLayout.NORTH);
        itemsPanel.add(tableScroll, BorderLayout.CENTER);

        return itemsPanel;
    }

    private JPanel createFooterPanel() {
        JPanel footerPanel = new JPanel(new BorderLayout(10, 10));

        // Totals Panel
        JPanel totalsPanel = new JPanel(new GridBagLayout());
        totalsPanel.setBorder(BorderFactory.createTitledBorder("Totals"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.anchor = GridBagConstraints.EAST;

        gbc.gridx = 0; gbc.gridy = 0;
        totalsPanel.add(new JLabel("Sub Total:"), gbc);
        gbc.gridx = 1;
        subTotalLabel = new JLabel("0.00");
        subTotalLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalsPanel.add(subTotalLabel, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        totalsPanel.add(new JLabel("Discount:"), gbc);
        gbc.gridx = 1;
        discountLabel = new JLabel("0.00");
        discountLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalsPanel.add(discountLabel, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        totalsPanel.add(new JLabel("Tax (GST):"), gbc);
        gbc.gridx = 1;
        taxField = new JTextField("0.00");
        taxField.setFont(new Font("Arial", Font.BOLD, 14));
        taxField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                updateTotal();
            }
        });
        totalsPanel.add(taxField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        totalsPanel.add(new JLabel("Total Amount:"), gbc);
        gbc.gridx = 1;
        totalLabel = new JLabel("0.00");
        totalLabel.setFont(new Font("Arial", Font.BOLD, 16));
        totalLabel.setForeground(new Color(0, 128, 0));
        totalsPanel.add(totalLabel, gbc);

        // Buttons Panel
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));

        saveButton = new JButton("Save Return");
        saveButton.addActionListener(e -> saveReturn());
        buttonsPanel.add(saveButton);

        clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> clearForm());
        buttonsPanel.add(clearButton);

        printButton = new JButton("Print");
        printButton.addActionListener(e -> printReturn());
        buttonsPanel.add(printButton);

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonsPanel.add(closeButton);

        footerPanel.add(totalsPanel, BorderLayout.CENTER);
        footerPanel.add(buttonsPanel, BorderLayout.SOUTH);

        return footerPanel;
    }

    private void generateReturnNumber() {
        try {
            String prefix = "RET-" + Calendar.getInstance().get(Calendar.YEAR) + "-";
            String query = "SELECT MAX(CAST(SUBSTR(return_number, LENGTH(?) + 1) AS NUMBER)) " +
                          "FROM sales_returns WHERE return_number LIKE ? AND comp_code = ?";

            PreparedStatement pstmt = connection.prepareStatement(query);
            pstmt.setString(1, prefix);
            pstmt.setString(2, prefix + "%");
            pstmt.setString(3, currentCompanyCode);

            ResultSet rs = pstmt.executeQuery();
            int nextNumber = 1;
            if (rs.next() && rs.getObject(1) != null) {
                nextNumber = rs.getInt(1) + 1;
            }

            returnNumberField.setText(prefix + String.format("%04d", nextNumber));
            rs.close();
            pstmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error generating return number: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setReturnDateToday() {
        returnDateField.setText(dateFormat.format(new Date()));
    }

    private void showCalendar() {
        JDialog calendarDialog = new JDialog(this, "Select Date", true);
        calendarDialog.setLayout(new BorderLayout());

        JCalendar calendar = new JCalendar();
        calendarDialog.add(calendar, BorderLayout.CENTER);

        JButton selectButton = new JButton("Select");
        selectButton.addActionListener(e -> {
            returnDateField.setText(dateFormat.format(calendar.getSelectedDate()));
            calendarDialog.dispose();
        });

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(selectButton);
        calendarDialog.add(buttonPanel, BorderLayout.SOUTH);

        calendarDialog.setSize(300, 300);
        calendarDialog.setLocationRelativeTo(this);
        calendarDialog.setVisible(true);
    }

    private void loadOriginalInvoice() {
        String invNumber = originalInvNumberField.getText().trim();
        if (invNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please enter an invoice number.",
                "Input Required",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // Load invoice header
            String headerQuery = "SELECT inv_id, cust_code, inv_date FROM sales_invoices " +
                               "WHERE inv_number = ? AND comp_code = ?";
            PreparedStatement pstmt = connection.prepareStatement(headerQuery);
            pstmt.setString(1, invNumber);
            pstmt.setString(2, currentCompanyCode);

            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) {
                JOptionPane.showMessageDialog(this,
                    "Invoice not found.",
                    "Not Found",
                    JOptionPane.WARNING_MESSAGE);
                rs.close();
                pstmt.close();
                return;
            }

            int invId = rs.getInt("inv_id");
            String custCode = rs.getString("cust_code");

            rs.close();
            pstmt.close();

            // Set customer code and load details
            custCodeField.setText(custCode);
            loadCustomerDetails();

            // Load invoice items
            String itemsQuery = "SELECT si.prod_code, p.prod_name, si.quantity, si.unit_price, " +
                               "si.discount_percent, si.line_total " +
                               "FROM sales_invoice_items si " +
                               "JOIN products p ON si.prod_code = p.prod_code " +
                               "WHERE si.inv_id = ?";

            pstmt = connection.prepareStatement(itemsQuery);
            pstmt.setInt(1, invId);
            rs = pstmt.executeQuery();

            // Clear existing items
            itemsModel.setRowCount(0);

            while (rs.next()) {
                Object[] row = {
                    rs.getString("prod_code"),
                    rs.getString("prod_name"),
                    rs.getDouble("quantity"),
                    rs.getDouble("unit_price"),
                    rs.getDouble("discount_percent"),
                    rs.getDouble("line_total"),
                    "Delete"
                };
                itemsModel.addRow(row);
            }

            rs.close();
            pstmt.close();

            updateTotals();

            JOptionPane.showMessageDialog(this,
                "Invoice loaded successfully. Adjust quantities as needed.",
                "Success",
                JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading invoice: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchCustomer() {
        try {
            String query = "SELECT cust_code, cust_name FROM customers " +
                          "WHERE comp_code = ? AND is_active = 'Y' ORDER BY cust_name";
            PreparedStatement pstmt = connection.prepareStatement(query);
            pstmt.setString(1, currentCompanyCode);
            ResultSet rs = pstmt.executeQuery();

            DefaultListModel<String> listModel = new DefaultListModel<>();
            while (rs.next()) {
                listModel.addElement(rs.getString("cust_code") + " - " + rs.getString("cust_name"));
            }

            JList<String> customerList = new JList<>(listModel);
            JScrollPane scrollPane = new JScrollPane(customerList);
            scrollPane.setPreferredSize(new Dimension(400, 300));

            int result = JOptionPane.showConfirmDialog(this, scrollPane,
                "Select Customer", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

            if (result == JOptionPane.OK_OPTION && customerList.getSelectedValue() != null) {
                String selected = customerList.getSelectedValue();
                String custCode = selected.split(" - ")[0];
                custCodeField.setText(custCode);
                loadCustomerDetails();
            }

            rs.close();
            pstmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading customers: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadCustomerDetails() {
        String custCode = custCodeField.getText().trim();
        if (custCode.isEmpty()) {
            return;
        }

        try {
            String query = "SELECT cust_name, outstanding_balance FROM customers " +
                          "WHERE cust_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement pstmt = connection.prepareStatement(query);
            pstmt.setString(1, custCode);
            pstmt.setString(2, currentCompanyCode);

            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                custNameField.setText(rs.getString("cust_name"));
                custBalanceField.setText(String.format("%.2f", rs.getDouble("outstanding_balance")));
            } else {
                JOptionPane.showMessageDialog(this,
                    "Customer not found or not active.",
                    "Not Found",
                    JOptionPane.WARNING_MESSAGE);
                custNameField.setText("");
                custBalanceField.setText("");
            }

            rs.close();
            pstmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading customer: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addReturnItem() {
        String prodCode = prodCodeField.getText().trim();
        String quantityStr = quantityField.getText().trim();

        if (prodCode.isEmpty() || quantityStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please enter product code and quantity.",
                "Input Required",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            double quantity = Double.parseDouble(quantityStr);
            if (quantity <= 0) {
                JOptionPane.showMessageDialog(this,
                    "Quantity must be greater than zero.",
                    "Invalid Input",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            // Load product details
            String query = "SELECT prod_name, unit_price FROM products " +
                          "WHERE prod_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement pstmt = connection.prepareStatement(query);
            pstmt.setString(1, prodCode);
            pstmt.setString(2, currentCompanyCode);

            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) {
                JOptionPane.showMessageDialog(this,
                    "Product not found or not active.",
                    "Not Found",
                    JOptionPane.WARNING_MESSAGE);
                rs.close();
                pstmt.close();
                return;
            }

            String prodName = rs.getString("prod_name");
            double unitPrice = rs.getDouble("unit_price");

            rs.close();
            pstmt.close();

            double lineTotal = quantity * unitPrice;

            Object[] row = {prodCode, prodName, quantity, unitPrice, 0.0, lineTotal, "Delete"};
            itemsModel.addRow(row);

            updateTotals();

            prodCodeField.setText("");
            quantityField.setText("");
            prodCodeField.requestFocus();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                "Invalid quantity format.",
                "Input Error",
                JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading product: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateLineTotal(int row) {
        try {
            double quantity = Double.parseDouble(itemsModel.getValueAt(row, 2).toString());
            double unitPrice = Double.parseDouble(itemsModel.getValueAt(row, 3).toString());
            double discountPercent = Double.parseDouble(itemsModel.getValueAt(row, 4).toString());

            double lineTotal = quantity * unitPrice;
            double discountAmount = lineTotal * (discountPercent / 100);
            lineTotal -= discountAmount;

            itemsModel.setValueAt(lineTotal, row, 5);
        } catch (NumberFormatException ex) {
            // Ignore invalid input
        }
    }

    private void updateTotals() {
        double subTotal = 0;
        double totalDiscount = 0;

        for (int i = 0; i < itemsModel.getRowCount(); i++) {
            try {
                double quantity = Double.parseDouble(itemsModel.getValueAt(i, 2).toString());
                double unitPrice = Double.parseDouble(itemsModel.getValueAt(i, 3).toString());
                double discountPercent = Double.parseDouble(itemsModel.getValueAt(i, 4).toString());

                double lineSubTotal = quantity * unitPrice;
                double lineDiscount = lineSubTotal * (discountPercent / 100);

                subTotal += lineSubTotal;
                totalDiscount += lineDiscount;
            } catch (Exception ex) {
                // Skip invalid rows
            }
        }

        subTotalLabel.setText(String.format("%.2f", subTotal));
        discountLabel.setText(String.format("%.2f", totalDiscount));

        // Tax is now editable - just update total
        updateTotal();
    }

    private void updateTotal() {
        try {
            double subTotal = Double.parseDouble(subTotalLabel.getText().replace(",", ""));
            double discount = Double.parseDouble(discountLabel.getText().replace(",", ""));
            double tax = Double.parseDouble(taxField.getText().trim());
            double afterDiscount = subTotal - discount;
            totalLabel.setText(String.format("%.2f", afterDiscount + tax));
        } catch (NumberFormatException e) {
            // If tax field has invalid value, just show subtotal minus discount
            try {
                double subTotal = Double.parseDouble(subTotalLabel.getText().replace(",", ""));
                double discount = Double.parseDouble(discountLabel.getText().replace(",", ""));
                totalLabel.setText(String.format("%.2f", subTotal - discount));
            } catch (NumberFormatException ex) {
                totalLabel.setText("0.00");
            }
        }
    }

    private void saveReturn() {
        // Validation
        if (custCodeField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please select a customer.",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "Please add at least one return item.",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            connection.setAutoCommit(false);

            // Insert return header
            String headerQuery = "INSERT INTO sales_returns " +
                               "(return_id, return_number, return_date, original_inv_number, " +
                               "cust_code, comp_code, sub_total, discount_amount, tax_amount, " +
                               "total_amount, reason_for_return, created_by) " +
                               "VALUES (seq_sales_returns.NEXTVAL, ?, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement headerStmt = connection.prepareStatement(headerQuery,
                new String[]{"return_id"});

            headerStmt.setString(1, returnNumberField.getText());
            headerStmt.setString(2, returnDateField.getText());
            headerStmt.setString(3, originalInvNumberField.getText().trim().isEmpty() ?
                null : originalInvNumberField.getText().trim());
            headerStmt.setString(4, custCodeField.getText().trim());
            headerStmt.setString(5, currentCompanyCode);
            headerStmt.setDouble(6, Double.parseDouble(subTotalLabel.getText()));
            headerStmt.setDouble(7, Double.parseDouble(discountLabel.getText()));
            headerStmt.setDouble(8, Double.parseDouble(taxField.getText().trim()));
            headerStmt.setDouble(9, Double.parseDouble(totalLabel.getText()));
            headerStmt.setString(10, reasonTextArea.getText().trim());
            headerStmt.setString(11, currentUsername);

            headerStmt.executeUpdate();

            ResultSet generatedKeys = headerStmt.getGeneratedKeys();
            int returnId = 0;
            if (generatedKeys.next()) {
                returnId = generatedKeys.getInt(1);
            }
            generatedKeys.close();
            headerStmt.close();

            // Insert return items and update stock
            String itemQuery = "INSERT INTO sales_return_items " +
                             "(item_id, return_id, prod_code, quantity_returned, unit_price, " +
                             "discount_percent, line_total, original_inv_number) " +
                             "VALUES (seq_sales_return_items.NEXTVAL, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement itemStmt = connection.prepareStatement(itemQuery);

            String stockUpdateQuery = "UPDATE products SET current_stock = current_stock + ? " +
                                    "WHERE prod_code = ? AND comp_code = ?";
            PreparedStatement stockStmt = connection.prepareStatement(stockUpdateQuery);

            for (int i = 0; i < itemsModel.getRowCount(); i++) {
                String prodCode = itemsModel.getValueAt(i, 0).toString();
                double quantity = Double.parseDouble(itemsModel.getValueAt(i, 2).toString());
                double unitPrice = Double.parseDouble(itemsModel.getValueAt(i, 3).toString());
                double discountPercent = Double.parseDouble(itemsModel.getValueAt(i, 4).toString());
                double lineTotal = Double.parseDouble(itemsModel.getValueAt(i, 5).toString());

                // Insert item
                itemStmt.setInt(1, returnId);
                itemStmt.setString(2, prodCode);
                itemStmt.setDouble(3, quantity);
                itemStmt.setDouble(4, unitPrice);
                itemStmt.setDouble(5, discountPercent);
                itemStmt.setDouble(6, lineTotal);
                itemStmt.setString(7, originalInvNumberField.getText().trim().isEmpty() ?
                    null : originalInvNumberField.getText().trim());
                itemStmt.executeUpdate();

                // Update stock (increase)
                stockStmt.setDouble(1, quantity);
                stockStmt.setString(2, prodCode);
                stockStmt.setString(3, currentCompanyCode);
                stockStmt.executeUpdate();
            }

            itemStmt.close();
            stockStmt.close();

            // Update customer balance (decrease)
            String balanceQuery = "UPDATE customers SET outstanding_balance = outstanding_balance - ? " +
                                "WHERE cust_code = ?";
            PreparedStatement balanceStmt = connection.prepareStatement(balanceQuery);
            balanceStmt.setDouble(1, Double.parseDouble(totalLabel.getText()));
            balanceStmt.setString(2, custCodeField.getText().trim());
            balanceStmt.executeUpdate();
            balanceStmt.close();

            connection.commit();

            JOptionPane.showMessageDialog(this,
                "Sales return saved successfully!\nReturn Number: " + returnNumberField.getText(),
                "Success",
                JOptionPane.INFORMATION_MESSAGE);

            clearForm();

        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();
            }
            JOptionPane.showMessageDialog(this,
                "Error saving return: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }

    private void clearForm() {
        generateReturnNumber();
        setReturnDateToday();
        originalInvNumberField.setText("");
        custCodeField.setText("");
        custNameField.setText("");
        custBalanceField.setText("");
        reasonTextArea.setText("");
        itemsModel.setRowCount(0);
        prodCodeField.setText("");
        quantityField.setText("");
        taxField.setText("0.00");
        updateTotals();
    }

    private void printReturn() {
        if (returnNumberField.getText().isEmpty() || itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "Please save the return before printing.",
                "Print Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Use PrintUtility if available
        JOptionPane.showMessageDialog(this,
            "Print functionality will be implemented with PrintUtility.",
            "Print",
            JOptionPane.INFORMATION_MESSAGE);
    }

    // Button Renderer and Editor classes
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

    class ButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean isPushed;
        private int editingRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            label = (value == null) ? "Delete" : value.toString();
            button.setText(label);
            isPushed = true;
            editingRow = row;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            if (isPushed) {
                itemsModel.removeRow(editingRow);
                updateTotals();
            }
            isPushed = false;
            return label;
        }

        @Override
        public boolean stopCellEditing() {
            isPushed = false;
            return super.stopCellEditing();
        }
    }

    // Simple Calendar component
    class JCalendar extends JPanel {
        private Calendar calendar;
        private JLabel monthLabel;
        private JPanel daysPanel;

        public JCalendar() {
            calendar = Calendar.getInstance();
            setLayout(new BorderLayout());

            // Month navigation
            JPanel topPanel = new JPanel(new BorderLayout());
            JButton prevButton = new JButton("<");
            JButton nextButton = new JButton(">");
            monthLabel = new JLabel("", SwingConstants.CENTER);

            prevButton.addActionListener(e -> {
                calendar.add(Calendar.MONTH, -1);
                updateCalendar();
            });

            nextButton.addActionListener(e -> {
                calendar.add(Calendar.MONTH, 1);
                updateCalendar();
            });

            topPanel.add(prevButton, BorderLayout.WEST);
            topPanel.add(monthLabel, BorderLayout.CENTER);
            topPanel.add(nextButton, BorderLayout.EAST);

            // Days panel
            daysPanel = new JPanel(new GridLayout(0, 7));

            add(topPanel, BorderLayout.NORTH);
            add(daysPanel, BorderLayout.CENTER);

            updateCalendar();
        }

        private void updateCalendar() {
            daysPanel.removeAll();

            SimpleDateFormat monthFormat = new SimpleDateFormat("MMMM yyyy");
            monthLabel.setText(monthFormat.format(calendar.getTime()));

            String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (String day : days) {
                JLabel label = new JLabel(day, SwingConstants.CENTER);
                label.setBorder(BorderFactory.createLineBorder(Color.GRAY));
                daysPanel.add(label);
            }

            Calendar tempCal = (Calendar) calendar.clone();
            tempCal.set(Calendar.DAY_OF_MONTH, 1);

            int firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK);
            int daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH);

            for (int i = 1; i < firstDayOfWeek; i++) {
                daysPanel.add(new JLabel(""));
            }

            for (int day = 1; day <= daysInMonth; day++) {
                JButton dayButton = new JButton(String.valueOf(day));
                final int selectedDay = day;
                dayButton.addActionListener(e -> {
                    calendar.set(Calendar.DAY_OF_MONTH, selectedDay);
                });
                daysPanel.add(dayButton);
            }

            daysPanel.revalidate();
            daysPanel.repaint();
        }

        public Date getSelectedDate() {
            return calendar.getTime();
        }
    }
}
