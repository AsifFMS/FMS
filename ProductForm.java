import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class ProductForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    
    // UI Field declarations
    private JTextField productCodeField, productNameField, purchaseRateField;
    private JTextField salesRateField, openingStockField;
    private JComboBox<String> categoryCombo, unitMeasureCombo;
    private JTextArea descriptionArea;
    private JTable productTable;
    private DefaultTableModel tableModel;
    
    public ProductForm(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Product Management - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
        loadProducts();
        loadCategories();
    }
    
    private void initializeForm() {
        setSize(1000, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        
        // Create main panel with split
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setDividerLocation(300);
        splitPane.setResizeWeight(0.5);
        
        // Top panel - Form
        JPanel formPanel = createFormPanel();
        
        // Bottom panel - Table
        JPanel tablePanel = createTablePanel();
        
        splitPane.setTopComponent(formPanel);
        splitPane.setBottomComponent(tablePanel);
        
        add(splitPane, BorderLayout.CENTER);
    }
    
    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new BorderLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Add New Product"));
        
        JPanel fieldsPanel = new JPanel(new GridLayout(6, 4, 10, 10));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Row 1
        fieldsPanel.add(new JLabel("Product Code*:"));
        productCodeField = new JTextField();
        fieldsPanel.add(productCodeField);
        
        fieldsPanel.add(new JLabel("Product Name*:"));
        productNameField = new JTextField();
        fieldsPanel.add(productNameField);
        
        // Row 2
        fieldsPanel.add(new JLabel("Category:"));
        categoryCombo = new JComboBox<>();
        categoryCombo.addItem("General"); // Default category
        fieldsPanel.add(categoryCombo);
        
        fieldsPanel.add(new JLabel("Unit Measure:"));
        unitMeasureCombo = new JComboBox<>(new String[]{"PCS", "KG", "LTR", "MTR", "BOX", "BAG"});
        fieldsPanel.add(unitMeasureCombo);
        
        // Row 3
        fieldsPanel.add(new JLabel("Cost Price:"));
        purchaseRateField = new JTextField("0.00");
        fieldsPanel.add(purchaseRateField);
        
        fieldsPanel.add(new JLabel("Unit Price (Sales):"));
        salesRateField = new JTextField("0.00");
        fieldsPanel.add(salesRateField);
        
        // Row 4
        fieldsPanel.add(new JLabel("Opening Stock:"));
        openingStockField = new JTextField("0");
        fieldsPanel.add(openingStockField);
        
        // Empty cells for alignment
        fieldsPanel.add(new JLabel(""));
        fieldsPanel.add(new JLabel(""));
        
        // Row 5 - Description (span 2 columns)
        fieldsPanel.add(new JLabel("Description:"));
        descriptionArea = new JTextArea(3, 20);
        JScrollPane descScrollPane = new JScrollPane(descriptionArea);
        fieldsPanel.add(descScrollPane);
        
        // Empty cells for alignment
        fieldsPanel.add(new JLabel(""));
        fieldsPanel.add(new JLabel(""));
        
        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton saveButton = new JButton("Save Product");
        JButton clearButton = new JButton("Clear Form");
        JButton refreshButton = new JButton("Refresh List");
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);

        
        saveButton.addActionListener(e -> saveProduct());
        clearButton.addActionListener(e -> clearForm());
        refreshButton.addActionListener(e -> loadProducts());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(refreshButton);
        
        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        return formPanel;
    }
    
    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Existing Products"));
        
        // Create table model
        String[] columns = {"Product ID", "Product Code", "Product Name", "Category", 
                           "Cost Price", "Unit Price", "Opening Stock", "Current Stock", "Description"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table non-editable
            }
        };
        
        productTable = new JTable(tableModel);
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        // Add table actions
        JPanel tableButtonPanel = new JPanel(new FlowLayout());
        JButton deleteButton = new JButton("Delete Selected");
        JButton editButton = new JButton("Edit Selected");
        
        deleteButton.addActionListener(e -> deleteSelectedProduct());
        editButton.addActionListener(e -> editSelectedProduct());
        
        tableButtonPanel.add(editButton);
        tableButtonPanel.add(deleteButton);
        
        JScrollPane scrollPane = new JScrollPane(productTable);
        productTable.setFillsViewportHeight(true);
        
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(tableButtonPanel, BorderLayout.SOUTH);
        
        return tablePanel;
    }
    
    private void loadCategories() {
        try {
            categoryCombo.removeAllItems();
            String sql = "SELECT cat_code, cat_name FROM categories WHERE comp_code = ? ORDER BY cat_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();
            
            categoryCombo.addItem("General"); // Default category
            
            while (rs.next()) {
                // Store as "CODE - NAME" for display
                categoryCombo.addItem(rs.getString("CAT_CODE") + " - " + rs.getString("CAT_NAME"));
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            System.err.println("Error loading categories: " + ex.getMessage());
        }
    }
    
    private void loadProducts() {
        try {
            tableModel.setRowCount(0); // Clear existing data
            
            // FIXED: Use actual database column names including opening_stock and current_stock
            String sql = "SELECT product_id, prod_code, prod_name, cat_code, " +
                        "cost_price, unit_price, opening_stock, current_stock, prod_description " +
                        "FROM products WHERE comp_code = ? ORDER BY prod_name";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("PRODUCT_ID"));
                row.add(rs.getString("PROD_CODE"));
                row.add(rs.getString("PROD_NAME"));
                row.add(rs.getString("CAT_CODE"));
                row.add(rs.getDouble("COST_PRICE"));
                row.add(rs.getDouble("UNIT_PRICE"));
                row.add(rs.getDouble("OPENING_STOCK"));
                row.add(rs.getDouble("CURRENT_STOCK"));
                row.add(rs.getString("PROD_DESCRIPTION"));
                
                tableModel.addRow(row);
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading products: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void saveProduct() {
        // Validate required fields
        if (productCodeField.getText().trim().isEmpty() || productNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in required fields (Code and Name).");
            return;
        }
        
        try {
            // Check if product code already exists for this company
            String checkSql = "SELECT COUNT(*) FROM products WHERE prod_code = ? AND comp_code = ?";
            PreparedStatement checkStmt = connection.prepareStatement(checkSql);
            checkStmt.setString(1, productCodeField.getText().trim());
            checkStmt.setString(2, currentCompanyCode);
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            int count = rs.getInt(1);
            rs.close();
            checkStmt.close();
            
            if (count > 0) {
                JOptionPane.showMessageDialog(this, "Product code already exists in this company! Use a different code.");
                return;
            }
            
            // Extract category code from combo box selection
            String selectedCategory = categoryCombo.getSelectedItem().toString();
            String catCode = selectedCategory.equals("General") ? "GEN" : selectedCategory.split(" - ")[0];
            
            // FIXED: Use actual database column names, save opening_stock and set current_stock = opening_stock
            String sql = "INSERT INTO products (product_id, prod_code, prod_name, cat_code, " +
                        "cost_price, unit_price, opening_stock, current_stock, prod_description, comp_code, is_active) " +
                        "VALUES (seq_products.NEXTVAL, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'Y')";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, productCodeField.getText().trim());
            stmt.setString(2, productNameField.getText().trim());
            stmt.setString(3, catCode);
            stmt.setDouble(4, Double.parseDouble(purchaseRateField.getText().trim()));
            stmt.setDouble(5, Double.parseDouble(salesRateField.getText().trim()));
            double openingStock = Double.parseDouble(openingStockField.getText().trim());
            stmt.setDouble(6, openingStock);
            stmt.setDouble(7, openingStock); // Set current_stock = opening_stock initially
            stmt.setString(8, descriptionArea.getText().trim());
            stmt.setString(9, currentCompanyCode);
            
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "Product saved successfully!");
                clearForm();
                loadProducts(); // Refresh the table
            }
            
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            ex.printStackTrace();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric values for rates and quantity.");
        }
    }
    
    private void deleteSelectedProduct() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a product to delete.");
            return;
        }
        
        int productId = (Integer) tableModel.getValueAt(selectedRow, 0);
        String productName = (String) tableModel.getValueAt(selectedRow, 2);
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete product:\n" + productName + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                String sql = "DELETE FROM products WHERE product_id = ?";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, productId);
                
                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Product deleted successfully!");
                    loadProducts(); // Refresh the table
                }
                
                stmt.close();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting product: " + ex.getMessage());
            }
        }
    }
    
    private void editSelectedProduct() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a product to edit.");
            return;
        }
        
        String productName = (String) tableModel.getValueAt(selectedRow, 2);
        JOptionPane.showMessageDialog(this, 
            "Edit functionality for: " + productName + "\n\n" +
            "To edit: Delete and recreate with same code,\n" +
            "or implement full edit form (advanced feature).",
            "Edit Product", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void clearForm() {
        productCodeField.setText("");
        productNameField.setText("");
        purchaseRateField.setText("0.00");
        salesRateField.setText("0.00");
        openingStockField.setText("0");
        descriptionArea.setText("");
        productCodeField.requestFocus();
    }
}