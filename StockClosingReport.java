import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;

public class StockClosingReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;

    private JTextField fromDateField, toDateField;
    private JButton fromDateButton, toDateButton;
    private JComboBox<String> filterTypeCombo, productCombo;
    private JTable reportTable;
    private DefaultTableModel tableModel;
    private JButton generateButton, printButton, closeButton;

    public StockClosingReport(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Stock Closing Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
    }

    private void initializeForm() {
        setSize(1400, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Filter Panel
        JPanel filterPanel = createFilterPanel();
        add(filterPanel, BorderLayout.NORTH);

        // Report Table Panel
        JPanel tablePanel = createTablePanel();
        add(tablePanel, BorderLayout.CENTER);

        // Button Panel
        JPanel buttonPanel = createButtonPanel();
        add(buttonPanel, BorderLayout.SOUTH);

        // Set default dates
        setDefaultDates();
    }

    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Report Filters"));

        // From Date
        filterPanel.add(new JLabel("From Date:"));
        fromDateField = new JTextField(12);
        filterPanel.add(fromDateField);

        fromDateButton = new JButton("📅");
        fromDateButton.addActionListener(e -> showDatePicker(fromDateField));
        filterPanel.add(fromDateButton);

        // To Date
        filterPanel.add(new JLabel("To Date:"));
        toDateField = new JTextField(12);
        filterPanel.add(toDateField);

        toDateButton = new JButton("📅");
        toDateButton.addActionListener(e -> showDatePicker(toDateField));
        filterPanel.add(toDateButton);

        // Filter Type
        filterPanel.add(new JLabel("Show:"));
        String[] filterTypes = {"All Products", "Only Products with Values", "Specific Product"};
        filterTypeCombo = new JComboBox<>(filterTypes);
        filterTypeCombo.addActionListener(e -> onFilterTypeChanged());
        filterPanel.add(filterTypeCombo);

        // Product Selection (initially hidden)
        filterPanel.add(new JLabel("Product:"));
        productCombo = new JComboBox<>();
        productCombo.setPreferredSize(new Dimension(250, 25));
        productCombo.setVisible(false);
        filterPanel.add(productCombo);

        // Generate Button
        generateButton = new JButton("Generate Report");
        generateButton.addActionListener(e -> generateReport());
        filterPanel.add(generateButton);

        // Load products for dropdown
        loadProductsCombo();

        return filterPanel;
    }

    private void onFilterTypeChanged() {
        String selectedFilter = (String) filterTypeCombo.getSelectedItem();
        boolean showProductCombo = "Specific Product".equals(selectedFilter);
        productCombo.setVisible(showProductCombo);

        // Find the label before productCombo and hide it too
        Container parent = productCombo.getParent();
        if (parent != null) {
            Component[] components = parent.getComponents();
            for (int i = 0; i < components.length - 1; i++) {
                if (components[i + 1] == productCombo && components[i] instanceof JLabel) {
                    components[i].setVisible(showProductCombo);
                    break;
                }
            }
        }

        parent.revalidate();
        parent.repaint();
    }

    private void loadProductsCombo() {
        try {
            productCombo.removeAllItems();
            productCombo.addItem("-- Select Product --");

            String sql = "SELECT prod_code, prod_name FROM products " +
                        "WHERE comp_code = ? AND is_active = 'Y' " +
                        "ORDER BY prod_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String prodCode = rs.getString("PROD_CODE");
                String prodName = rs.getString("PROD_NAME");
                productCombo.addItem(prodCode + " - " + prodName);
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Create table with columns
        String[] columns = {"Product Name", "Opening Qty", "Purchase Qty", "Sold Qty", "Balance Qty",
                           "Sale Amount", "Purchase Amount"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                if (column >= 1) return Double.class;
                return String.class;
            }
        };

        reportTable = new JTable(tableModel);
        reportTable.setFont(new Font("Arial", Font.PLAIN, 11));
        reportTable.setRowHeight(25);

        // Right align numeric columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int i = 1; i < 7; i++) {
            reportTable.getColumnModel().getColumn(i).setCellRenderer(rightRenderer);
        }

        // Set column widths
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(300);
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        reportTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        reportTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        reportTable.getColumnModel().getColumn(5).setPreferredWidth(150);
        reportTable.getColumnModel().getColumn(6).setPreferredWidth(150);

        JScrollPane scrollPane = new JScrollPane(reportTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        printButton = new JButton("Print Report");
        printButton.addActionListener(e -> printReport());
        buttonPanel.add(printButton);

        closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);

        return buttonPanel;
    }

    private void setDefaultDates() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Calendar cal = Calendar.getInstance();

        // Set to date as today
        toDateField.setText(sdf.format(cal.getTime()));

        // Set from date as first day of current month
        cal.set(Calendar.DAY_OF_MONTH, 1);
        fromDateField.setText(sdf.format(cal.getTime()));
    }

    private void showDatePicker(JTextField dateField) {
        JDialog dateDialog = new JDialog(this, "Select Date", true);
        dateDialog.setSize(300, 250);
        dateDialog.setLocationRelativeTo(this);
        dateDialog.setLayout(new BorderLayout());

        JPanel datePanel = new JPanel(new GridLayout(3, 2, 10, 10));
        datePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        Calendar cal = Calendar.getInstance();

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            Date existingDate = sdf.parse(dateField.getText());
            cal.setTime(existingDate);
        } catch (Exception ex) {
            // Use current date if parsing fails
        }

        datePanel.add(new JLabel("Day:"));
        SpinnerModel dayModel = new SpinnerNumberModel(cal.get(Calendar.DAY_OF_MONTH), 1, 31, 1);
        JSpinner daySpinner = new JSpinner(dayModel);
        datePanel.add(daySpinner);

        datePanel.add(new JLabel("Month:"));
        SpinnerModel monthModel = new SpinnerNumberModel(cal.get(Calendar.MONTH) + 1, 1, 12, 1);
        JSpinner monthSpinner = new JSpinner(monthModel);
        datePanel.add(monthSpinner);

        datePanel.add(new JLabel("Year:"));
        SpinnerModel yearModel = new SpinnerNumberModel(cal.get(Calendar.YEAR), 2000, 2100, 1);
        JSpinner yearSpinner = new JSpinner(yearModel);
        datePanel.add(yearSpinner);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> {
            int day = (Integer) daySpinner.getValue();
            int month = (Integer) monthSpinner.getValue();
            int year = (Integer) yearSpinner.getValue();
            dateField.setText(String.format("%02d/%02d/%04d", day, month, year));
            dateDialog.dispose();
        });
        buttonPanel.add(okButton);

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dateDialog.dispose());
        buttonPanel.add(cancelButton);

        dateDialog.add(datePanel, BorderLayout.CENTER);
        dateDialog.add(buttonPanel, BorderLayout.SOUTH);
        dateDialog.setVisible(true);
    }

    private void generateReport() {
        String fromDate = fromDateField.getText().trim();
        String toDate = toDateField.getText().trim();

        if (fromDate.isEmpty() || toDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select both From Date and To Date!");
            return;
        }

        String filterType = (String) filterTypeCombo.getSelectedItem();

        // Validate specific product selection
        if ("Specific Product".equals(filterType)) {
            if (productCombo.getSelectedIndex() <= 0) {
                JOptionPane.showMessageDialog(this, "Please select a product!");
                return;
            }
        }

        try {
            tableModel.setRowCount(0);

            // Build SQL based on filter type
            String sql;
            String specificProdCode = null;

            if ("Specific Product".equals(filterType)) {
                // Get selected product code
                String selected = (String) productCombo.getSelectedItem();
                specificProdCode = selected.split(" - ")[0];

                sql = "SELECT c.cat_name, c.cat_code, p.prod_code, p.prod_name, p.unit_price " +
                     "FROM products p " +
                     "JOIN categories c ON p.cat_code = c.cat_code " +
                     "WHERE p.comp_code = ? AND p.is_active = 'Y' AND p.prod_code = ? " +
                     "ORDER BY c.cat_code, p.prod_name";
            } else {
                sql = "SELECT c.cat_name, c.cat_code, p.prod_code, p.prod_name, p.unit_price " +
                     "FROM products p " +
                     "JOIN categories c ON p.cat_code = c.cat_code " +
                     "WHERE p.comp_code = ? AND p.is_active = 'Y' " +
                     "ORDER BY c.cat_code, p.prod_name";
            }

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            if ("Specific Product".equals(filterType)) {
                stmt.setString(2, specificProdCode);
            }
            ResultSet rs = stmt.executeQuery();

            // Group products by category
            Map<String, java.util.List<StockData>> categoryMap = new LinkedHashMap<>();

            while (rs.next()) {
                String category = rs.getString("CAT_NAME");
                String prodCode = rs.getString("PROD_CODE");
                String prodName = rs.getString("PROD_NAME");
                double unitPrice = rs.getDouble("UNIT_PRICE");

                // Calculate stock movements for this product
                StockData stockData = calculateStockData(prodCode, fromDate, toDate, unitPrice);
                stockData.productName = prodName;

                // Apply "Only Products with Values" filter
                if ("Only Products with Values".equals(filterType)) {
                    // Skip products with no movement (no opening, purchase, or sale)
                    boolean hasValue = stockData.openingQty != 0 ||
                                      stockData.purchaseQty != 0 ||
                                      stockData.soldQty != 0 ||
                                      stockData.balanceQty != 0;
                    if (!hasValue) {
                        continue; // Skip this product
                    }
                }

                if (!categoryMap.containsKey(category)) {
                    categoryMap.put(category, new ArrayList<>());
                }
                categoryMap.get(category).add(stockData);
            }

            rs.close();
            stmt.close();

            // Populate table with grouped data
            double grandOpeningQty = 0, grandPurchaseQty = 0, grandSoldQty = 0, grandBalanceQty = 0;
            double grandSaleAmount = 0, grandPurchaseAmount = 0;

            for (Map.Entry<String, java.util.List<StockData>> entry : categoryMap.entrySet()) {
                String category = entry.getKey();
                java.util.List<StockData> products = entry.getValue();

                // Add category header row
                Vector<Object> categoryRow = new Vector<>();
                categoryRow.add("CATEGORY: " + category);
                for (int i = 1; i < 7; i++) categoryRow.add(null);
                tableModel.addRow(categoryRow);

                // Add separator row
                Vector<Object> separatorRow = new Vector<>();
                separatorRow.add("─".repeat(80));
                for (int i = 1; i < 7; i++) separatorRow.add(null);
                tableModel.addRow(separatorRow);

                // Add products in this category
                double catOpeningQty = 0, catPurchaseQty = 0, catSoldQty = 0, catBalanceQty = 0;
                double catSaleAmount = 0, catPurchaseAmount = 0;

                for (StockData sd : products) {
                    Vector<Object> productRow = new Vector<>();
                    productRow.add(sd.productName);
                    productRow.add(sd.openingQty);
                    productRow.add(sd.purchaseQty);
                    productRow.add(sd.soldQty);
                    productRow.add(sd.balanceQty);
                    productRow.add(sd.saleAmount);
                    productRow.add(sd.purchaseAmount);
                    tableModel.addRow(productRow);

                    catOpeningQty += sd.openingQty;
                    catPurchaseQty += sd.purchaseQty;
                    catSoldQty += sd.soldQty;
                    catBalanceQty += sd.balanceQty;
                    catSaleAmount += sd.saleAmount;
                    catPurchaseAmount += sd.purchaseAmount;
                }

                // Add category subtotal row
                Vector<Object> subtotalRow = new Vector<>();
                subtotalRow.add("SUB TOTAL - " + category);
                subtotalRow.add(catOpeningQty);
                subtotalRow.add(catPurchaseQty);
                subtotalRow.add(catSoldQty);
                subtotalRow.add(catBalanceQty);
                subtotalRow.add(catSaleAmount);
                subtotalRow.add(catPurchaseAmount);
                tableModel.addRow(subtotalRow);

                // Add blank row for spacing
                Vector<Object> blankRow = new Vector<>();
                for (int i = 0; i < 7; i++) blankRow.add(null);
                tableModel.addRow(blankRow);

                // Add to grand totals
                grandOpeningQty += catOpeningQty;
                grandPurchaseQty += catPurchaseQty;
                grandSoldQty += catSoldQty;
                grandBalanceQty += catBalanceQty;
                grandSaleAmount += catSaleAmount;
                grandPurchaseAmount += catPurchaseAmount;
            }

            // Add grand total row
            Vector<Object> grandTotalRow = new Vector<>();
            grandTotalRow.add("GRAND TOTAL");
            grandTotalRow.add(grandOpeningQty);
            grandTotalRow.add(grandPurchaseQty);
            grandTotalRow.add(grandSoldQty);
            grandTotalRow.add(grandBalanceQty);
            grandTotalRow.add(grandSaleAmount);
            grandTotalRow.add(grandPurchaseAmount);
            tableModel.addRow(grandTotalRow);

            // Apply custom renderer
            reportTable.setDefaultRenderer(Object.class, new StockReportRenderer());

            if (categoryMap.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No data found!");
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error generating report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private StockData calculateStockData(String prodCode, String fromDate, String toDate, double unitPrice) {
        StockData data = new StockData();

        try {
            // Calculate opening stock = closing stock of previous day (before from date)
            // Opening Stock = Total Purchases before from date - Total Sales before from date

            // Get total purchases before from date
            String openingPurchaseSql = "SELECT NVL(SUM(pi.quantity), 0) as opening_purchase " +
                                       "FROM purchase_invoice_items pi " +
                                       "JOIN purchase_invoices pinv ON pi.inv_id = pinv.inv_id " +
                                       "WHERE pi.prod_code = ? AND pinv.comp_code = ? " +
                                       "AND pinv.inv_date < TO_DATE(?, 'dd/MM/yyyy')";

            PreparedStatement openingPurchaseStmt = connection.prepareStatement(openingPurchaseSql);
            openingPurchaseStmt.setString(1, prodCode);
            openingPurchaseStmt.setString(2, currentCompanyCode);
            openingPurchaseStmt.setString(3, fromDate);
            ResultSet openingPurchaseRs = openingPurchaseStmt.executeQuery();

            double openingPurchase = 0;
            if (openingPurchaseRs.next()) {
                openingPurchase = openingPurchaseRs.getDouble("OPENING_PURCHASE");
            }
            openingPurchaseRs.close();
            openingPurchaseStmt.close();

            // Get total sales before from date
            String openingSalesSql = "SELECT NVL(SUM(si.quantity), 0) as opening_sales " +
                                    "FROM sales_invoice_items si " +
                                    "JOIN sales_invoices sinv ON si.inv_id = sinv.inv_id " +
                                    "WHERE si.prod_code = ? AND sinv.comp_code = ? " +
                                    "AND sinv.inv_date < TO_DATE(?, 'dd/MM/yyyy')";

            PreparedStatement openingSalesStmt = connection.prepareStatement(openingSalesSql);
            openingSalesStmt.setString(1, prodCode);
            openingSalesStmt.setString(2, currentCompanyCode);
            openingSalesStmt.setString(3, fromDate);
            ResultSet openingSalesRs = openingSalesStmt.executeQuery();

            double openingSales = 0;
            if (openingSalesRs.next()) {
                openingSales = openingSalesRs.getDouble("OPENING_SALES");
            }
            openingSalesRs.close();
            openingSalesStmt.close();

            // Opening stock = Purchases - Sales (as of day before from date)
            data.openingQty = openingPurchase - openingSales;

            // Calculate purchases in date range
            String purchaseSql = "SELECT NVL(SUM(pi.quantity), 0) as purchase_qty, " +
                                "NVL(SUM(pi.quantity * pi.unit_price), 0) as purchase_amount " +
                                "FROM purchase_invoice_items pi " +
                                "JOIN purchase_invoices pinv ON pi.inv_id = pinv.inv_id " +
                                "WHERE pi.prod_code = ? AND pinv.comp_code = ? " +
                                "AND pinv.inv_date BETWEEN TO_DATE(?, 'dd/MM/yyyy') AND TO_DATE(?, 'dd/MM/yyyy')";

            PreparedStatement purchaseStmt = connection.prepareStatement(purchaseSql);
            purchaseStmt.setString(1, prodCode);
            purchaseStmt.setString(2, currentCompanyCode);
            purchaseStmt.setString(3, fromDate);
            purchaseStmt.setString(4, toDate);
            ResultSet purchaseRs = purchaseStmt.executeQuery();

            if (purchaseRs.next()) {
                data.purchaseQty = purchaseRs.getDouble("PURCHASE_QTY");
                data.purchaseAmount = purchaseRs.getDouble("PURCHASE_AMOUNT");
            }
            purchaseRs.close();
            purchaseStmt.close();

            // Calculate sales in date range
            // Use line_total which includes discount applied (quantity × rate after discount)
            String salesSql = "SELECT NVL(SUM(si.quantity), 0) as sold_qty, " +
                             "NVL(SUM(si.line_total), 0) as sale_amount " +
                             "FROM sales_invoice_items si " +
                             "JOIN sales_invoices sinv ON si.inv_id = sinv.inv_id " +
                             "WHERE si.prod_code = ? AND sinv.comp_code = ? " +
                             "AND sinv.inv_date BETWEEN TO_DATE(?, 'dd/MM/yyyy') AND TO_DATE(?, 'dd/MM/yyyy')";

            PreparedStatement salesStmt = connection.prepareStatement(salesSql);
            salesStmt.setString(1, prodCode);
            salesStmt.setString(2, currentCompanyCode);
            salesStmt.setString(3, fromDate);
            salesStmt.setString(4, toDate);
            ResultSet salesRs = salesStmt.executeQuery();

            if (salesRs.next()) {
                data.soldQty = salesRs.getDouble("SOLD_QTY");
                data.saleAmount = salesRs.getDouble("SALE_AMOUNT");
            }
            salesRs.close();
            salesStmt.close();

            // Calculate balance
            data.balanceQty = data.openingQty + data.purchaseQty - data.soldQty;

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return data;
    }

    private void printReport() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data to print! Please generate the report first.");
            return;
        }

        try {
            StringBuilder report = new StringBuilder();
            report.append("=".repeat(150)).append("\n");
            report.append("                              STOCK CLOSING REPORT\n");
            report.append("=".repeat(150)).append("\n");
            report.append("Company: ").append(currentCompanyName).append("\n");
            report.append("From Date: ").append(fromDateField.getText()).append("  To Date: ").append(toDateField.getText()).append("\n");
            report.append("=".repeat(150)).append("\n\n");

            // Header
            report.append(String.format("%-40s %12s %12s %12s %12s %15s %15s%n",
                "Product Name", "Opening Qty", "Purchase Qty", "Sold Qty", "Balance Qty", "Sale Amount", "Purchase Amount"));
            report.append("-".repeat(150)).append("\n");

            for (int i = 0; i < tableModel.getRowCount(); i++) {
                String productName = (String) tableModel.getValueAt(i, 0);

                if (productName == null || productName.trim().isEmpty()) {
                    report.append("\n");
                    continue;
                }

                if (productName.startsWith("CATEGORY:") || productName.startsWith("─")) {
                    report.append("\n").append(productName).append("\n");
                    report.append("-".repeat(150)).append("\n");
                } else if (productName.startsWith("SUB TOTAL") || productName.startsWith("GRAND TOTAL")) {
                    report.append("-".repeat(150)).append("\n");
                    report.append(String.format("%-40s %12.2f %12.2f %12.2f %12.2f %15.2f %15.2f%n",
                        productName,
                        getDoubleValue(i, 1),
                        getDoubleValue(i, 2),
                        getDoubleValue(i, 3),
                        getDoubleValue(i, 4),
                        getDoubleValue(i, 5),
                        getDoubleValue(i, 6)));
                    report.append("-".repeat(150)).append("\n");
                } else {
                    report.append(String.format("%-40s %12.2f %12.2f %12.2f %12.2f %15.2f %15.2f%n",
                        productName,
                        getDoubleValue(i, 1),
                        getDoubleValue(i, 2),
                        getDoubleValue(i, 3),
                        getDoubleValue(i, 4),
                        getDoubleValue(i, 5),
                        getDoubleValue(i, 6)));
                }
            }

            report.append("\n").append("=".repeat(150)).append("\n");
            report.append("End of Report\n");

            JTextArea textArea = new JTextArea(report.toString());
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
            textArea.setEditable(false);

            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(1200, 600));

            JOptionPane.showMessageDialog(this, scrollPane, "Print Preview", JOptionPane.PLAIN_MESSAGE);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error generating print preview: " + ex.getMessage());
        }
    }

    private double getDoubleValue(int row, int col) {
        Object value = tableModel.getValueAt(row, col);
        if (value instanceof Double) {
            return (Double) value;
        }
        return 0.0;
    }

    // Helper class to store stock data
    private class StockData {
        String productName;
        double openingQty = 0;
        double purchaseQty = 0;
        double soldQty = 0;
        double balanceQty = 0;
        double saleAmount = 0;
        double purchaseAmount = 0;
    }

    // Custom renderer for category headers and totals
    private class StockReportRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            String cellValue = value != null ? value.toString() : "";

            // Category header rows
            if (cellValue.startsWith("CATEGORY:")) {
                c.setFont(new Font("Arial", Font.BOLD, 13));
                c.setBackground(new Color(180, 200, 230));
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            // Separator rows
            else if (cellValue.startsWith("─")) {
                c.setFont(new Font("Arial", Font.PLAIN, 10));
                c.setBackground(new Color(220, 220, 220));
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            // Subtotal rows
            else if (cellValue.startsWith("SUB TOTAL")) {
                c.setFont(new Font("Arial", Font.BOLD, 12));
                c.setBackground(new Color(255, 255, 200));
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            // Grand total row
            else if (cellValue.startsWith("GRAND TOTAL")) {
                c.setFont(new Font("Arial", Font.BOLD, 14));
                c.setBackground(new Color(200, 255, 200));
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            // Product rows
            else {
                c.setFont(new Font("Arial", Font.PLAIN, 11));
                c.setBackground(Color.WHITE);
                if (column == 0) {
                    setHorizontalAlignment(SwingConstants.LEFT);
                } else {
                    setHorizontalAlignment(SwingConstants.RIGHT);
                }
            }

            return c;
        }
    }
}
