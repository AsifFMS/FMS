import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class CustomerForm extends JDialog {
    private Connection connection;
    private JTextField custCodeField, custNameField, addressField, cityField;
    private JTextField routeField, mobileField, phoneField, emailField;
    private JTextField gstinField, creditLimitField, taxPercentageField;
    private JCheckBox activeCheckBox, creditLimitCheckBox;
    private JComboBox<String> companyComboBox;
    private JTable customerTable;
    private DefaultTableModel tableModel;
    private PermissionManager permissionManager;
    private String currentUsername;
    private String currentCompanyCode;
    private String currentCompanyName;
    private JButton saveButton, deleteButton, editButton;

    public CustomerForm(JFrame parent, Connection conn, String username, String companyCode, String companyName) {
        super(parent, "Customer Management - " + companyName, true);
        this.connection = conn;
        this.permissionManager = new PermissionManager(connection);
        this.currentUsername = username;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
        loadCustomers();
        applyPermissions();
    }
    
    private void initializeForm() {
        setSize(1200, 800);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        
        // Create main panel with split
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setDividerLocation(350);
        splitPane.setResizeWeight(0.5);
        
        // Top panel - Form
        JPanel formPanel = createFormPanel();
        
        // Bottom panel - Table
        JPanel tablePanel = createTablePanel();
        
        splitPane.setTopComponent(formPanel);
        splitPane.setBottomComponent(tablePanel);
        
        add(splitPane, BorderLayout.CENTER);
        
        // Add user info label
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        infoPanel.add(new JLabel("User: " + currentUsername));
        add(infoPanel, BorderLayout.NORTH);
    }
    
    private void applyPermissions() {
        boolean canManageCustomers = false;
        boolean canDeleteCustomers = false;
        
        try {
            canManageCustomers = permissionManager.hasPermission(currentUsername, "can_manage_customers");
            canDeleteCustomers = permissionManager.hasPermission(currentUsername, "can_delete_customers");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "❌ Error checking permissions: " + ex.getMessage() + 
                "\nDefaulting to read-only mode.");
            setReadOnlyMode();
            return;
        }
        
        // Apply permissions to form controls
        saveButton.setEnabled(canManageCustomers);
        deleteButton.setEnabled(canDeleteCustomers);
        editButton.setEnabled(canManageCustomers);
        
        // Apply permissions to form fields
        custCodeField.setEnabled(canManageCustomers);
        custNameField.setEnabled(canManageCustomers);
        companyComboBox.setEnabled(canManageCustomers);
        addressField.setEnabled(canManageCustomers);
        cityField.setEnabled(canManageCustomers);
        routeField.setEnabled(canManageCustomers);
        mobileField.setEnabled(canManageCustomers);
        phoneField.setEnabled(canManageCustomers);
        emailField.setEnabled(canManageCustomers);
        gstinField.setEnabled(canManageCustomers);
        taxPercentageField.setEnabled(canManageCustomers);
        creditLimitCheckBox.setEnabled(canManageCustomers);
        creditLimitField.setEnabled(canManageCustomers && creditLimitCheckBox.isSelected());
        activeCheckBox.setEnabled(canManageCustomers);
        
        // Update UI to show permission status
        updatePermissionStatus(canManageCustomers, canDeleteCustomers);
    }
    
    private void updatePermissionStatus(boolean canManage, boolean canDelete) {
        String permissionStatus = "Permissions: ";
        
        if (canManage && canDelete) {
            permissionStatus += "Full Access";
            setTitle("Customer Management - Full Access - User: " + currentUsername);
        } else if (canManage) {
            permissionStatus += "Manage Only (No Delete)";
            setTitle("Customer Management - Manage Only - User: " + currentUsername);
        } else if (canDelete) {
            permissionStatus += "Delete Only (No Manage)";
            setTitle("Customer Management - Delete Only - User: " + currentUsername);
        } else {
            permissionStatus += "View Only";
            setTitle("Customer Management - View Only - User: " + currentUsername);
        }
        
        // Add permission status to the form
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusPanel.add(new JLabel(permissionStatus));
        
        // Replace or add status panel to the form
        Container contentPane = getContentPane();
        if (contentPane.getLayout() instanceof BorderLayout) {
            contentPane.add(statusPanel, BorderLayout.SOUTH);
        }
    }
    
    private void setReadOnlyMode() {
        saveButton.setEnabled(false);
        deleteButton.setEnabled(false);
        editButton.setEnabled(false);

        custCodeField.setEnabled(false);
        custNameField.setEnabled(false);
        companyComboBox.setEnabled(false);
        addressField.setEnabled(false);
        cityField.setEnabled(false);
        routeField.setEnabled(false);
        mobileField.setEnabled(false);
        phoneField.setEnabled(false);
        emailField.setEnabled(false);
        gstinField.setEnabled(false);
        taxPercentageField.setEnabled(false);
        creditLimitCheckBox.setEnabled(false);
        creditLimitField.setEnabled(false);
        activeCheckBox.setEnabled(false);

        setTitle("Customer Management - Read Only - User: " + currentUsername);
    }
    
    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new BorderLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Add/Edit Customer"));

        JPanel fieldsPanel = new JPanel(new GridLayout(7, 4, 10, 10));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Row 1
        fieldsPanel.add(new JLabel("Customer Code*:"));
        custCodeField = new JTextField();
        fieldsPanel.add(custCodeField);

        fieldsPanel.add(new JLabel("Customer Name*:"));
        custNameField = new JTextField();
        fieldsPanel.add(custNameField);

        // Row 2 - Company
        fieldsPanel.add(new JLabel("Company*:"));
        companyComboBox = new JComboBox<>();
        loadCompanies();
        fieldsPanel.add(companyComboBox);

        fieldsPanel.add(new JLabel("Address:"));
        addressField = new JTextField();
        fieldsPanel.add(addressField);

        // Row 3
        fieldsPanel.add(new JLabel("City:"));
        cityField = new JTextField();
        fieldsPanel.add(cityField);

        fieldsPanel.add(new JLabel("Route:"));
        routeField = new JTextField();
        fieldsPanel.add(routeField);

        // Row 4
        fieldsPanel.add(new JLabel("Mobile:"));
        mobileField = new JTextField();
        fieldsPanel.add(mobileField);

        fieldsPanel.add(new JLabel("Phone:"));
        phoneField = new JTextField();
        fieldsPanel.add(phoneField);

        // Row 5
        fieldsPanel.add(new JLabel("Email:"));
        emailField = new JTextField();
        fieldsPanel.add(emailField);

        fieldsPanel.add(new JLabel("GSTIN:"));
        gstinField = new JTextField();
        fieldsPanel.add(gstinField);

        // Row 6
        fieldsPanel.add(new JLabel("Tax %:"));
        taxPercentageField = new JTextField("0");
        fieldsPanel.add(taxPercentageField);

        // Row 7
        fieldsPanel.add(new JLabel("Credit Limit:"));
        JPanel creditLimitPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        creditLimitCheckBox = new JCheckBox("Enable");
        creditLimitField = new JTextField("0", 10);
        creditLimitField.setEnabled(false);
        
        creditLimitCheckBox.addActionListener(e -> {
            boolean hasPermission = permissionManager.hasPermission(currentUsername, "can_manage_customers");
            
            if (hasPermission) {
                creditLimitField.setEnabled(creditLimitCheckBox.isSelected());
                if (!creditLimitCheckBox.isSelected()) {
                    creditLimitField.setText("0");
                }
            }
        });
        
        creditLimitPanel.add(creditLimitCheckBox);
        creditLimitPanel.add(creditLimitField);
        fieldsPanel.add(creditLimitPanel);
        
        fieldsPanel.add(new JLabel("Status:"));
        activeCheckBox = new JCheckBox("Active", true);
        fieldsPanel.add(activeCheckBox);
        
        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        saveButton = new JButton("Save Customer");
        JButton clearButton = new JButton("Clear Form");
        JButton refreshButton = new JButton("Refresh List");
        JButton closeButton = new JButton("Close");

        saveButton.addActionListener(e -> saveCustomer());
        clearButton.addActionListener(e -> clearForm());
        refreshButton.addActionListener(e -> loadCustomers());
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(closeButton);
        
        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        return formPanel;
    }
    
    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Existing Customers"));

        // Create table model
        String[] columns = {"ID", "Code", "Name", "Company", "Mobile", "City", "Route",
                           "Credit Limit", "Tax %", "Status", "Created Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                switch (columnIndex) {
                    case 0: return Integer.class; // ID
                    case 7: return Double.class; // Credit Limit
                    case 8: return Double.class; // Tax %
                    default: return String.class;
                }
            }
        };
        
        customerTable = new JTable(tableModel);
        customerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        customerTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                displaySelectedCustomer();
            }
        });
        
        // Set column widths
        customerTable.getColumnModel().getColumn(0).setPreferredWidth(50);  // ID
        customerTable.getColumnModel().getColumn(1).setPreferredWidth(80);  // Code
        customerTable.getColumnModel().getColumn(2).setPreferredWidth(150); // Name
        customerTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Company
        customerTable.getColumnModel().getColumn(4).setPreferredWidth(100); // Mobile
        customerTable.getColumnModel().getColumn(5).setPreferredWidth(100); // City
        customerTable.getColumnModel().getColumn(6).setPreferredWidth(80);  // Route
        customerTable.getColumnModel().getColumn(7).setPreferredWidth(80);  // Credit Limit
        customerTable.getColumnModel().getColumn(8).setPreferredWidth(60);  // Tax %
        customerTable.getColumnModel().getColumn(9).setPreferredWidth(60);  // Status
        
        // Add table actions
        JPanel tableButtonPanel = new JPanel(new FlowLayout());
        deleteButton = new JButton("Delete Selected");
        editButton = new JButton("Edit Selected");
        
        deleteButton.addActionListener(e -> deleteSelectedCustomer());
        editButton.addActionListener(e -> editSelectedCustomer());
        
        tableButtonPanel.add(editButton);
        tableButtonPanel.add(deleteButton);
        
        JScrollPane scrollPane = new JScrollPane(customerTable);
        customerTable.setFillsViewportHeight(true);
        
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(tableButtonPanel, BorderLayout.SOUTH);
        
        return tablePanel;
    }
    
    private void loadCompanies() {
        try {
            companyComboBox.removeAllItems();

            String sql = "SELECT comp_code, company_name FROM companies " +
                        "WHERE is_active = 'Y' ORDER BY company_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String compCode = rs.getString("comp_code");
                String compName = rs.getString("company_name");
                companyComboBox.addItem(compCode + " - " + compName);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading companies: " + ex.getMessage());
        }
    }

    private void loadCustomers() {
        try {
            tableModel.setRowCount(0); // Clear existing data

            String sql = "SELECT c.customer_id, c.cust_code, c.cust_name, c.comp_code, " +
                        "co.company_name, c.mobile, c.city, c.route, " +
                        "c.credit_limit, c.tax_percentage, c.is_active, c.created_date " +
                        "FROM customers c " +
                        "LEFT JOIN companies co ON c.comp_code = co.comp_code " +
                        "WHERE c.comp_code = ? " +
                        "ORDER BY c.cust_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("customer_id"));
                row.add(rs.getString("cust_code"));
                row.add(rs.getString("cust_name"));

                // Display company name (or "N/A" if null)
                String companyName = rs.getString("company_name");
                row.add(companyName != null ? companyName : "N/A");

                row.add(rs.getString("mobile"));
                row.add(rs.getString("city"));
                row.add(rs.getString("route"));
                row.add(rs.getDouble("credit_limit"));
                row.add(rs.getDouble("tax_percentage"));
                row.add(rs.getString("is_active").equals("Y") ? "Active" : "Inactive");
                row.add(rs.getDate("created_date"));

                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customers: " + ex.getMessage());
        }
    }
    
    private void displaySelectedCustomer() {
        int selectedRow = customerTable.getSelectedRow();
        if (selectedRow >= 0) {
            String customerName = (String) tableModel.getValueAt(selectedRow, 2);
            setTitle("Customer Management - Selected: " + customerName + " - User: " + currentUsername);
        }
    }
    
    private void deleteSelectedCustomer() {
        // Check delete permission
        boolean hasPermission = permissionManager.hasPermission(currentUsername, "can_delete_customers");
        
        if (!hasPermission) {
            JOptionPane.showMessageDialog(this, 
                "❌ Access Denied: You don't have permission to delete customers.",
                "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int selectedRow = customerTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "❌ Please select a customer to delete.");
            return;
        }
        
        int customerId = (Integer) tableModel.getValueAt(selectedRow, 0);
        String customerName = (String) tableModel.getValueAt(selectedRow, 2);
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete customer:\n" + customerName + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                String sql = "DELETE FROM customers WHERE customer_id = ?";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, customerId);
                
                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "✅ Customer deleted successfully!");
                    loadCustomers(); // Refresh the table
                    clearForm();
                }
                
                stmt.close();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ Error deleting customer: " + ex.getMessage());
            }
        }
    }
    
    private void editSelectedCustomer() {
        // Check manage permission
        boolean hasPermission = permissionManager.hasPermission(currentUsername, "can_manage_customers");
        
        if (!hasPermission) {
            JOptionPane.showMessageDialog(this, 
                "❌ Access Denied: You don't have permission to edit customers.",
                "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int selectedRow = customerTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "❌ Please select a customer to edit.");
            return;
        }
        
        // Load customer data into form
        try {
            int customerId = (Integer) tableModel.getValueAt(selectedRow, 0);
            String sql = "SELECT c.*, co.company_name FROM customers c " +
                        "LEFT JOIN companies co ON c.comp_code = co.comp_code " +
                        "WHERE c.customer_id = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                // Fill form with customer data
                custCodeField.setText(rs.getString("cust_code"));
                custNameField.setText(rs.getString("cust_name"));

                // Set company dropdown
                String compCode = rs.getString("comp_code");
                String compName = rs.getString("company_name");
                if (compCode != null && compName != null) {
                    String companyItem = compCode + " - " + compName;
                    companyComboBox.setSelectedItem(companyItem);
                }

                addressField.setText(rs.getString("address"));
                cityField.setText(rs.getString("city"));
                routeField.setText(rs.getString("route"));
                mobileField.setText(rs.getString("mobile"));
                phoneField.setText(rs.getString("phone"));
                emailField.setText(rs.getString("email"));
                gstinField.setText(rs.getString("gstin"));
                taxPercentageField.setText(String.valueOf(rs.getDouble("tax_percentage")));

                double creditLimit = rs.getDouble("credit_limit");
                if (creditLimit > 0) {
                    creditLimitCheckBox.setSelected(true);
                    creditLimitField.setEnabled(true);
                    creditLimitField.setText(String.valueOf(creditLimit));
                } else {
                    creditLimitCheckBox.setSelected(false);
                    creditLimitField.setEnabled(false);
                    creditLimitField.setText("0");
                }

                activeCheckBox.setSelected(rs.getString("is_active").equals("Y"));

                setTitle("Customer Management - Editing: " + rs.getString("cust_name") + " - User: " + currentUsername);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customer data: " + ex.getMessage());
        }
    }
    
    private void saveCustomer() {
        // Check manage permission
        boolean hasPermission = permissionManager.hasPermission(currentUsername, "can_manage_customers");

        if (!hasPermission) {
            JOptionPane.showMessageDialog(this,
                "Access Denied: You don't have permission to save customers.",
                "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate required fields
        if (custCodeField.getText().trim().isEmpty() || custNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in required fields (Code and Name).");
            return;
        }

        // Validate company selection
        if (companyComboBox.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Please select a company.");
            return;
        }
        
        try {
            // Check if customer code already exists (for new customers)
            String currentTitle = getTitle();
            boolean isEditing = currentTitle.contains("Editing");

            if (!isEditing) {
                // Check if customer code already exists and get details
                String checkSql = "SELECT cust_code, cust_name, comp_code FROM customers WHERE cust_code = ?";
                PreparedStatement checkStmt = connection.prepareStatement(checkSql);
                checkStmt.setString(1, custCodeField.getText().trim());
                ResultSet rs = checkStmt.executeQuery();

                if (rs.next()) {
                    // Customer exists - show details
                    String existingCode = rs.getString("cust_code");
                    String existingName = rs.getString("cust_name");
                    String existingCompany = rs.getString("comp_code");

                    String message = "❌ Customer code already exists!\n\n" +
                                   "Existing Customer Details:\n" +
                                   "  Code: " + existingCode + "\n" +
                                   "  Name: " + existingName + "\n" +
                                   "  Company: " + existingCompany + "\n\n" +
                                   "Please choose one of the following:\n" +
                                   "  • Use a DIFFERENT customer code for the new customer\n" +
                                   "  • Or EDIT the existing customer instead of creating a new one\n\n" +
                                   "Tip: View all existing codes using the customer list table.";

                    JOptionPane.showMessageDialog(this, message, "Duplicate Customer Code", JOptionPane.WARNING_MESSAGE);
                    rs.close();
                    checkStmt.close();
                    custCodeField.requestFocus();
                    custCodeField.selectAll();
                    return;
                }
                rs.close();
                checkStmt.close();
            }

            // Validate numeric fields
            String creditLimitText = creditLimitField.getText().trim();
            String taxPercentageText = taxPercentageField.getText().trim();

            // Set default values if empty
            if (creditLimitText.isEmpty()) {
                creditLimitText = "0";
            }
            if (taxPercentageText.isEmpty()) {
                taxPercentageText = "0";
            }

            // Parse and validate numeric values
            double creditLimit;
            double taxPercentage;

            try {
                creditLimit = Double.parseDouble(creditLimitText);
                if (creditLimit < 0) {
                    JOptionPane.showMessageDialog(this, "❌ Credit limit cannot be negative!");
                    creditLimitField.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "❌ Invalid credit limit! Please enter a valid number.");
                creditLimitField.requestFocus();
                return;
            }

            try {
                taxPercentage = Double.parseDouble(taxPercentageText);
                if (taxPercentage < 0 || taxPercentage > 100) {
                    JOptionPane.showMessageDialog(this, "❌ Tax percentage must be between 0 and 100!");
                    taxPercentageField.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "❌ Invalid tax percentage! Please enter a valid number.");
                taxPercentageField.requestFocus();
                return;
            }

            // Extract company code from combo box selection (format: "CODE - Name")
            String selectedCompany = (String) companyComboBox.getSelectedItem();
            String compCode = selectedCompany.split(" - ")[0];

            // Insert or update customer
            String sql;
            if (isEditing) {
                sql = "UPDATE customers SET cust_name=?, comp_code=?, address=?, city=?, route=?, " +
                      "mobile=?, phone=?, email=?, gstin=?, credit_limit=?, " +
                      "tax_percentage=?, is_active=? WHERE cust_code=?";
            } else {
                sql = "INSERT INTO customers (customer_id, cust_code, cust_name, comp_code, address, city, " +
                      "route, mobile, phone, email, gstin, credit_limit, tax_percentage, is_active) " +
                      "VALUES (seq_customers.NEXTVAL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            }

            PreparedStatement stmt = connection.prepareStatement(sql);

            if (isEditing) {
                stmt.setString(1, custNameField.getText().trim());
                stmt.setString(2, compCode);
                stmt.setString(3, addressField.getText().trim());
                stmt.setString(4, cityField.getText().trim());
                stmt.setString(5, routeField.getText().trim());
                stmt.setString(6, mobileField.getText().trim());
                stmt.setString(7, phoneField.getText().trim());
                stmt.setString(8, emailField.getText().trim());
                stmt.setString(9, gstinField.getText().trim());
                stmt.setDouble(10, creditLimit);
                stmt.setDouble(11, taxPercentage);
                stmt.setString(12, activeCheckBox.isSelected() ? "Y" : "N");
                stmt.setString(13, custCodeField.getText().trim());
            } else {
                stmt.setString(1, custCodeField.getText().trim());
                stmt.setString(2, custNameField.getText().trim());
                stmt.setString(3, compCode);
                stmt.setString(4, addressField.getText().trim());
                stmt.setString(5, cityField.getText().trim());
                stmt.setString(6, routeField.getText().trim());
                stmt.setString(7, mobileField.getText().trim());
                stmt.setString(8, phoneField.getText().trim());
                stmt.setString(9, emailField.getText().trim());
                stmt.setString(10, gstinField.getText().trim());
                stmt.setDouble(11, creditLimit);
                stmt.setDouble(12, taxPercentage);
                stmt.setString(13, activeCheckBox.isSelected() ? "Y" : "N");
            }
            
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "✅ Customer " + (isEditing ? "updated" : "saved") + " successfully!");
                clearForm();
                loadCustomers(); // Refresh the table
            }
            
            stmt.close();

        } catch (SQLException ex) {
            String errorMessage = "❌ Database error: " + ex.getMessage();

            // Provide more specific error messages
            if (ex.getErrorCode() == 1) {
                errorMessage = "❌ Customer code already exists! Please use a different code.";
            } else if (ex.getErrorCode() == 2291) {
                errorMessage = "❌ Invalid company selected. Please select a valid company.";
            } else if (ex.getErrorCode() == 904) {
                errorMessage = "❌ Database table or column missing. Please contact administrator.";
            } else if (ex.getMessage().contains("ORA-00942")) {
                errorMessage = "❌ Customer table does not exist. Please contact administrator.";
            } else if (ex.getMessage().contains("ORA-02289")) {
                errorMessage = "❌ Customer sequence does not exist. Please contact administrator.";
            }

            JOptionPane.showMessageDialog(this, errorMessage);
            ex.printStackTrace(); // Log full error for debugging
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "❌ Please enter valid numbers for credit limit and tax percentage!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "❌ Unexpected error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void clearForm() {
        custCodeField.setText("");
        custNameField.setText("");
        addressField.setText("");
        cityField.setText("");
        routeField.setText("");
        mobileField.setText("");
        phoneField.setText("");
        emailField.setText("");
        gstinField.setText("");
        taxPercentageField.setText("0");
        creditLimitCheckBox.setSelected(false);
        creditLimitField.setText("0");
        creditLimitField.setEnabled(false);
        activeCheckBox.setSelected(true);
        custCodeField.requestFocus();
        setTitle("Customer Management - User: " + currentUsername);
        
        // Re-apply permissions after clear
        applyPermissions();
    }
}