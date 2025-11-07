import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Vector;

public class UserManagementForm extends JDialog {
    private Connection connection;
    private String currentUsername;
    private String currentCompanyName;
    private String currentCompanyCode;

    
    // Form fields
    private JTextField usernameField, fullNameField, passwordField, confirmPasswordField;
    private JComboBox<String> userTypeCombo;
    private JCheckBox activeCheckBox;

    // Form access checkboxes
    private JCheckBox salesInvoiceCheck, salesReturnCheck, purchaseInvoiceCheck;
    private JCheckBox cashReceiptsCheck, supplierPaymentCheck, supplierLedgerCheck;
    private JCheckBox customerCheck, supplierCheck, productCheck, categoryCheck;
    private JCheckBox expenseHeadCheck, expenseCheck, openingCashBalanceCheck, loanEntryCheck;
    private JCheckBox companyCheck, userManagementCheck, salesReportCheck;
    
    // Users table
    private JTable usersTable;
    private DefaultTableModel tableModel;
    
    // Buttons
    private JButton saveButton, clearButton, deleteButton, refreshButton;
    
     public UserManagementForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "UserManagement - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;

        initializeForm();
        loadUsers();
    }
    
    private void initializeForm() {
        setSize(1200, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        
        // Main panel with form and table
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(500);
        splitPane.setResizeWeight(0.5);
        
        // Left panel - User form
        JPanel formPanel = createFormPanel();
        
        // Right panel - Users table
        JPanel tablePanel = createTablePanel();
        
        splitPane.setLeftComponent(formPanel);
        splitPane.setRightComponent(tablePanel);
        
        add(splitPane, BorderLayout.CENTER);
        
        // Check if current user has permission to manage users
        checkUserPermissions();
    }
    
    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new BorderLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("User Details"));
        
        JPanel fieldsPanel = new JPanel(new GridLayout(0, 2, 10, 10));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Basic information
        fieldsPanel.add(new JLabel("Username*:"));
        usernameField = new JTextField();
        fieldsPanel.add(usernameField);
        
        fieldsPanel.add(new JLabel("Full Name*:"));
        fullNameField = new JTextField();
        fieldsPanel.add(fullNameField);
        
        fieldsPanel.add(new JLabel("Password*:"));
        passwordField = new JPasswordField();
        fieldsPanel.add(passwordField);
        
        fieldsPanel.add(new JLabel("Confirm Password*:"));
        confirmPasswordField = new JPasswordField();
        fieldsPanel.add(confirmPasswordField);
        
        fieldsPanel.add(new JLabel("User Type*:"));
        userTypeCombo = new JComboBox<>(new String[]{"USER", "ADMIN"});
        userTypeCombo.addActionListener(e -> updatePrivilegesBasedOnType());
        fieldsPanel.add(userTypeCombo);
        
        fieldsPanel.add(new JLabel("Status:"));
        activeCheckBox = new JCheckBox("Active", true);
        fieldsPanel.add(activeCheckBox);
        
        // Privileges section
        JPanel privilegesPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        privilegesPanel.setBorder(BorderFactory.createTitledBorder("Form Access Privileges"));

        // Sales Forms
        JPanel salesFormsPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        salesFormsPanel.setBorder(BorderFactory.createTitledBorder("Sales Forms"));
        salesInvoiceCheck = new JCheckBox("Sales Invoice");
        salesReturnCheck = new JCheckBox("Sales Return");
        salesReportCheck = new JCheckBox("Sales Report");
        salesFormsPanel.add(salesInvoiceCheck);
        salesFormsPanel.add(salesReturnCheck);
        salesFormsPanel.add(salesReportCheck);
        salesFormsPanel.add(new JLabel("")); // Placeholder

        // Purchase Forms
        JPanel purchaseFormsPanel = new JPanel(new GridLayout(1, 2, 5, 5));
        purchaseFormsPanel.setBorder(BorderFactory.createTitledBorder("Purchase Forms"));
        purchaseInvoiceCheck = new JCheckBox("Purchase Invoice");
        purchaseFormsPanel.add(purchaseInvoiceCheck);
        purchaseFormsPanel.add(new JLabel("")); // Placeholder

        // Cash & Payment Forms
        JPanel cashFormsPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        cashFormsPanel.setBorder(BorderFactory.createTitledBorder("Cash & Payment Forms"));
        cashReceiptsCheck = new JCheckBox("Cash Receipts");
        supplierPaymentCheck = new JCheckBox("Supplier Payment");
        supplierLedgerCheck = new JCheckBox("Supplier Ledger");
        openingCashBalanceCheck = new JCheckBox("Opening Cash Balance");
        cashFormsPanel.add(cashReceiptsCheck);
        cashFormsPanel.add(supplierPaymentCheck);
        cashFormsPanel.add(supplierLedgerCheck);
        cashFormsPanel.add(openingCashBalanceCheck);

        // Master Data Forms
        JPanel masterFormsPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        masterFormsPanel.setBorder(BorderFactory.createTitledBorder("Master Data Forms"));
        customerCheck = new JCheckBox("Customer");
        supplierCheck = new JCheckBox("Supplier");
        productCheck = new JCheckBox("Product");
        categoryCheck = new JCheckBox("Category");
        masterFormsPanel.add(customerCheck);
        masterFormsPanel.add(supplierCheck);
        masterFormsPanel.add(productCheck);
        masterFormsPanel.add(categoryCheck);

        // Expense & Loan Forms
        JPanel expenseFormsPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        expenseFormsPanel.setBorder(BorderFactory.createTitledBorder("Expense & Loan Forms"));
        expenseHeadCheck = new JCheckBox("Expense Head");
        expenseCheck = new JCheckBox("Expense");
        loanEntryCheck = new JCheckBox("Loan Entry");
        expenseFormsPanel.add(expenseHeadCheck);
        expenseFormsPanel.add(expenseCheck);
        expenseFormsPanel.add(loanEntryCheck);
        expenseFormsPanel.add(new JLabel("")); // Placeholder

        // System Forms
        JPanel systemFormsPanel = new JPanel(new GridLayout(1, 2, 5, 5));
        systemFormsPanel.setBorder(BorderFactory.createTitledBorder("System Forms"));
        companyCheck = new JCheckBox("Company");
        userManagementCheck = new JCheckBox("User Management");
        systemFormsPanel.add(companyCheck);
        systemFormsPanel.add(userManagementCheck);

        privilegesPanel.add(salesFormsPanel);
        privilegesPanel.add(purchaseFormsPanel);
        privilegesPanel.add(cashFormsPanel);
        privilegesPanel.add(masterFormsPanel);
        privilegesPanel.add(expenseFormsPanel);
        privilegesPanel.add(systemFormsPanel);
        
        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        saveButton = new JButton("Save User");
        clearButton = new JButton("Clear Form");
        deleteButton = new JButton("Delete User");
        refreshButton = new JButton("Refresh List");
        
        saveButton.addActionListener(e -> saveUser());
        clearButton.addActionListener(e -> clearForm());
        deleteButton.addActionListener(e -> deleteUser());
        refreshButton.addActionListener(e -> loadUsers());
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);
        
        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);
        
        // Add all panels to form
        JPanel mainFormPanel = new JPanel(new BorderLayout());
        mainFormPanel.add(fieldsPanel, BorderLayout.NORTH);
        mainFormPanel.add(privilegesPanel, BorderLayout.CENTER);
        mainFormPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        formPanel.add(mainFormPanel, BorderLayout.CENTER);
        
        return formPanel;
    }
    
    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("System Users"));
        
        // Create table model
        String[] columns = {"ID", "Username", "Full Name", "User Type", "Status", "Created Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        usersTable = new JTable(tableModel);
        usersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        usersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                displaySelectedUser();
            }
        });
        
        // Set column widths
        usersTable.getColumnModel().getColumn(0).setPreferredWidth(50);  // ID
        usersTable.getColumnModel().getColumn(1).setPreferredWidth(100); // Username
        usersTable.getColumnModel().getColumn(2).setPreferredWidth(150); // Full Name
        usersTable.getColumnModel().getColumn(3).setPreferredWidth(80);  // User Type
        usersTable.getColumnModel().getColumn(4).setPreferredWidth(60);  // Status
        usersTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Created Date
        
        JScrollPane scrollPane = new JScrollPane(usersTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        
        return tablePanel;
    }
    
    private void checkUserPermissions() {
        try {
            // First check if user is ADMIN - ADMINs have access to everything
            String userTypeSql = "SELECT user_type FROM users WHERE username = ?";
            PreparedStatement userTypeStmt = connection.prepareStatement(userTypeSql);
            userTypeStmt.setString(1, currentUsername);
            ResultSet userTypeRs = userTypeStmt.executeQuery();

            if (userTypeRs.next()) {
                String userType = userTypeRs.getString("user_type");
                userTypeRs.close();
                userTypeStmt.close();

                // If ADMIN, grant access without checking permissions
                if ("ADMIN".equals(userType)) {
                    return;
                }
            } else {
                // User not found in database
                userTypeRs.close();
                userTypeStmt.close();
                JOptionPane.showMessageDialog(this,
                    "❌ Error: User not found in database!\n\n" +
                    "Please contact your system administrator.",
                    "Authentication Error", JOptionPane.ERROR_MESSAGE);
                dispose();
                return;
            }

            // For non-ADMIN users, check specific permission
            String permSql = "SELECT COUNT(*) FROM user_permissions WHERE username = ? AND permission_code = 'access_user_management' AND granted = 'Y'";
            PreparedStatement permStmt = connection.prepareStatement(permSql);
            permStmt.setString(1, currentUsername);
            ResultSet permRs = permStmt.executeQuery();
            permRs.next();
            int count = permRs.getInt(1);
            permRs.close();
            permStmt.close();

            if (count == 0) {
                JOptionPane.showMessageDialog(this,
                    "❌ Access Denied!\n\n" +
                    "You don't have permission to manage users.\n" +
                    "Please contact your system administrator.",
                    "Permission Denied", JOptionPane.WARNING_MESSAGE);
                dispose();
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "❌ Error checking permissions: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
            dispose();
        }
    }
    
    private void updatePrivilegesBasedOnType() {
        String userType = (String) userTypeCombo.getSelectedItem();
        boolean isAdmin = "ADMIN".equals(userType);

        if (isAdmin) {
            // Admin gets all privileges
            salesInvoiceCheck.setSelected(true);
            salesReturnCheck.setSelected(true);
            purchaseInvoiceCheck.setSelected(true);
            cashReceiptsCheck.setSelected(true);
            supplierPaymentCheck.setSelected(true);
            supplierLedgerCheck.setSelected(true);
            customerCheck.setSelected(true);
            supplierCheck.setSelected(true);
            productCheck.setSelected(true);
            categoryCheck.setSelected(true);
            expenseHeadCheck.setSelected(true);
            expenseCheck.setSelected(true);
            openingCashBalanceCheck.setSelected(true);
            loanEntryCheck.setSelected(true);
            companyCheck.setSelected(true);
            userManagementCheck.setSelected(true);
            salesReportCheck.setSelected(true);

            // Disable checkboxes for admin (all privileges are enabled)
            setPrivilegesEnabled(false);
        } else {
            // User type - enable checkboxes for customization
            setPrivilegesEnabled(true);
            // Default privileges for regular users - ALL SET TO FALSE
            salesInvoiceCheck.setSelected(false);
            salesReturnCheck.setSelected(false);
            purchaseInvoiceCheck.setSelected(false);
            cashReceiptsCheck.setSelected(false);
            supplierPaymentCheck.setSelected(false);
            supplierLedgerCheck.setSelected(false);
            customerCheck.setSelected(false);
            supplierCheck.setSelected(false);
            productCheck.setSelected(false);
            categoryCheck.setSelected(false);
            expenseHeadCheck.setSelected(false);
            expenseCheck.setSelected(false);
            openingCashBalanceCheck.setSelected(false);
            loanEntryCheck.setSelected(false);
            companyCheck.setSelected(false);
            userManagementCheck.setSelected(false);
            salesReportCheck.setSelected(false);
        }
    }
    
    private void setPrivilegesEnabled(boolean enabled) {
        salesInvoiceCheck.setEnabled(enabled);
        salesReturnCheck.setEnabled(enabled);
        purchaseInvoiceCheck.setEnabled(enabled);
        cashReceiptsCheck.setEnabled(enabled);
        supplierPaymentCheck.setEnabled(enabled);
        supplierLedgerCheck.setEnabled(enabled);
        customerCheck.setEnabled(enabled);
        supplierCheck.setEnabled(enabled);
        productCheck.setEnabled(enabled);
        categoryCheck.setEnabled(enabled);
        expenseHeadCheck.setEnabled(enabled);
        expenseCheck.setEnabled(enabled);
        openingCashBalanceCheck.setEnabled(enabled);
        loanEntryCheck.setEnabled(enabled);
        companyCheck.setEnabled(enabled);
        userManagementCheck.setEnabled(enabled);
        salesReportCheck.setEnabled(enabled);
    }
    
    private void loadUsers() {
        try {
            tableModel.setRowCount(0); // Clear existing data
            
            String sql = "SELECT user_id, username, full_name, user_type, is_active, created_date " +
                        "FROM users ORDER BY user_type, username";
            
            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("user_id"));
                row.add(rs.getString("username"));
                row.add(rs.getString("full_name"));
                row.add(rs.getString("user_type"));
                row.add(rs.getString("is_active").equals("Y") ? "Active" : "Inactive");
                row.add(rs.getDate("created_date"));
                
                tableModel.addRow(row);
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error loading users: " + ex.getMessage());
        }
    }
    
    private void displaySelectedUser() {
        int selectedRow = usersTable.getSelectedRow();
        if (selectedRow >= 0) {
            try {
                int userId = (Integer) tableModel.getValueAt(selectedRow, 0);
                String username = (String) tableModel.getValueAt(selectedRow, 1);
                
                // Load basic user info from USERS table
                String userSql = "SELECT * FROM users WHERE user_id = ?";
                PreparedStatement userStmt = connection.prepareStatement(userSql);
                userStmt.setInt(1, userId);
                ResultSet userRs = userStmt.executeQuery();
                
                if (userRs.next()) {
                    // Fill form with user data
                    usernameField.setText(userRs.getString("username"));
                    fullNameField.setText(userRs.getString("full_name"));
                    passwordField.setText("");
                    confirmPasswordField.setText("");
                    userTypeCombo.setSelectedItem(userRs.getString("user_type"));
                    activeCheckBox.setSelected(userRs.getString("is_active").equals("Y"));
                    
                    // Load permissions from USER_PERMISSIONS table
                    loadUserPermissions(username);
                    
                    setTitle("User Management - Editing: " + username);
                }
                
                userRs.close();
                userStmt.close();
                
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ Error loading user data: " + ex.getMessage());
            }
        }
    }
    
    private void loadUserPermissions(String username) {
        try {
            // Reset all checkboxes to false first
            salesInvoiceCheck.setSelected(false);
            salesReturnCheck.setSelected(false);
            purchaseInvoiceCheck.setSelected(false);
            cashReceiptsCheck.setSelected(false);
            supplierPaymentCheck.setSelected(false);
            supplierLedgerCheck.setSelected(false);
            customerCheck.setSelected(false);
            supplierCheck.setSelected(false);
            productCheck.setSelected(false);
            categoryCheck.setSelected(false);
            expenseHeadCheck.setSelected(false);
            expenseCheck.setSelected(false);
            openingCashBalanceCheck.setSelected(false);
            loanEntryCheck.setSelected(false);
            companyCheck.setSelected(false);
            userManagementCheck.setSelected(false);
            salesReportCheck.setSelected(false);

            // Load permissions from USER_PERMISSIONS table
            String sql = "SELECT permission_code FROM user_permissions WHERE username = ? AND granted = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String permissionCode = rs.getString("permission_code");

                // Map permission codes to checkboxes
                switch (permissionCode) {
                    case "access_sales_invoice":
                        salesInvoiceCheck.setSelected(true);
                        break;
                    case "access_sales_return":
                        salesReturnCheck.setSelected(true);
                        break;
                    case "access_purchase_invoice":
                        purchaseInvoiceCheck.setSelected(true);
                        break;
                    case "access_cash_receipts":
                        cashReceiptsCheck.setSelected(true);
                        break;
                    case "access_supplier_payment":
                        supplierPaymentCheck.setSelected(true);
                        break;
                    case "access_supplier_ledger":
                        supplierLedgerCheck.setSelected(true);
                        break;
                    case "access_customer":
                        customerCheck.setSelected(true);
                        break;
                    case "access_supplier":
                        supplierCheck.setSelected(true);
                        break;
                    case "access_product":
                        productCheck.setSelected(true);
                        break;
                    case "access_category":
                        categoryCheck.setSelected(true);
                        break;
                    case "access_expense_head":
                        expenseHeadCheck.setSelected(true);
                        break;
                    case "access_expense":
                        expenseCheck.setSelected(true);
                        break;
                    case "access_opening_cash_balance":
                        openingCashBalanceCheck.setSelected(true);
                        break;
                    case "access_loan_entry":
                        loanEntryCheck.setSelected(true);
                        break;
                    case "access_company":
                        companyCheck.setSelected(true);
                        break;
                    case "access_user_management":
                        userManagementCheck.setSelected(true);
                        break;
                    case "access_sales_report":
                        salesReportCheck.setSelected(true);
                        break;
                }
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error loading user permissions: " + ex.getMessage());
        }
    }
    
    private void saveUser() {
        // Validate required fields
        if (usernameField.getText().trim().isEmpty() || fullNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "❌ Please fill in required fields (Username and Full Name).");
            return;
        }
        
        if (passwordField.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "❌ Please enter a password.");
            return;
        }
        
        if (!passwordField.getText().equals(confirmPasswordField.getText())) {
            JOptionPane.showMessageDialog(this, "❌ Passwords do not match!");
            return;
        }
        
        try {
            String currentTitle = getTitle();
            boolean isEditing = currentTitle.contains("Editing");
            String username = usernameField.getText().trim();
            
            // Check if username already exists (for new users)
            if (!isEditing) {
                String checkSql = "SELECT COUNT(*) FROM users WHERE username = ?";
                PreparedStatement checkStmt = connection.prepareStatement(checkSql);
                checkStmt.setString(1, username);
                ResultSet rs = checkStmt.executeQuery();
                rs.next();
                int count = rs.getInt(1);
                rs.close();
                checkStmt.close();
                
                if (count > 0) {
                    JOptionPane.showMessageDialog(this, "❌ Username already exists! Please choose a different username.");
                    return;
                }
            }
            
            // STEP 1: Insert or update user in USERS table (only basic info)
            String userSql;
            if (isEditing) {
                userSql = "UPDATE users SET full_name=?, user_type=?, password=?, is_active=? WHERE username=?";
            } else {
                userSql = "INSERT INTO users (user_id, username, full_name, user_type, password, is_active, created_date) " +
                         "VALUES (seq_users.NEXTVAL, ?, ?, ?, ?, ?, SYSDATE)";
            }
            
            PreparedStatement userStmt = connection.prepareStatement(userSql);
            
            if (isEditing) {
                userStmt.setString(1, fullNameField.getText().trim());
                userStmt.setString(2, (String) userTypeCombo.getSelectedItem());
                userStmt.setString(3, passwordField.getText());
                userStmt.setString(4, activeCheckBox.isSelected() ? "Y" : "N");
                userStmt.setString(5, username);
            } else {
                userStmt.setString(1, username);
                userStmt.setString(2, fullNameField.getText().trim());
                userStmt.setString(3, (String) userTypeCombo.getSelectedItem());
                userStmt.setString(4, passwordField.getText());
                userStmt.setString(5, activeCheckBox.isSelected() ? "Y" : "N");
            }
            
            int rows = userStmt.executeUpdate();
            userStmt.close();
            
            if (rows > 0) {
                // STEP 2: Save permissions to USER_PERMISSIONS table
                saveUserPermissions(username);
                
                JOptionPane.showMessageDialog(this, "✅ User " + (isEditing ? "updated" : "created") + " successfully!");
                clearForm();
                loadUsers();
            }
            
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "❌ Database error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void saveUserPermissions(String username) {
        try {
            // First, delete existing permissions for this user
            String deleteSql = "DELETE FROM user_permissions WHERE username = ?";
            PreparedStatement deleteStmt = connection.prepareStatement(deleteSql);
            deleteStmt.setString(1, username);
            deleteStmt.executeUpdate();
            deleteStmt.close();

            // Define permission mappings between checkboxes and permission codes
            Object[][] permissionMappings = {
                {"access_sales_invoice", salesInvoiceCheck.isSelected()},
                {"access_sales_return", salesReturnCheck.isSelected()},
                {"access_purchase_invoice", purchaseInvoiceCheck.isSelected()},
                {"access_cash_receipts", cashReceiptsCheck.isSelected()},
                {"access_supplier_payment", supplierPaymentCheck.isSelected()},
                {"access_supplier_ledger", supplierLedgerCheck.isSelected()},
                {"access_customer", customerCheck.isSelected()},
                {"access_supplier", supplierCheck.isSelected()},
                {"access_product", productCheck.isSelected()},
                {"access_category", categoryCheck.isSelected()},
                {"access_expense_head", expenseHeadCheck.isSelected()},
                {"access_expense", expenseCheck.isSelected()},
                {"access_opening_cash_balance", openingCashBalanceCheck.isSelected()},
                {"access_loan_entry", loanEntryCheck.isSelected()},
                {"access_company", companyCheck.isSelected()},
                {"access_user_management", userManagementCheck.isSelected()},
                {"access_sales_report", salesReportCheck.isSelected()}
            };

            // Insert new permissions
            String insertSql = "INSERT INTO user_permissions (username, permission_code, granted) VALUES (?, ?, ?)";
            PreparedStatement insertStmt = connection.prepareStatement(insertSql);

            for (Object[] mapping : permissionMappings) {
                String permissionCode = (String) mapping[0];
                boolean isGranted = (Boolean) mapping[1];

                insertStmt.setString(1, username);
                insertStmt.setString(2, permissionCode);
                insertStmt.setString(3, isGranted ? "Y" : "N");
                insertStmt.addBatch();
            }

            insertStmt.executeBatch();
            insertStmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "❌ Error saving user permissions: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void deleteUser() {
        int selectedRow = usersTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "❌ Please select a user to delete.");
            return;
        }
        
        int userId = (Integer) tableModel.getValueAt(selectedRow, 0);
        String username = (String) tableModel.getValueAt(selectedRow, 1);
        
        // Prevent deleting own account
        if (username.equals(currentUsername)) {
            JOptionPane.showMessageDialog(this, "❌ You cannot delete your own account!");
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete user:\n" + username + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                // First delete user permissions
                String deletePermsSql = "DELETE FROM user_permissions WHERE username = ?";
                PreparedStatement deletePermsStmt = connection.prepareStatement(deletePermsSql);
                deletePermsStmt.setString(1, username);
                deletePermsStmt.executeUpdate();
                deletePermsStmt.close();
                
                // Then delete the user
                String deleteUserSql = "DELETE FROM users WHERE user_id = ?";
                PreparedStatement deleteUserStmt = connection.prepareStatement(deleteUserSql);
                deleteUserStmt.setInt(1, userId);
                
                int rows = deleteUserStmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "✅ User deleted successfully!");
                    loadUsers();
                    clearForm();
                }
                
                deleteUserStmt.close();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ Error deleting user: " + ex.getMessage());
            }
        }
    }
    
    private void clearForm() {
        usernameField.setText("");
        fullNameField.setText("");
        passwordField.setText("");
        confirmPasswordField.setText("");
        userTypeCombo.setSelectedIndex(0);
        activeCheckBox.setSelected(true);
        
        // Reset privileges to default
        updatePrivilegesBasedOnType();
        
        setTitle("User Management");
    }
}