import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class CompanyForm extends JDialog {
    private Connection connection;
    private JTextField compCodeField, companyNameField, addressField, phoneField;
    private JTextField emailField, gstinField, cityField, stateField, pinCodeField;
    private JTable companyTable;
    private DefaultTableModel tableModel;

    public CompanyForm(JFrame parent, Connection conn) {
        super(parent, "Company Management", true);
        this.connection = conn;
        initializeForm();
        loadCompanies();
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
        formPanel.setBorder(BorderFactory.createTitledBorder("Add New Company"));
        
        JPanel fieldsPanel = new JPanel(new GridLayout(5, 4, 10, 10));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Row 1
        fieldsPanel.add(new JLabel("Company Code*:"));
        compCodeField = new JTextField();
        fieldsPanel.add(compCodeField);
        
        fieldsPanel.add(new JLabel("Company Name*:"));
        companyNameField = new JTextField();
        fieldsPanel.add(companyNameField);
        
        // Row 2
        fieldsPanel.add(new JLabel("Address:"));
        addressField = new JTextField();
        fieldsPanel.add(addressField);
        
        fieldsPanel.add(new JLabel("City:"));
        cityField = new JTextField();
        fieldsPanel.add(cityField);
        
        // Row 3
        fieldsPanel.add(new JLabel("State:"));
        stateField = new JTextField();
        fieldsPanel.add(stateField);
        
        fieldsPanel.add(new JLabel("PIN Code:"));
        pinCodeField = new JTextField();
        fieldsPanel.add(pinCodeField);
        
        // Row 4
        fieldsPanel.add(new JLabel("Phone:"));
        phoneField = new JTextField();
        fieldsPanel.add(phoneField);
        
        fieldsPanel.add(new JLabel("Email:"));
        emailField = new JTextField();
        fieldsPanel.add(emailField);
        
        // Row 5
        fieldsPanel.add(new JLabel("GSTIN:"));
        gstinField = new JTextField();
        fieldsPanel.add(gstinField);
        
        // Empty cells for alignment
        fieldsPanel.add(new JLabel(""));
        fieldsPanel.add(new JLabel(""));
        
        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton saveButton = new JButton("Save Company");
        JButton clearButton = new JButton("Clear Form");
        JButton refreshButton = new JButton("Refresh List");
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);
        
        saveButton.addActionListener(e -> saveCompany());
        clearButton.addActionListener(e -> clearForm());
        refreshButton.addActionListener(e -> loadCompanies());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(refreshButton);
        
        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        return formPanel;
    }
    
    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Existing Companies"));
        
        // Create table model
        String[] columns = {"Company ID", "Code", "Company Name", "Phone", "Email", "GSTIN", "City", "Created Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table non-editable
            }
        };
        
        companyTable = new JTable(tableModel);
        companyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        companyTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                displaySelectedCompany();
            }
        });
        
        // Add table actions
        JPanel tableButtonPanel = new JPanel(new FlowLayout());
        JButton deleteButton = new JButton("Delete Selected");
        JButton editButton = new JButton("Edit Selected");
        
        deleteButton.addActionListener(e -> deleteSelectedCompany());
        editButton.addActionListener(e -> editSelectedCompany());
        
        tableButtonPanel.add(editButton);
        tableButtonPanel.add(deleteButton);
        
        JScrollPane scrollPane = new JScrollPane(companyTable);
        companyTable.setFillsViewportHeight(true);
        
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(tableButtonPanel, BorderLayout.SOUTH);
        
        return tablePanel;
    }
    
    private void loadCompanies() {
        try {
            tableModel.setRowCount(0); // Clear existing data
            
            // FIXED: All UPPERCASE column names for Oracle
            String sql = "SELECT company_id, comp_code, company_name, phone, email, " +
                        "gstin, city, created_date FROM companies ORDER BY company_id";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                // UPPERCASE column names match Oracle default
                row.add(rs.getInt("COMPANY_ID"));
                row.add(rs.getString("COMP_CODE"));
                row.add(rs.getString("COMPANY_NAME"));
                row.add(rs.getString("PHONE"));
                row.add(rs.getString("EMAIL"));
                row.add(rs.getString("GSTIN"));
                row.add(rs.getString("CITY"));
                row.add(rs.getDate("CREATED_DATE"));
                
                tableModel.addRow(row);
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading companies: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void displaySelectedCompany() {
        int selectedRow = companyTable.getSelectedRow();
        if (selectedRow >= 0) {
            String companyName = (String) tableModel.getValueAt(selectedRow, 2);
            setTitle("Company Management - Selected: " + companyName);
        }
    }
    
    private void deleteSelectedCompany() {
        int selectedRow = companyTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a company to delete.");
            return;
        }
        
        int companyId = (Integer) tableModel.getValueAt(selectedRow, 0);
        String companyName = (String) tableModel.getValueAt(selectedRow, 2);
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete company:\n" + companyName + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                String sql = "DELETE FROM companies WHERE company_id = ?";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, companyId);
                
                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Company deleted successfully!");
                    loadCompanies(); // Refresh the table
                }
                
                stmt.close();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting company: " + ex.getMessage());
            }
        }
    }
    
    private void editSelectedCompany() {
        int selectedRow = companyTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a company to edit.");
            return;
        }
        
        String companyName = (String) tableModel.getValueAt(selectedRow, 2);
        JOptionPane.showMessageDialog(this, 
            "Edit functionality for: " + companyName + "\n\n" +
            "To edit: Delete and recreate with same code,\n" +
            "or implement full edit form (advanced feature).",
            "Edit Company", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void saveCompany() {
        // Validate required fields
        if (compCodeField.getText().trim().isEmpty() || companyNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in required fields (Code and Name).");
            return;
        }
        
        try {
            // Check if company code already exists - use UPPERCASE
            String checkSql = "SELECT COUNT(*) FROM companies WHERE comp_code = ?";
            PreparedStatement checkStmt = connection.prepareStatement(checkSql);
            checkStmt.setString(1, compCodeField.getText().trim());
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            int count = rs.getInt(1);
            rs.close();
            checkStmt.close();
            
            if (count > 0) {
                JOptionPane.showMessageDialog(this, "Company code already exists! Use a different code.");
                return;
            }
            
            // Insert new company - use UPPERCASE column names
            String sql = "INSERT INTO companies (company_id, comp_code, company_name, address, " +
                        "city, state, pin_code, phone, email, gstin) " +
                        "VALUES (seq_companies.NEXTVAL, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, compCodeField.getText().trim());
            stmt.setString(2, companyNameField.getText().trim());
            stmt.setString(3, addressField.getText().trim());
            stmt.setString(4, cityField.getText().trim());
            stmt.setString(5, stateField.getText().trim());
            stmt.setString(6, pinCodeField.getText().trim());
            stmt.setString(7, phoneField.getText().trim());
            stmt.setString(8, emailField.getText().trim());
            stmt.setString(9, gstinField.getText().trim());
            
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "Company saved successfully!");
                clearForm();
                loadCompanies(); // Refresh the table
            }
            
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void clearForm() {
        compCodeField.setText("");
        companyNameField.setText("");
        addressField.setText("");
        cityField.setText("");
        stateField.setText("");
        pinCodeField.setText("");
        phoneField.setText("");
        emailField.setText("");
        gstinField.setText("");
        compCodeField.requestFocus();
    }
}