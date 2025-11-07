import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class StartupDialog extends JDialog {
    private Connection connection;
    private JComboBox<String> companyCombo;
    private JComboBox<String> userCombo;
    private JPasswordField passwordField;
    private String selectedCompanyCode;
    private String selectedUsername;
    private JButton loginButton;
    
    public StartupDialog(JFrame parent, Connection conn) {
        super(parent, "FMS - Startup", true);
        this.connection = conn;
        initializeDialog();
    }
    
    private void initializeDialog() {
        setSize(400, 300);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        
        JPanel mainPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Company Selection
        mainPanel.add(new JLabel("Select Company:"));
        companyCombo = new JComboBox<>();
        mainPanel.add(companyCombo);
        
        // User Selection
        mainPanel.add(new JLabel("Username:"));
        userCombo = new JComboBox<>();
        mainPanel.add(userCombo);
        
        // Password
        mainPanel.add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        mainPanel.add(passwordField);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        loginButton = new JButton("Login");
        loginButton.setMnemonic(KeyEvent.VK_L);
        loginButton.setToolTipText("Alt+L to Login");

        JButton addCompanyButton = new JButton("Add Company");
        addCompanyButton.setMnemonic(KeyEvent.VK_A);
        addCompanyButton.setToolTipText("Alt+A to Add Company");

        JButton exitButton = new JButton("Exit");
        exitButton.setMnemonic(KeyEvent.VK_X);
        exitButton.setToolTipText("Alt+X to Exit");
        exitButton.setBackground(new Color(220, 53, 69));
        exitButton.setForeground(Color.WHITE);
        exitButton.setFocusPainted(false);

        loginButton.addActionListener(e -> login());
        addCompanyButton.addActionListener(e -> addCompany());
        exitButton.addActionListener(e -> exitApplication());

        buttonPanel.add(loginButton);
        buttonPanel.add(addCompanyButton);
        buttonPanel.add(exitButton);
        
        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
        
        // Load data AFTER UI components are initialized
        loadCompanies();
        loadUsers();
        
        // Enter key support
        getRootPane().setDefaultButton(loginButton);
    }
    
    private void loadCompanies() {
        try {
            companyCombo.removeAllItems();
            // FIXED: Use UPPERCASE column names
            String sql = "SELECT comp_code, company_name FROM companies WHERE is_active = 'Y' ORDER BY company_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                companyCombo.addItem(rs.getString("COMP_CODE") + " - " + rs.getString("COMPANY_NAME"));
            }
            
            // Add default option only if no companies found
            if (companyCombo.getItemCount() == 0) {
                companyCombo.addItem("No companies found - Add company first");
                if (loginButton != null) {
                    loginButton.setEnabled(false);
                }
            } else {
                if (loginButton != null) {
                    loginButton.setEnabled(true);
                }
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading companies: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void loadUsers() {
        try {
            userCombo.removeAllItems();
            // FIXED: Use UPPERCASE column names
            String sql = "SELECT username, full_name FROM users WHERE is_active = 'Y' ORDER BY username";
            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                userCombo.addItem(rs.getString("USERNAME") + " - " + rs.getString("FULL_NAME"));
            }
            
            // Add default admin if no users
            if (userCombo.getItemCount() == 0) {
                createDefaultAdmin();
                userCombo.addItem("admin - System Administrator");
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading users: " + ex.getMessage());
        }
    }
    
    private void createDefaultAdmin() {
        try {
            // Check if admin already exists
            String checkSql = "SELECT COUNT(*) FROM users WHERE username = 'admin'";
            PreparedStatement checkStmt = connection.prepareStatement(checkSql);
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            int count = rs.getInt(1);
            rs.close();
            checkStmt.close();
            
            if (count == 0) {
                // FIXED: Insert with all required user_permissions columns
                String sql = "INSERT INTO users (user_id, username, password, full_name, user_type, " +
                            "can_create_invoice, can_edit_invoice, can_delete_invoice, can_view_reports, " +
                            "can_manage_users, can_manage_customers, can_manage_companies, can_manage_products, " +
                            "can_process_receipts, is_active) " +
                            "VALUES (seq_users.NEXTVAL, 'admin', 'admin123', 'System Administrator', 'ADMIN', " +
                            "'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y')";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.executeUpdate();
                stmt.close();
            }
        } catch (SQLException ex) {
            // Admin might already exist or sequence doesn't exist
            System.err.println("Error creating default admin: " + ex.getMessage());
        }
    }
    
    private void login() {
        // Check if no companies exist or if the default "no companies" message is selected
        if (companyCombo.getItemCount() == 0 || 
            companyCombo.getSelectedItem().toString().startsWith("No companies found")) {
            JOptionPane.showMessageDialog(this, "Please add a company first!");
            return;
        }
        
        if (userCombo.getSelectedItem() == null || userCombo.getItemCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please select a user!");
            return;
        }
        
        String password = new String(passwordField.getPassword());
        if (password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter password!");
            return;
        }
        
        // Extract company code and username
        String selectedCompany = companyCombo.getSelectedItem().toString();
        String selectedUser = userCombo.getSelectedItem().toString();
        
        // Verify we have valid selections (not the default messages)
        if (selectedCompany.contains(" - ") && selectedUser.contains(" - ")) {
            selectedCompanyCode = selectedCompany.split(" - ")[0];
            selectedUsername = selectedUser.split(" - ")[0];
        } else {
            JOptionPane.showMessageDialog(this, "Please select valid company and user!");
            return;
        }
        
        // Verify password (in real app, use hashed passwords)
        try {
            // FIXED: Use UPPERCASE column name
            String sql = "SELECT password FROM users WHERE username = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, selectedUsername);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String dbPassword = rs.getString("PASSWORD");
                if (dbPassword.equals(password)) {
                    dispose(); // Close dialog and proceed to main application
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid password!");
                }
            } else {
                JOptionPane.showMessageDialog(this, "User not found!");
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Login error: " + ex.getMessage());
        }
    }
    
    private void addCompany() {
        CompanyForm companyForm = new CompanyForm((JFrame) getParent(), connection);
        companyForm.setVisible(true);
        loadCompanies(); // Refresh company list
    }

    private void exitApplication() {
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to exit the application?",
            "Exit Confirmation",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                // Close database connection
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                    System.out.println("Database connection closed successfully.");
                }
            } catch (SQLException ex) {
                System.err.println("Error closing database connection: " + ex.getMessage());
            }

            // Exit the application
            System.out.println("Application exited from startup dialog.");
            System.exit(0);
        }
    }

    public String getSelectedCompanyCode() {
        return selectedCompanyCode;
    }

    public String getSelectedUsername() {
        return selectedUsername;
    }
}