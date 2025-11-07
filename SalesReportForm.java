import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class SalesReportForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Date range fields
    private JTextField fromDateField;
    private JTextField toDateField;

    // Report type selection
    private JComboBox<String> reportTypeCombo;

    // Search fields
    private JTextField searchField;
    private JComboBox<String> productCombo;
    private JComboBox<String> customerCombo;
    private java.util.List<String> allProducts = new java.util.ArrayList<>();
    private java.util.List<String> allCustomers = new java.util.ArrayList<>();
    private JButton searchButton;

    // Report table
    private JTable reportTable;
    private DefaultTableModel tableModel;

    // Summary labels
    private JLabel totalQuantityLabel;
    private JLabel totalAmountLabel;
    private JLabel recordCountLabel;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public SalesReportForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "SalesReport - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
    }

    private void initializeForm() {
        setSize(1300, 750);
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

        // Buttons panel
        JPanel buttonsPanel = createButtonsPanel();

        mainPanel.add(filterPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(summaryPanel, BorderLayout.SOUTH);

        add(mainPanel, BorderLayout.CENTER);
        add(buttonsPanel, BorderLayout.SOUTH);

        // Set default dates
        setDefaultDates();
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

        // Row 1 - Date Range
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        row1.setBackground(Color.WHITE);

        JLabel fromLabel = new JLabel("From Date:");
        fromLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row1.add(fromLabel);

        fromDateField = new JTextField(12);
        fromDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        row1.add(fromDateField);

        JLabel toLabel = new JLabel("To Date:");
        toLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row1.add(toLabel);

        toDateField = new JTextField(12);
        toDateField.setFont(new Font("Arial", Font.PLAIN, 12));
        row1.add(toDateField);

        // Row 2 - Report Type and Search
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        row2.setBackground(Color.WHITE);

        JLabel typeLabel = new JLabel("Report Type:");
        typeLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(typeLabel);

        String[] reportTypes = {"Product-Wise Sales", "Category-Wise Sales", "Customer-Wise Sales", "Complete Sales Summary"};
        reportTypeCombo = new JComboBox<>(reportTypes);
        reportTypeCombo.setPreferredSize(new Dimension(200, 25));
        reportTypeCombo.setBackground(Color.WHITE);
        reportTypeCombo.addActionListener(e -> updateSearchFieldLabel());
        row2.add(reportTypeCombo);

        row2.add(Box.createHorizontalStrut(20));

        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(new Font("Arial", Font.BOLD, 12));
        row2.add(searchLabel);

        searchField = new JTextField(25);
        searchField.setFont(new Font("Arial", Font.PLAIN, 12));
        searchField.setToolTipText("Leave empty for all records");
        row2.add(searchField);

        // Product ComboBox for product-wise and category-wise search
        productCombo = new JComboBox<>();
        productCombo.setPreferredSize(new Dimension(300, 25));
        productCombo.setEditable(true);
        productCombo.setFont(new Font("Arial", Font.PLAIN, 12));
        productCombo.setVisible(false); // Hidden by default

        // Add autocomplete filtering when typing
        JTextField productTextField = (JTextField) productCombo.getEditor().getEditorComponent();
        productTextField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.VK_ENTER && e.getKeyCode() != KeyEvent.VK_UP &&
                    e.getKeyCode() != KeyEvent.VK_DOWN) {
                    filterProductCombo(productTextField.getText());
                }
            }
        });

        row2.add(productCombo);

        // Customer ComboBox for customer-wise search
        customerCombo = new JComboBox<>();
        customerCombo.setPreferredSize(new Dimension(300, 25));
        customerCombo.setEditable(true);
        customerCombo.setFont(new Font("Arial", Font.PLAIN, 12));
        customerCombo.setVisible(false); // Hidden by default

        // Add autocomplete filtering when typing
        JTextField customerTextField = (JTextField) customerCombo.getEditor().getEditorComponent();
        customerTextField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.VK_ENTER && e.getKeyCode() != KeyEvent.VK_UP &&
                    e.getKeyCode() != KeyEvent.VK_DOWN) {
                    filterCustomerCombo(customerTextField.getText());
                }
            }
        });

        row2.add(customerCombo);

        searchButton = new JButton("Generate Report");
        searchButton.setFont(new Font("Arial", Font.BOLD, 12));
        searchButton.setBackground(new Color(70, 130, 180));
        searchButton.setForeground(Color.WHITE);
        searchButton.addActionListener(e -> generateReport());
        row2.add(searchButton);

        JButton clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.BOLD, 12));
        clearButton.addActionListener(e -> clearReport());
        row2.add(clearButton);

        filterPanel.add(row1);
        filterPanel.add(row2);

        return filterPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Sales Report Data",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        // Create table with dynamic columns (will be set based on report type)
        String[] columns = {"Product Name", "Quantity"};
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

        // Right align quantity column
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        reportTable.getColumnModel().getColumn(1).setCellRenderer(rightRenderer); // Quantity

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

        JLabel qtyLabelText = new JLabel("Total Quantity:");
        qtyLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        qtyLabelText.setForeground(Color.BLACK);
        summaryPanel.add(qtyLabelText);

        totalQuantityLabel = new JLabel("0");
        totalQuantityLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalQuantityLabel.setForeground(Color.BLACK);
        totalQuantityLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalQuantityLabel.setBackground(Color.WHITE);
        totalQuantityLabel.setOpaque(true);
        summaryPanel.add(totalQuantityLabel);

        JLabel amtLabelText = new JLabel("Total Amount:");
        amtLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        amtLabelText.setForeground(Color.BLACK);
        summaryPanel.add(amtLabelText);

        totalAmountLabel = new JLabel("0.00");
        totalAmountLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalAmountLabel.setForeground(Color.BLACK);
        totalAmountLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalAmountLabel.setBackground(Color.WHITE);
        totalAmountLabel.setOpaque(true);
        summaryPanel.add(totalAmountLabel);

        JLabel countLabelText = new JLabel("Records:");
        countLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        countLabelText.setForeground(Color.BLACK);
        summaryPanel.add(countLabelText);

        recordCountLabel = new JLabel("0");
        recordCountLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        recordCountLabel.setForeground(Color.BLACK);
        recordCountLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.BLACK, 2),
            BorderFactory.createEmptyBorder(5, 15, 5, 15)));
        recordCountLabel.setBackground(Color.WHITE);
        recordCountLabel.setOpaque(true);
        summaryPanel.add(recordCountLabel);

        return summaryPanel;
    }

    private JPanel createButtonsPanel() {
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonsPanel.setBackground(Color.WHITE);

        JButton printButton = new JButton("Print Report");
        printButton.setFont(new Font("Arial", Font.BOLD, 13));
        printButton.addActionListener(e -> printReport());

        JButton pdfButton = new JButton("Export to PDF");
        pdfButton.setFont(new Font("Arial", Font.BOLD, 13));
        pdfButton.addActionListener(e -> exportToPDF());

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 13));
        closeButton.addActionListener(e -> dispose());

        buttonsPanel.add(printButton);
        buttonsPanel.add(pdfButton);
        buttonsPanel.add(closeButton);

        return buttonsPanel;
    }

    private void setDefaultDates() {
        Date today = new Date();
        fromDateField.setText("01-" + new SimpleDateFormat("MM-yyyy").format(today));
        toDateField.setText(dateFormat.format(today));
    }

    private void updateSearchFieldLabel() {
        String reportType = (String) reportTypeCombo.getSelectedItem();

        // Hide all search controls first
        searchField.setVisible(false);
        productCombo.setVisible(false);
        customerCombo.setVisible(false);

        if (reportType.equals("Complete Sales Summary")) {
            searchField.setEnabled(false);
            searchField.setText("");
            searchField.setVisible(true);
            searchField.setToolTipText("Not applicable for summary report");
        } else if (reportType.equals("Product-Wise Sales")) {
            // Show product combo for product-wise sales
            productCombo.setVisible(true);
            loadProducts();
        } else if (reportType.equals("Category-Wise Sales")) {
            // Show product combo for category-wise sales
            productCombo.setVisible(true);
            loadProducts();
        } else if (reportType.equals("Customer-Wise Sales")) {
            // Show customer combo for customer-wise sales
            customerCombo.setVisible(true);
            loadCustomers();
        }
    }

    private void loadProducts() {
        productCombo.removeAllItems();
        allProducts.clear();
        productCombo.addItem("-- All Products --");

        try {
            String sql = "SELECT prod_code, prod_name FROM products WHERE comp_code = ? ORDER BY prod_code";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String prodCode = rs.getString("prod_code");
                String prodName = rs.getString("prod_name");
                String productItem = prodCode + " - " + prodName;
                productCombo.addItem(productItem);
                allProducts.add(productItem);
            }

            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void filterProductCombo(String searchText) {
        if (searchText.isEmpty()) {
            // If empty, reload all products
            productCombo.removeAllItems();
            productCombo.addItem("-- All Products --");
            for (String product : allProducts) {
                productCombo.addItem(product);
            }
            return;
        }

        // Filter products based on search text
        productCombo.removeAllItems();
        boolean foundMatch = false;
        for (String product : allProducts) {
            if (product.toUpperCase().contains(searchText.toUpperCase())) {
                productCombo.addItem(product);
                foundMatch = true;
            }
        }

        // Show dropdown if matches found
        if (foundMatch) {
            productCombo.setPopupVisible(true);
        }
    }

    private void loadCustomers() {
        customerCombo.removeAllItems();
        allCustomers.clear();
        customerCombo.addItem("-- All Customers --");

        try {
            String sql = "SELECT cust_code, cust_name FROM customers WHERE comp_code = ? ORDER BY cust_code";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String custCode = rs.getString("cust_code");
                String custName = rs.getString("cust_name");
                String customerItem = custCode + " - " + custName;
                customerCombo.addItem(customerItem);
                allCustomers.add(customerItem);
            }

            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void filterCustomerCombo(String searchText) {
        if (searchText.isEmpty()) {
            // If empty, reload all customers
            customerCombo.removeAllItems();
            customerCombo.addItem("-- All Customers --");
            for (String customer : allCustomers) {
                customerCombo.addItem(customer);
            }
            return;
        }

        // Filter customers based on search text
        customerCombo.removeAllItems();
        boolean foundMatch = false;
        for (String customer : allCustomers) {
            if (customer.toUpperCase().contains(searchText.toUpperCase())) {
                customerCombo.addItem(customer);
                foundMatch = true;
            }
        }

        // Show dropdown if matches found
        if (foundMatch) {
            customerCombo.setPopupVisible(true);
        }
    }

    private void generateReport() {
        String reportType = (String) reportTypeCombo.getSelectedItem();
        String fromDate = fromDateField.getText().trim();
        String toDate = toDateField.getText().trim();
        String searchTerm = "";

        // Get search term based on report type
        if (reportType.equals("Product-Wise Sales") || reportType.equals("Category-Wise Sales")) {
            String selectedProduct = (String) productCombo.getSelectedItem();
            if (selectedProduct != null && !selectedProduct.equals("-- All Products --")) {
                // Extract product code from "CODE - NAME" format
                searchTerm = selectedProduct.split(" - ")[0];
            }
        } else if (reportType.equals("Customer-Wise Sales")) {
            String selectedCustomer = (String) customerCombo.getSelectedItem();
            if (selectedCustomer != null && !selectedCustomer.equals("-- All Customers --")) {
                // Extract customer code from "CODE - NAME" format
                searchTerm = selectedCustomer.split(" - ")[0];
            }
        } else {
            searchTerm = searchField.getText().trim();
        }

        if (fromDate.isEmpty() || toDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both From Date and To Date!");
            return;
        }

        try {
            tableModel.setRowCount(0); // Clear existing data

            switch (reportType) {
                case "Product-Wise Sales":
                    generateProductWiseReport(fromDate, toDate, searchTerm);
                    break;
                case "Category-Wise Sales":
                    generateCategoryWiseReport(fromDate, toDate, searchTerm);
                    break;
                case "Customer-Wise Sales":
                    generateCustomerWiseReport(fromDate, toDate, searchTerm);
                    break;
                case "Complete Sales Summary":
                    generateCompleteSalesReport(fromDate, toDate);
                    break;
            }

            updateSummary();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error generating report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void generateProductWiseReport(String fromDate, String toDate, String searchTerm) throws SQLException {
        // Update table columns - Removed Total Amount column
        tableModel.setColumnIdentifiers(new String[]{"Product Code", "Product Name", "Total Quantity"});

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT p.prod_code, p.prod_name, ");
        sql.append("SUM(sii.quantity) as total_quantity ");
        sql.append("FROM sales_invoice_items sii ");
        sql.append("JOIN sales_invoices si ON sii.inv_id = si.inv_id ");
        sql.append("JOIN products p ON sii.prod_code = p.prod_code ");
        sql.append("WHERE si.comp_code = ? ");
        sql.append("AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!searchTerm.isEmpty()) {
            // Use exact match for product code from combo box
            sql.append("AND p.prod_code = ? ");
        }

        sql.append("GROUP BY p.prod_code, p.prod_name ");
        sql.append("ORDER BY total_quantity DESC");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        stmt.setString(1, currentCompanyCode);
        stmt.setString(2, fromDate);
        stmt.setString(3, toDate);

        if (!searchTerm.isEmpty()) {
            stmt.setString(4, searchTerm);
        }

        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            Object[] row = {
                rs.getString("prod_code"),
                rs.getString("prod_name"),
                String.format("%.2f", rs.getDouble("total_quantity"))
            };
            tableModel.addRow(row);
        }

        rs.close();
        stmt.close();
    }

    private void generateCategoryWiseReport(String fromDate, String toDate, String searchTerm) throws SQLException {
        // Update table columns - Show individual products by category, removed Amount column
        tableModel.setColumnIdentifiers(new String[]{"Category Code", "Category Name", "Product Code", "Product Name", "Quantity"});

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT c.cat_code, c.cat_name, p.prod_code, p.prod_name, ");
        sql.append("SUM(sii.quantity) as total_quantity ");
        sql.append("FROM sales_invoice_items sii ");
        sql.append("JOIN sales_invoices si ON sii.inv_id = si.inv_id ");
        sql.append("JOIN products p ON sii.prod_code = p.prod_code ");
        sql.append("JOIN categories c ON p.cat_code = c.cat_code ");
        sql.append("WHERE si.comp_code = ? ");
        sql.append("AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!searchTerm.isEmpty()) {
            // Use exact match for product code from combo box
            sql.append("AND p.prod_code = ? ");
        }

        sql.append("GROUP BY c.cat_code, c.cat_name, p.prod_code, p.prod_name ");
        sql.append("ORDER BY c.cat_code, p.prod_code");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        stmt.setString(1, currentCompanyCode);
        stmt.setString(2, fromDate);
        stmt.setString(3, toDate);

        if (!searchTerm.isEmpty()) {
            stmt.setString(4, searchTerm);
        }

        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            Object[] row = {
                rs.getString("cat_code"),
                rs.getString("cat_name"),
                rs.getString("prod_code"),
                rs.getString("prod_name"),
                String.format("%.2f", rs.getDouble("total_quantity"))
            };
            tableModel.addRow(row);
        }

        rs.close();
        stmt.close();
    }

    private void generateCustomerWiseReport(String fromDate, String toDate, String searchTerm) throws SQLException {
        // Update table columns - Removed Total Amount column
        tableModel.setColumnIdentifiers(new String[]{"Customer Code", "Customer Name", "Total Quantity"});

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT c.cust_code, c.cust_name, ");
        sql.append("SUM(sii.quantity) as total_quantity ");
        sql.append("FROM sales_invoices si ");
        sql.append("JOIN customers c ON si.cust_code = c.cust_code ");
        sql.append("JOIN sales_invoice_items sii ON si.inv_id = sii.inv_id ");
        sql.append("WHERE si.comp_code = ? ");
        sql.append("AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

        if (!searchTerm.isEmpty()) {
            // Use exact match for customer code from combo box
            sql.append("AND c.cust_code = ? ");
        }

        sql.append("GROUP BY c.cust_code, c.cust_name ");
        sql.append("ORDER BY total_quantity DESC");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        stmt.setString(1, currentCompanyCode);
        stmt.setString(2, fromDate);
        stmt.setString(3, toDate);

        if (!searchTerm.isEmpty()) {
            stmt.setString(4, searchTerm);
        }

        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            Object[] row = {
                rs.getString("cust_code"),
                rs.getString("cust_name"),
                String.format("%.2f", rs.getDouble("total_quantity"))
            };
            tableModel.addRow(row);
        }

        rs.close();
        stmt.close();
    }

    private void generateCompleteSalesReport(String fromDate, String toDate) throws SQLException {
        // Update table columns
        tableModel.setColumnIdentifiers(new String[]{"Invoice No", "Date", "Customer", "Total Quantity", "Total Amount"});

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT si.inv_number, si.inv_date, ");
        sql.append("c.cust_code || ' - ' || c.cust_name as customer, ");
        sql.append("SUM(sii.quantity) as total_quantity, ");
        sql.append("si.total_amount ");
        sql.append("FROM sales_invoices si ");
        sql.append("JOIN customers c ON si.cust_code = c.cust_code ");
        sql.append("JOIN sales_invoice_items sii ON si.inv_id = sii.inv_id ");
        sql.append("WHERE si.comp_code = ? ");
        sql.append("AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");
        sql.append("GROUP BY si.inv_number, si.inv_date, c.cust_code, c.cust_name, si.total_amount ");
        sql.append("ORDER BY si.inv_date DESC, si.inv_number");

        PreparedStatement stmt = connection.prepareStatement(sql.toString());
        stmt.setString(1, currentCompanyCode);
        stmt.setString(2, fromDate);
        stmt.setString(3, toDate);

        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            Object[] row = {
                rs.getString("inv_number"),
                dateFormat.format(rs.getDate("inv_date")),
                rs.getString("customer"),
                String.format("%.2f", rs.getDouble("total_quantity")),
                String.format("%.2f", rs.getDouble("total_amount"))
            };
            tableModel.addRow(row);
        }

        rs.close();
        stmt.close();
    }

    private void updateSummary() {
        double totalQty = 0;
        double totalAmt = 0;
        int recordCount = tableModel.getRowCount();

        // Determine which column contains quantity based on column count
        int qtyColumn = 2;
        int amtColumn = -1; // -1 means no amount column

        // Product-wise report has 3 columns, qty is in column 2
        // Customer-wise report has 3 columns, qty is in column 2
        // Category-wise report has 5 columns, qty is in column 4
        // Complete Sales has 5 columns, qty is in column 3, amount in column 4
        if (tableModel.getColumnCount() == 5) {
            String col0Name = tableModel.getColumnName(0);
            if (col0Name.equals("Category Code")) {
                // Category-wise: qty in column 4
                qtyColumn = 4;
            } else {
                // Complete Sales: qty in column 3, amount in column 4
                qtyColumn = 3;
                amtColumn = 4;
            }
        }

        for (int i = 0; i < recordCount; i++) {
            try {
                String qtyStr = tableModel.getValueAt(i, qtyColumn).toString().replace(",", "");
                totalQty += Double.parseDouble(qtyStr);

                if (amtColumn >= 0) {
                    String amtStr = tableModel.getValueAt(i, amtColumn).toString().replace(",", "");
                    totalAmt += Double.parseDouble(amtStr);
                }
            } catch (Exception e) {
                // Skip invalid rows
            }
        }

        totalQuantityLabel.setText(String.format("%.2f", totalQty));

        // Show/hide amount based on whether we have amount column
        if (amtColumn >= 0) {
            totalAmountLabel.setText(String.format("%.2f", totalAmt));
            totalAmountLabel.setVisible(true);
        } else {
            totalAmountLabel.setText("N/A");
            totalAmountLabel.setVisible(true);
        }

        recordCountLabel.setText(String.valueOf(recordCount));
    }

    private void clearReport() {
        tableModel.setRowCount(0);
        searchField.setText("");
        if (productCombo.getItemCount() > 0) {
            productCombo.setSelectedIndex(0); // Reset to "-- All Products --"
        }
        if (customerCombo.getItemCount() > 0) {
            customerCombo.setSelectedIndex(0); // Reset to "-- All Customers --"
        }
        totalQuantityLabel.setText("0");
        totalAmountLabel.setText("0.00");
        recordCountLabel.setText("0");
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

        // A4 size in points
        double width = 595;
        double height = 842;
        paper.setSize(width, height);

        // Set margins
        double margin = 36;
        paper.setImageableArea(margin, margin, width - 2 * margin, height - 2 * margin);

        pageFormat.setPaper(paper);
        pageFormat.setOrientation(PageFormat.PORTRAIT);

        printerJob.setPrintable(new ReportPrintable(), pageFormat);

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

    private void exportToPDF() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data to export!");
            return;
        }

        // Generate text representation
        StringBuilder pdfContent = new StringBuilder();
        pdfContent.append("SALES REPORT\n");
        pdfContent.append("=".repeat(80)).append("\n\n");

        pdfContent.append("Report Type: ").append(reportTypeCombo.getSelectedItem()).append("\n");
        pdfContent.append("Period: ").append(fromDateField.getText()).append(" to ").append(toDateField.getText()).append("\n");
        pdfContent.append("Company: ").append(currentCompanyCode).append("\n");
        pdfContent.append("Generated: ").append(dateFormat.format(new Date())).append("\n\n");

        // Column headers
        pdfContent.append(String.format("%-20s %-30s %15s %15s\n",
            tableModel.getColumnName(0),
            tableModel.getColumnName(1),
            tableModel.getColumnName(2),
            tableModel.getColumnName(3)));
        pdfContent.append("=".repeat(80)).append("\n");

        // Data rows
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            pdfContent.append(String.format("%-20s %-30s %15s %15s\n",
                tableModel.getValueAt(i, 0).toString(),
                truncate(tableModel.getValueAt(i, 1).toString(), 30),
                tableModel.getValueAt(i, 2).toString(),
                tableModel.getValueAt(i, 3).toString()));
        }

        pdfContent.append("\n").append("=".repeat(80)).append("\n");
        pdfContent.append(String.format("Total Quantity: %15s\n", totalQuantityLabel.getText()));
        pdfContent.append(String.format("Total Amount: %17s\n", totalAmountLabel.getText()));
        pdfContent.append(String.format("Total Records: %16s\n", recordCountLabel.getText()));

        // Show preview dialog
        JTextArea textArea = new JTextArea(pdfContent.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        textArea.setEditable(false);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(800, 600));

        JOptionPane.showMessageDialog(this, scrollPane, "PDF Export Preview", JOptionPane.PLAIN_MESSAGE);
    }

    private String truncate(String text, int length) {
        if (text.length() <= length) {
            return text;
        }
        return text.substring(0, length - 3) + "...";
    }

    // Inner class for printing
    private class ReportPrintable implements Printable {
        @Override
        public int print(Graphics g, PageFormat pageFormat, int pageIndex) throws PrinterException {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }

            Graphics2D g2d = (Graphics2D) g;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

            int y = 20;
            int lineHeight = 20;

            // Title
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            g2d.setColor(Color.BLACK);

            String title = "SALES REPORT";
            FontMetrics fm = g2d.getFontMetrics();
            int titleWidth = fm.stringWidth(title);
            int pageWidth = (int) pageFormat.getImageableWidth();
            g2d.drawString(title, (pageWidth - titleWidth) / 2, y);
            y += lineHeight + 10;

            // Report details
            g2d.setFont(new Font("Arial", Font.PLAIN, 10));
            g2d.drawString("Report Type: " + reportTypeCombo.getSelectedItem(), 20, y);
            y += lineHeight;
            g2d.drawString("Period: " + fromDateField.getText() + " to " + toDateField.getText(), 20, y);
            y += lineHeight;
            g2d.drawString("Company: " + currentCompanyCode, 20, y);
            y += lineHeight;
            g2d.drawString("Generated: " + dateFormat.format(new Date()), 20, y);
            y += lineHeight + 5;

            // Draw line
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 10;

            // Column headers
            g2d.setFont(new Font("Arial", Font.BOLD, 9));
            g2d.drawString(tableModel.getColumnName(0), 20, y);
            g2d.drawString(tableModel.getColumnName(1), 140, y);
            g2d.drawString(tableModel.getColumnName(2), 320, y);
            g2d.drawString(tableModel.getColumnName(3), 420, y);
            y += 5;

            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 15;

            // Data rows
            g2d.setFont(new Font("Monospaced", Font.PLAIN, 8));
            int maxRows = Math.min(tableModel.getRowCount(), 25); // Limit rows per page

            for (int i = 0; i < maxRows; i++) {
                if (y > pageFormat.getImageableHeight() - 100) {
                    break;
                }

                g2d.drawString(tableModel.getValueAt(i, 0).toString(), 20, y);
                String desc = tableModel.getValueAt(i, 1).toString();
                if (desc.length() > 25) desc = desc.substring(0, 22) + "...";
                g2d.drawString(desc, 140, y);
                g2d.drawString(tableModel.getValueAt(i, 2).toString(), 320, y);
                g2d.drawString(tableModel.getValueAt(i, 3).toString(), 420, y);

                y += lineHeight;
            }

            // Summary
            y += 10;
            g2d.setStroke(new BasicStroke(2));
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 20;

            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString("Total Quantity: " + totalQuantityLabel.getText(), 300, y);
            y += lineHeight;
            g2d.drawString("Total Amount: " + totalAmountLabel.getText(), 300, y);
            y += lineHeight;
            g2d.drawString("Records: " + recordCountLabel.getText(), 300, y);

            // Footer
            g2d.setFont(new Font("Arial", Font.ITALIC, 8));
            g2d.drawString("Financial Management System - Page 1 | Developed by: ASIF RAZA", 20,
                (int) pageFormat.getImageableHeight() - 10);

            return PAGE_EXISTS;
        }
    }
}
