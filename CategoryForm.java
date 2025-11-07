import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class CategoryForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private JTextField catCodeField, catNameField, descField;
    private JCheckBox activeCheckBox;
    private JTable categoryTable;
    private DefaultTableModel tableModel;
    
    public CategoryForm(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Category Management - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
        loadCategories();
    }
    
    private void initializeForm() {
        setSize(800, 600);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setDividerLocation(200);
        
        // Form panel
        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        formPanel.add(new JLabel("Category Code*:"));
        catCodeField = new JTextField();
        formPanel.add(catCodeField);
        
        formPanel.add(new JLabel("Category Name*:"));
        catNameField = new JTextField();
        formPanel.add(catNameField);
        
        formPanel.add(new JLabel("Description:"));
        descField = new JTextField();
        formPanel.add(descField);
        
        formPanel.add(new JLabel("Status:"));
        activeCheckBox = new JCheckBox("Active", true);
        formPanel.add(activeCheckBox);
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton saveButton = new JButton("Save Category");
        JButton clearButton = new JButton("Clear");
        
        saveButton.addActionListener(e -> saveCategory());
        clearButton.addActionListener(e -> clearForm());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);

        
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        // Table panel
        String[] columns = {"ID", "Code", "Name", "Description", "Status", "Created Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table non-editable
            }
        };
        
        categoryTable = new JTable(tableModel);
        JScrollPane tableScroll = new JScrollPane(categoryTable);
        
        splitPane.setTopComponent(topPanel);
        splitPane.setBottomComponent(tableScroll);
        
        add(splitPane, BorderLayout.CENTER);
    }
    
    private void loadCategories() {
        try {
            tableModel.setRowCount(0); // Clear existing data
            
            // FIXED: Use correct column names from database
            String sql = "SELECT category_id, cat_code, cat_name, cat_description, is_active, created_date " +
                        "FROM categories WHERE comp_code = ? ORDER BY cat_name";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("CATEGORY_ID"));
                row.add(rs.getString("CAT_CODE"));
                row.add(rs.getString("CAT_NAME"));  // FIXED: Was CATEGORY_NAME
                row.add(rs.getString("CAT_DESCRIPTION"));
                row.add(rs.getString("IS_ACTIVE"));
                row.add(rs.getDate("CREATED_DATE"));
                
                tableModel.addRow(row);
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading categories: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void saveCategory() {
        // Validate required fields
        if (catCodeField.getText().trim().isEmpty() || catNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in required fields (Code and Name).");
            return;
        }
        
        try {
            // Check if category code already exists for this company
            String checkSql = "SELECT COUNT(*) FROM categories WHERE cat_code = ? AND comp_code = ?";
            PreparedStatement checkStmt = connection.prepareStatement(checkSql);
            checkStmt.setString(1, catCodeField.getText().trim());
            checkStmt.setString(2, currentCompanyCode);
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            int count = rs.getInt(1);
            rs.close();
            checkStmt.close();
            
            if (count > 0) {
                JOptionPane.showMessageDialog(this, "Category code already exists in this company! Use a different code.");
                return;
            }
            
            // Insert new category with correct column names
            String sql = "INSERT INTO categories (category_id, cat_code, cat_name, cat_description, comp_code, is_active, created_date) " +
                        "VALUES (seq_categories.NEXTVAL, ?, ?, ?, ?, ?, SYSDATE)";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, catCodeField.getText().trim());
            stmt.setString(2, catNameField.getText().trim());
            stmt.setString(3, descField.getText().trim());  // FIXED: Correct field reference
            stmt.setString(4, currentCompanyCode);
            stmt.setString(5, activeCheckBox.isSelected() ? "Y" : "N");
            
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "Category saved successfully!");
                clearForm();
                loadCategories(); // Refresh the table
            }
            
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void clearForm() {
        catCodeField.setText("");
        catNameField.setText("");
        descField.setText("");
        activeCheckBox.setSelected(true);
        catCodeField.requestFocus();
    }
}