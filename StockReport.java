import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Vector;

public class StockReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;


    // Filter fields
    private JComboBox<String> categoryCombo;
    private JCheckBox lowStockCheck, zeroStockCheck;
    private JTextField minStockField;

    // Report table
    private JTable reportTable;
    private DefaultTableModel tableModel;

    // Summary labels
    private JLabel totalProductsLabel, lowStockLabel, outOfStockLabel, totalValueLabel;

    public StockReport(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Stock Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
    }
    
    private void initializeForm() {
        setSize(1200, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        
        // Main panel with filters, report, and summary
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Filter panel
        JPanel filterPanel = createFilterPanel();
        
        // Report table panel
        JPanel tablePanel = createTablePanel();
        
        // Summary panel
        JPanel summaryPanel = createSummaryPanel();
        
        mainPanel.add(filterPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(summaryPanel, BorderLayout.SOUTH);
        
        add(mainPanel, BorderLayout.CENTER);
        
        loadCategories();
        generateReport(); // Auto-generate initial report
    }
    
    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel(new GridLayout(2, 4, 10, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Stock Filters"));
        
        // Row 1
        filterPanel.add(new JLabel("Category:"));
        categoryCombo = new JComboBox<>();
        categoryCombo.addItem("All Categories");
        filterPanel.add(categoryCombo);
        
        filterPanel.add(new JLabel("Min Stock Level:"));
        minStockField = new JTextField("5");
        filterPanel.add(minStockField);
        
        // Row 2
        filterPanel.add(new JLabel("Stock Alerts:"));
        JPanel alertPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lowStockCheck = new JCheckBox("Show Low Stock");
        zeroStockCheck = new JCheckBox("Show Out of Stock");
        alertPanel.add(lowStockCheck);
        alertPanel.add(zeroStockCheck);
        filterPanel.add(alertPanel);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton generateButton = new JButton("Generate Report");
        JButton printButton = new JButton("Print Report");
        JButton exportButton = new JButton("Export PDF");
        
        generateButton.addActionListener(e -> generateReport());
        printButton.addActionListener(e -> printReport());
        exportButton.addActionListener(e -> exportToPDF());
        
        buttonPanel.add(generateButton);
        buttonPanel.add(printButton);
        buttonPanel.add(exportButton);
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);

        
        filterPanel.add(buttonPanel);
        
        return filterPanel;
    }
    
    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Stock Report"));
        
        // Create table model
        String[] columns = {"Product Code", "Product Name", "Category", "Current Stock", "Min Stock", "Unit Price", "Stock Value", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            
            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 3, 4, 5, 6 -> Double.class; // Stock quantities and prices
                    default -> String.class;
                };
            }
        };
        
        reportTable = new JTable(tableModel);
        reportTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        // Set column widths
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(100); // Product Code
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(200); // Product Name
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(120); // Category
        reportTable.getColumnModel().getColumn(3).setPreferredWidth(80);  // Current Stock
        reportTable.getColumnModel().getColumn(4).setPreferredWidth(80);  // Min Stock
        reportTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Unit Price
        reportTable.getColumnModel().getColumn(6).setPreferredWidth(100); // Stock Value
        reportTable.getColumnModel().getColumn(7).setPreferredWidth(80);  // Status
        
        JScrollPane scrollPane = new JScrollPane(reportTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        
        return tablePanel;
    }
    
    private JPanel createSummaryPanel() {
        JPanel summaryPanel = new JPanel(new GridLayout(1, 8, 10, 10));
        summaryPanel.setBorder(BorderFactory.createTitledBorder("Stock Summary"));
        summaryPanel.setBackground(new Color(240, 240, 240));
        
        summaryPanel.add(new JLabel("Total Products:"));
        totalProductsLabel = new JLabel("0");
        totalProductsLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        summaryPanel.add(totalProductsLabel);
        
        summaryPanel.add(new JLabel("Low Stock:"));
        lowStockLabel = new JLabel("0");
        lowStockLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        lowStockLabel.setForeground(Color.ORANGE.darker());
        summaryPanel.add(lowStockLabel);
        
        summaryPanel.add(new JLabel("Out of Stock:"));
        outOfStockLabel = new JLabel("0");
        outOfStockLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        outOfStockLabel.setForeground(Color.RED);
        summaryPanel.add(outOfStockLabel);
        
        summaryPanel.add(new JLabel("Total Value:"));
        totalValueLabel = new JLabel("0.00");
        totalValueLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalValueLabel.setFont(new Font("Arial", Font.BOLD, 12));
        summaryPanel.add(totalValueLabel);
        
        return summaryPanel;
    }
    
    private void loadCategories() {
        try {
            categoryCombo.removeAllItems();
            categoryCombo.addItem("All Categories");

            String sql = "SELECT cat_code, cat_name FROM categories " +
                        "WHERE is_active = 'Y' AND comp_code = ? " +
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
    
    private void generateReport() {
        try {
            tableModel.setRowCount(0); // Clear existing data
            
            String selectedCategory = (String) categoryCombo.getSelectedItem();
            boolean showLowStock = lowStockCheck.isSelected();
            boolean showZeroStock = zeroStockCheck.isSelected();
            int minStockLevel = 5;
            
            try {
                minStockLevel = Integer.parseInt(minStockField.getText());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "❌ Please enter valid minimum stock level!");
                return;
            }
            
            // Build the query
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT p.prod_code, p.prod_name, c.cat_name, ");
            sql.append("p.current_stock, p.min_stock_level, p.unit_price, ");
            sql.append("(p.current_stock * p.unit_price) as stock_value ");
            sql.append("FROM products p ");
            sql.append("LEFT JOIN categories c ON p.cat_code = c.cat_code ");
            sql.append("WHERE p.is_active = 'Y' ");
            sql.append("AND p.comp_code = '").append(currentCompanyCode).append("' ");
            
            if (!selectedCategory.equals("All Categories")) {
                String catCode = selectedCategory.split(" - ")[0];
                sql.append("AND p.cat_code = '").append(catCode).append("' ");
            }
            
            if (showLowStock) {
                sql.append("AND p.current_stock <= p.min_stock_level ");
            }
            
            if (showZeroStock) {
                sql.append("AND p.current_stock = 0 ");
            }
            
            sql.append("ORDER BY c.cat_name, p.prod_name");
            
            PreparedStatement stmt = connection.prepareStatement(sql.toString());
            ResultSet rs = stmt.executeQuery();
            
            int totalProducts = 0;
            int lowStockCount = 0;
            int outOfStockCount = 0;
            double totalValue = 0;
            
            while (rs.next()) {
                String prodCode = rs.getString("prod_code");
                String prodName = rs.getString("prod_name");
                String category = rs.getString("cat_name");
                double currentStock = rs.getDouble("current_stock");
                double minStock = rs.getDouble("min_stock_level");
                double unitPrice = rs.getDouble("unit_price");
                double stockValue = rs.getDouble("stock_value");
                
                // Determine status
                String status;
                if (currentStock == 0) {
                    status = "OUT OF STOCK";
                    outOfStockCount++;
                } else if (currentStock <= minStock) {
                    status = "LOW STOCK";
                    lowStockCount++;
                } else {
                    status = "IN STOCK";
                }
                
                Vector<Object> row = new Vector<>();
                row.add(prodCode);
                row.add(prodName);
                row.add(category);
                row.add(currentStock);
                row.add(minStock);
                row.add(unitPrice);
                row.add(stockValue);
                row.add(status);
                
                tableModel.addRow(row);
                
                totalProducts++;
                totalValue += stockValue;
            }
            
            rs.close();
            stmt.close();
            
            // Update summary
            updateSummary(totalProducts, lowStockCount, outOfStockCount, totalValue);
            
            if (totalProducts == 0) {
                JOptionPane.showMessageDialog(this, "ℹ️ No products found for the selected criteria.");
            } else {
                JOptionPane.showMessageDialog(this, "✅ Report generated with " + totalProducts + " products.");
            }
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error generating report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void updateSummary(int totalProducts, int lowStock, int outOfStock, double totalValue) {
        totalProductsLabel.setText(String.valueOf(totalProducts));
        lowStockLabel.setText(String.valueOf(lowStock));
        outOfStockLabel.setText(String.valueOf(outOfStock));
        totalValueLabel.setText(String.format("%.2f", totalValue));
    }
    
    private void printReport() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "❌ No data to print!");
            return;
        }
        
        StringBuilder reportContent = new StringBuilder();
        reportContent.append("STOCK REPORT\n");
        reportContent.append("============\n\n");
        
        // Header info
        reportContent.append("Generated on: ").append(new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date())).append("\n");
        reportContent.append("Category: ").append(categoryCombo.getSelectedItem()).append("\n");
        reportContent.append("Filters: ");
        if (lowStockCheck.isSelected()) reportContent.append("Low Stock ");
        if (zeroStockCheck.isSelected()) reportContent.append("Out of Stock ");
        reportContent.append("\n\n");
        
        // Column headers
        reportContent.append(String.format("%-15s %-25s %-15s %8s %8s %10s %12s %s\n",
            "Product Code", "Product Name", "Category", "Curr Stk", "Min Stk", "Unit Price", "Stock Value", "Status"));
        reportContent.append(String.format("%-15s %-25s %-15s %8s %8s %10s %12s %s\n",
            "---------------", "-------------------------", "---------------", 
            "--------", "--------", "----------", "------------", "----------"));
        
        // Data rows
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String prodCode = (String) tableModel.getValueAt(i, 0);
            String prodName = (String) tableModel.getValueAt(i, 1);
            String category = (String) tableModel.getValueAt(i, 2);
            double currentStock = (Double) tableModel.getValueAt(i, 3);
            double minStock = (Double) tableModel.getValueAt(i, 4);
            double unitPrice = (Double) tableModel.getValueAt(i, 5);
            double stockValue = (Double) tableModel.getValueAt(i, 6);
            String status = (String) tableModel.getValueAt(i, 7);
            
            reportContent.append(String.format("%-15s %-25s %-15s %8.1f %8.1f %10.2f %12.2f %s\n",
                prodCode, 
                prodName.length() > 25 ? prodName.substring(0, 22) + "..." : prodName,
                category.length() > 15 ? category.substring(0, 12) + "..." : category,
                currentStock, minStock, unitPrice, stockValue, status));
        }
        
        // Summary
        reportContent.append("\n").append("=".repeat(110)).append("\n");
        reportContent.append(String.format("TOTAL PRODUCTS: %85d\n", Integer.parseInt(totalProductsLabel.getText())));
        reportContent.append(String.format("LOW STOCK ITEMS: %84d\n", Integer.parseInt(lowStockLabel.getText())));
        reportContent.append(String.format("OUT OF STOCK ITEMS: %81d\n", Integer.parseInt(outOfStockLabel.getText())));
        reportContent.append(String.format("TOTAL STOCK VALUE: %82.2f\n", Double.parseDouble(totalValueLabel.getText())));
        
        PrintUtility.printContent(reportContent.toString(), "Stock Report", false);
    }
    
    private void exportToPDF() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "❌ No data to export!");
            return;
        }
        
        JOptionPane.showMessageDialog(this, 
            "📄 PDF Export Feature\n\n" +
            "Stock Report PDF will include:\n" +
            "• Professional stock report layout\n" +
            "• Category-wise grouping\n" +
            "• Stock alerts and warnings\n" +
            "• Stock valuation summary\n" +
            "• Low stock highlights");
    }
}