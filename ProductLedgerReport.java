import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ProductLedgerReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;

    // Filter fields
    private JComboBox<String> productCombo;
    private JComboBox<String> categoryCombo;
    private JTextField fromDateField, toDateField;
    private JTextField productSearchField;

    // Report table
    private JTable reportTable;
    private DefaultTableModel tableModel;

    // Summary labels
    private JLabel totalInLabel, totalOutLabel, closingStockLabel;
    private JLabel openingStockLabel, totalValueLabel;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public ProductLedgerReport(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Product Ledger Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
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

        mainPanel.add(filterPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(summaryPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Set default dates
        setDefaultDates();
        loadCategories();
        loadProducts();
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

        row1.add(new JLabel("Search Product:"));
        productSearchField = new JTextField(20);
        productSearchField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                filterProductCombo(productSearchField.getText());
            }
        });
        row1.add(productSearchField);

        row1.add(new JLabel("Product:"));
        productCombo = new JComboBox<>();
        productCombo.setPreferredSize(new Dimension(350, 25));
        productCombo.addItem("All Products");
        productCombo.setEditable(true);
        row1.add(productCombo);

        row1.add(Box.createHorizontalStrut(20));
        row1.add(new JLabel("Category:"));
        categoryCombo = new JComboBox<>();
        categoryCombo.setPreferredSize(new Dimension(150, 25));
        categoryCombo.addItem("All Categories");
        categoryCombo.addActionListener(e -> filterProductsByCategory());
        row1.add(categoryCombo);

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
        JButton printButton = new JButton("Print (A4)");
        JButton clearButton = new JButton("Clear");
        JButton closeButton = new JButton("Close");

        generateButton.setBackground(new Color(50, 150, 50));
        generateButton.setForeground(Color.WHITE);
        generateButton.setFocusPainted(false);

        generateButton.addActionListener(e -> generateReport());
        printButton.addActionListener(e -> printReport());
        clearButton.addActionListener(e -> clearReport());
        closeButton.addActionListener(e -> dispose());

        row2.add(Box.createHorizontalStrut(20));
        row2.add(generateButton);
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
            "Product Movement Ledger",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        // Create table model
        String[] columns = {"Date", "Transaction Type", "Document #", "Qty In", "Qty Out", "Balance", "Unit Price", "Value"};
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
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(100); // Date
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(150); // Type
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(150); // Doc #
        reportTable.getColumnModel().getColumn(3).setPreferredWidth(100); // Qty In
        reportTable.getColumnModel().getColumn(4).setPreferredWidth(100); // Qty Out
        reportTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Balance
        reportTable.getColumnModel().getColumn(6).setPreferredWidth(100); // Unit Price
        reportTable.getColumnModel().getColumn(7).setPreferredWidth(120); // Value

        // Right align numeric columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        reportTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);
        reportTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
        reportTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);
        reportTable.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);
        reportTable.getColumnModel().getColumn(7).setCellRenderer(rightRenderer);

        // Center align date and type columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        reportTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        reportTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);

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

        JLabel openingLabelText = new JLabel("Opening Stock:");
        openingLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        summaryPanel.add(openingLabelText);

        openingStockLabel = new JLabel("0.00");
        openingStockLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        openingStockLabel.setForeground(new Color(0, 100, 150));
        openingStockLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        openingStockLabel.setBackground(Color.WHITE);
        openingStockLabel.setOpaque(true);
        summaryPanel.add(openingStockLabel);

        JLabel inLabelText = new JLabel("Total In:");
        inLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        summaryPanel.add(inLabelText);

        totalInLabel = new JLabel("0.00");
        totalInLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalInLabel.setForeground(new Color(0, 150, 0));
        totalInLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalInLabel.setBackground(Color.WHITE);
        totalInLabel.setOpaque(true);
        summaryPanel.add(totalInLabel);

        JLabel outLabelText = new JLabel("Total Out:");
        outLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        summaryPanel.add(outLabelText);

        totalOutLabel = new JLabel("0.00");
        totalOutLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalOutLabel.setForeground(new Color(200, 0, 0));
        totalOutLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalOutLabel.setBackground(Color.WHITE);
        totalOutLabel.setOpaque(true);
        summaryPanel.add(totalOutLabel);

        JLabel closingLabelText = new JLabel("Closing Stock:");
        closingLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        summaryPanel.add(closingLabelText);

        closingStockLabel = new JLabel("0.00");
        closingStockLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        closingStockLabel.setForeground(Color.BLACK);
        closingStockLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.BLACK, 2),
            BorderFactory.createEmptyBorder(5, 15, 5, 15)));
        closingStockLabel.setBackground(new Color(255, 255, 200));
        closingStockLabel.setOpaque(true);
        summaryPanel.add(closingStockLabel);

        JLabel valueLabelText = new JLabel("Total Value:");
        valueLabelText.setFont(new Font("Arial", Font.BOLD, 13));
        summaryPanel.add(valueLabelText);

        totalValueLabel = new JLabel("0.00");
        totalValueLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        totalValueLabel.setForeground(new Color(0, 0, 150));
        totalValueLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        totalValueLabel.setBackground(Color.WHITE);
        totalValueLabel.setOpaque(true);
        summaryPanel.add(totalValueLabel);

        return summaryPanel;
    }

    private void setDefaultDates() {
        Date today = new Date();
        fromDateField.setText("01-" + new SimpleDateFormat("MM-yyyy").format(today));
        toDateField.setText(dateFormat.format(today));
    }

    private void loadCategories() {
        try {
            categoryCombo.removeAllItems();
            categoryCombo.addItem("All Categories");

            String sql = "SELECT cat_code, cat_name FROM categories " +
                        "WHERE comp_code = ? " +
                        "ORDER BY cat_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                categoryCombo.addItem(rs.getString("cat_code") + " - " + rs.getString("cat_name"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading categories: " + ex.getMessage());
        }
    }

    private void loadProducts() {
        try {
            productCombo.removeAllItems();
            productCombo.addItem("All Products");

            String sql = "SELECT prod_code, prod_name FROM products " +
                        "WHERE comp_code = ? " +
                        "ORDER BY prod_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                productCombo.addItem(rs.getString("prod_code") + " - " + rs.getString("prod_name"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading products: " + ex.getMessage());
        }
    }

    private void filterProductsByCategory() {
        String selectedCategory = (String) categoryCombo.getSelectedItem();
        if (selectedCategory == null || selectedCategory.equals("All Categories")) {
            loadProducts();
            return;
        }

        try {
            productCombo.removeAllItems();
            productCombo.addItem("All Products");

            // Extract cat_code from "CODE - NAME" format
            String catCode = selectedCategory.split(" - ")[0];

            String sql = "SELECT prod_code, prod_name FROM products " +
                        "WHERE comp_code = ? AND cat_code = ? " +
                        "ORDER BY prod_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, catCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                productCombo.addItem(rs.getString("prod_code") + " - " + rs.getString("prod_name"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error filtering products: " + ex.getMessage());
        }
    }

    private void filterProductCombo(String searchText) {
        if (searchText == null || searchText.trim().isEmpty()) {
            loadProducts();
            return;
        }

        try {
            productCombo.removeAllItems();
            productCombo.addItem("All Products");

            String search = searchText.trim().toUpperCase();

            String sql = "SELECT prod_code, prod_name FROM products " +
                        "WHERE comp_code = ? " +
                        "AND (UPPER(prod_code) LIKE ? OR UPPER(prod_name) LIKE ?) " +
                        "ORDER BY prod_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, "%" + search + "%");
            stmt.setString(3, "%" + search + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                productCombo.addItem(rs.getString("prod_code") + " - " + rs.getString("prod_name"));
            }

            rs.close();
            stmt.close();

            if (productCombo.getItemCount() > 1) {
                productCombo.showPopup();
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error filtering products: " + ex.getMessage());
        }
    }

    private void generateReport() {
        try {
            tableModel.setRowCount(0);

            String selectedProduct = (String) productCombo.getSelectedItem();
            String fromDate = fromDateField.getText();
            String toDate = toDateField.getText();

            if (selectedProduct.equals("All Products")) {
                JOptionPane.showMessageDialog(this, "Please select a specific product!");
                return;
            }

            String prodCode = selectedProduct.split(" - ")[0];

            // Get opening balance
            double openingStock = getOpeningStock(prodCode, fromDate);
            openingStockLabel.setText(String.format("%.2f", openingStock));

            if (openingStock != 0) {
                tableModel.addRow(new Object[]{
                    "",
                    "OPENING STOCK",
                    "",
                    "",
                    "",
                    String.format("%.2f", openingStock),
                    "",
                    ""
                });
            }

            // Build query for all product movements
            StringBuilder sql = new StringBuilder();

            // Purchase invoice items (Qty In - increases stock)
            sql.append("SELECT pi.inv_date as trans_date, 'PURCHASE' as trans_type, ");
            sql.append("pi.inv_number as doc_no, pii.quantity as qty, pii.unit_price as price ");
            sql.append("FROM purchase_invoices pi ");
            sql.append("JOIN purchase_invoice_items pii ON pi.inv_id = pii.inv_id ");
            sql.append("WHERE pi.comp_code = ? AND pii.prod_code = ? ");
            sql.append("AND pi.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            sql.append("UNION ALL ");

            // Sales invoice items (Qty Out - decreases stock)
            sql.append("SELECT si.inv_date as trans_date, 'SALE' as trans_type, ");
            sql.append("si.inv_number as doc_no, sii.quantity as qty, sii.unit_price as price ");
            sql.append("FROM sales_invoices si ");
            sql.append("JOIN sales_invoice_items sii ON si.inv_id = sii.inv_id ");
            sql.append("WHERE si.comp_code = ? AND sii.prod_code = ? ");
            sql.append("AND si.inv_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            sql.append("UNION ALL ");

            // Sales return items (Qty In - increases stock)
            sql.append("SELECT sr.return_date as trans_date, 'RETURN' as trans_type, ");
            sql.append("sr.return_number as doc_no, sri.quantity_returned as qty, sri.unit_price as price ");
            sql.append("FROM sales_returns sr ");
            sql.append("JOIN sales_return_items sri ON sr.return_id = sri.return_id ");
            sql.append("WHERE sr.comp_code = ? AND sri.prod_code = ? ");
            sql.append("AND sr.return_date BETWEEN TO_DATE(?, 'dd-MM-yyyy') AND TO_DATE(?, 'dd-MM-yyyy') ");

            sql.append("ORDER BY trans_date, trans_type");

            PreparedStatement stmt = connection.prepareStatement(sql.toString());
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, prodCode);
            stmt.setString(3, fromDate);
            stmt.setString(4, toDate);
            stmt.setString(5, currentCompanyCode);
            stmt.setString(6, prodCode);
            stmt.setString(7, fromDate);
            stmt.setString(8, toDate);
            stmt.setString(9, currentCompanyCode);
            stmt.setString(10, prodCode);
            stmt.setString(11, fromDate);
            stmt.setString(12, toDate);

            ResultSet rs = stmt.executeQuery();

            double totalIn = 0;
            double totalOut = 0;
            double runningBalance = openingStock;
            double totalValue = 0;
            int rowCount = 0;

            while (rs.next()) {
                String transDate = dateFormat.format(rs.getDate("trans_date"));
                String transType = rs.getString("trans_type");
                String docNo = rs.getString("doc_no");
                double qty = rs.getDouble("qty");
                double price = rs.getDouble("price");

                double qtyIn = 0;
                double qtyOut = 0;

                if (transType.equals("PURCHASE") || transType.equals("RETURN")) {
                    qtyIn = qty;
                    runningBalance += qty;
                    totalIn += qty;
                } else if (transType.equals("SALE")) {
                    qtyOut = qty;
                    runningBalance -= qty;
                    totalOut += qty;
                }

                double value = qty * price;
                totalValue += (transType.equals("SALE") ? -value : value);

                tableModel.addRow(new Object[]{
                    transDate,
                    transType,
                    docNo,
                    qtyIn > 0 ? String.format("%.2f", qtyIn) : "",
                    qtyOut > 0 ? String.format("%.2f", qtyOut) : "",
                    String.format("%.2f", runningBalance),
                    String.format("%.2f", price),
                    String.format("%.2f", Math.abs(value))
                });

                rowCount++;
            }

            rs.close();
            stmt.close();

            // Update summary
            totalInLabel.setText(String.format("%.2f", totalIn));
            totalOutLabel.setText(String.format("%.2f", totalOut));
            closingStockLabel.setText(String.format("%.2f", runningBalance));
            totalValueLabel.setText(String.format("%.2f", Math.abs(runningBalance * getAveragePrice(prodCode))));

            if (rowCount == 0 && openingStock == 0) {
                JOptionPane.showMessageDialog(this, "No transactions found for the selected product and period.");
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error generating report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private double getOpeningStock(String prodCode, String fromDate) {
        try {
            // Calculate opening stock from all transactions before the from date
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT ");
            sql.append("COALESCE(SUM(CASE WHEN trans_type IN ('PURCHASE', 'RETURN') THEN qty ELSE -qty END), 0) as opening_stock ");
            sql.append("FROM ( ");

            sql.append("SELECT 'PURCHASE' as trans_type, pii.quantity as qty ");
            sql.append("FROM purchase_invoices pi ");
            sql.append("JOIN purchase_invoice_items pii ON pi.inv_id = pii.inv_id ");
            sql.append("WHERE pi.comp_code = ? AND pii.prod_code = ? AND pi.inv_date < TO_DATE(?, 'dd-MM-yyyy') ");

            sql.append("UNION ALL ");

            sql.append("SELECT 'SALE' as trans_type, sii.quantity as qty ");
            sql.append("FROM sales_invoices si ");
            sql.append("JOIN sales_invoice_items sii ON si.inv_id = sii.inv_id ");
            sql.append("WHERE si.comp_code = ? AND sii.prod_code = ? AND si.inv_date < TO_DATE(?, 'dd-MM-yyyy') ");

            sql.append("UNION ALL ");

            sql.append("SELECT 'RETURN' as trans_type, sri.quantity_returned as qty ");
            sql.append("FROM sales_returns sr ");
            sql.append("JOIN sales_return_items sri ON sr.return_id = sri.return_id ");
            sql.append("WHERE sr.comp_code = ? AND sri.prod_code = ? AND sr.return_date < TO_DATE(?, 'dd-MM-yyyy') ");

            sql.append(")");

            PreparedStatement stmt = connection.prepareStatement(sql.toString());
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, prodCode);
            stmt.setString(3, fromDate);
            stmt.setString(4, currentCompanyCode);
            stmt.setString(5, prodCode);
            stmt.setString(6, fromDate);
            stmt.setString(7, currentCompanyCode);
            stmt.setString(8, prodCode);
            stmt.setString(9, fromDate);

            ResultSet rs = stmt.executeQuery();
            double openingStock = 0;
            if (rs.next()) {
                openingStock = rs.getDouble("opening_stock");
            }

            rs.close();
            stmt.close();

            return openingStock;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return 0;
        }
    }

    private double getAveragePrice(String prodCode) {
        try {
            String sql = "SELECT sale_price FROM products WHERE prod_code = ? AND comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prodCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            double price = 0;
            if (rs.next()) {
                price = rs.getDouble("sale_price");
            }

            rs.close();
            stmt.close();
            return price;
        } catch (SQLException ex) {
            return 0;
        }
    }

    private void clearReport() {
        tableModel.setRowCount(0);
        openingStockLabel.setText("0.00");
        totalInLabel.setText("0.00");
        totalOutLabel.setText("0.00");
        closingStockLabel.setText("0.00");
        totalValueLabel.setText("0.00");
        productCombo.setSelectedIndex(0);
        categoryCombo.setSelectedIndex(0);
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

        double margin = 36;
        paper.setImageableArea(margin, margin, width - 2 * margin, height - 2 * margin);

        pageFormat.setPaper(paper);
        pageFormat.setOrientation(PageFormat.LANDSCAPE);

        printerJob.setPrintable(new ProductLedgerPrintable(), pageFormat);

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

    // Inner class for printing
    private class ProductLedgerPrintable implements Printable {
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
            String title = "PRODUCT LEDGER REPORT";
            FontMetrics fm = g2d.getFontMetrics();
            int titleWidth = fm.stringWidth(title);
            int pageWidth = (int) pageFormat.getImageableWidth();
            g2d.drawString(title, (pageWidth - titleWidth) / 2, y);
            y += lineHeight + 10;

            // Header info
            g2d.setFont(new Font("Arial", Font.PLAIN, 10));
            g2d.drawString("Company: " + currentCompanyName, 20, y);
            y += lineHeight;
            g2d.drawString("Period: " + fromDateField.getText() + " to " + toDateField.getText(), 20, y);
            y += lineHeight;
            g2d.drawString("Product: " + productCombo.getSelectedItem(), 20, y);
            y += lineHeight;
            g2d.drawString("Generated: " + new SimpleDateFormat("dd-MM-yyyy HH:mm").format(new Date()), 20, y);
            y += lineHeight + 5;

            // Draw horizontal line
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 10;

            // Column headers
            g2d.setFont(new Font("Arial", Font.BOLD, 9));
            g2d.drawString("Date", 20, y);
            g2d.drawString("Type", 100, y);
            g2d.drawString("Doc #", 180, y);
            g2d.drawString("Qty In", 280, y);
            g2d.drawString("Qty Out", 350, y);
            g2d.drawString("Balance", 420, y);
            g2d.drawString("Price", 500, y);
            g2d.drawString("Value", 580, y);
            y += 5;

            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 15;

            // Data rows
            g2d.setFont(new Font("Monospaced", Font.PLAIN, 8));
            for (int i = 0; i < Math.min(tableModel.getRowCount(), 25); i++) {
                if (y > pageFormat.getImageableHeight() - 100) {
                    break;
                }

                String date = (String) tableModel.getValueAt(i, 0);
                String type = (String) tableModel.getValueAt(i, 1);
                String docNo = (String) tableModel.getValueAt(i, 2);
                String qtyIn = (String) tableModel.getValueAt(i, 3);
                String qtyOut = (String) tableModel.getValueAt(i, 4);
                String balance = (String) tableModel.getValueAt(i, 5);
                String price = (String) tableModel.getValueAt(i, 6);
                String value = (String) tableModel.getValueAt(i, 7);

                g2d.drawString(date, 20, y);
                g2d.drawString(type, 100, y);
                g2d.drawString(docNo, 180, y);
                g2d.drawString(qtyIn, 280, y);
                g2d.drawString(qtyOut, 350, y);
                g2d.drawString(balance, 420, y);
                g2d.drawString(price, 500, y);
                g2d.drawString(value, 580, y);

                y += lineHeight;
            }

            // Draw line before totals
            y += 5;
            g2d.setStroke(new BasicStroke(2));
            g2d.drawLine(20, y, pageWidth - 20, y);
            y += 15;

            // Summary
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString("Opening: " + openingStockLabel.getText(), 150, y);
            g2d.drawString("Total In: " + totalInLabel.getText(), 280, y);
            g2d.drawString("Total Out: " + totalOutLabel.getText(), 380, y);
            g2d.drawString("Closing: " + closingStockLabel.getText(), 490, y);

            // Footer
            g2d.setFont(new Font("Arial", Font.ITALIC, 9));
            g2d.drawString("Developed by: ASIF RAZA", 20, (int) pageFormat.getImageableHeight() - 10);

            return PAGE_EXISTS;
        }
    }
}
