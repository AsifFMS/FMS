import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class SupplierForm extends JDialog {
    private Connection connection;
    private JTextField supplierCodeField, supplierNameField, contactPersonField;
    private JTextField addressField, cityField, stateField, postalCodeField;
    private JTextField phoneField, emailField, taxIdField;
    private JTextField paymentTermsField, creditLimitField;
    private JTextArea notesArea;
    private JCheckBox activeCheckBox;
    private JComboBox<String> companyComboBox;
    private JTable supplierTable;
    private DefaultTableModel tableModel;
    private String currentUsername;
    private String currentCompanyCode;
    private String currentCompanyName;
    private JButton saveButton, deleteButton, editButton, clearButton;

    public SupplierForm(JFrame parent, Connection conn, String username, String companyCode, String companyName) {
        super(parent, "Supplier Management - " + companyName, true);
        this.connection = conn;
        this.currentUsername = username;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;

        // Check permissions before initializing
        if (!checkUserPermissions()) {
            return;
        }

        initializeForm();
        loadSuppliers();
    }

    private void initializeForm() {
        setSize(1200, 800);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Create main panel with split
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setDividerLocation(400);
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

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new BorderLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Add/Edit Supplier"));

        JPanel fieldsPanel = new JPanel(new GridLayout(8, 4, 10, 10));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Row 1
        fieldsPanel.add(new JLabel("Supplier Code*:"));
        supplierCodeField = new JTextField();
        fieldsPanel.add(supplierCodeField);

        fieldsPanel.add(new JLabel("Supplier Name*:"));
        supplierNameField = new JTextField();
        fieldsPanel.add(supplierNameField);

        // Row 2 - Company
        fieldsPanel.add(new JLabel("Company*:"));
        companyComboBox = new JComboBox<>();
        loadCompanies();
        fieldsPanel.add(companyComboBox);

        fieldsPanel.add(new JLabel("Contact Person:"));
        contactPersonField = new JTextField();
        fieldsPanel.add(contactPersonField);

        fieldsPanel.add(new JLabel("Phone:"));
        phoneField = new JTextField();
        fieldsPanel.add(phoneField);

        // Row 3
        fieldsPanel.add(new JLabel("Email:"));
        emailField = new JTextField();
        fieldsPanel.add(emailField);

        fieldsPanel.add(new JLabel("Tax ID/GSTIN:"));
        taxIdField = new JTextField();
        fieldsPanel.add(taxIdField);

        // Row 4
        fieldsPanel.add(new JLabel("Address:"));
        addressField = new JTextField();
        fieldsPanel.add(addressField);

        fieldsPanel.add(new JLabel("City:"));
        cityField = new JTextField();
        fieldsPanel.add(cityField);

        // Row 5
        fieldsPanel.add(new JLabel("State:"));
        stateField = new JTextField();
        fieldsPanel.add(stateField);

        fieldsPanel.add(new JLabel("Postal Code:"));
        postalCodeField = new JTextField();
        fieldsPanel.add(postalCodeField);

        // Row 6
        fieldsPanel.add(new JLabel("Payment Terms:"));
        paymentTermsField = new JTextField("Net 30");
        fieldsPanel.add(paymentTermsField);

        fieldsPanel.add(new JLabel("Credit Limit:"));
        creditLimitField = new JTextField("0.00");
        fieldsPanel.add(creditLimitField);

        // Row 7
        fieldsPanel.add(new JLabel("Notes:"));
        notesArea = new JTextArea(2, 20);
        JScrollPane notesScroll = new JScrollPane(notesArea);
        fieldsPanel.add(notesScroll);

        fieldsPanel.add(new JLabel("Active:"));
        activeCheckBox = new JCheckBox("", true);
        fieldsPanel.add(activeCheckBox);

        formPanel.add(fieldsPanel, BorderLayout.CENTER);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        saveButton = new JButton("Save Supplier");
        clearButton = new JButton("Clear Form");
        editButton = new JButton("Edit Selected");
        deleteButton = new JButton("Delete Selected");
        JButton closeButton = new JButton("Close");

        saveButton.addActionListener(e -> saveSupplier());
        clearButton.addActionListener(e -> clearForm());
        editButton.addActionListener(e -> editSupplier());
        deleteButton.addActionListener(e -> deleteSupplier());
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(closeButton);

        formPanel.add(buttonPanel, BorderLayout.SOUTH);

        return formPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Supplier List"));

        String[] columns = {"Supplier Code", "Supplier Name", "Company", "Contact Person", "Phone",
                           "Email", "City", "Credit Limit", "Balance", "Active"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        supplierTable = new JTable(tableModel);
        supplierTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(supplierTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        // Add search panel
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Search:"));
        JTextField searchField = new JTextField(20);
        searchField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                searchSuppliers(searchField.getText());
            }
        });
        searchPanel.add(searchField);

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> loadSuppliers());
        searchPanel.add(refreshButton);

        tablePanel.add(searchPanel, BorderLayout.NORTH);

        return tablePanel;
    }

    private boolean checkUserPermissions() {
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
                    return true;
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
                return false;
            }

            // For non-ADMIN users, check specific permission
            String permSql = "SELECT COUNT(*) FROM user_permissions WHERE username = ? AND permission_code = 'access_supplier' AND granted = 'Y'";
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
                    "You don't have permission to access Supplier Management.\n" +
                    "Please contact your system administrator.",
                    "Permission Denied", JOptionPane.WARNING_MESSAGE);
                dispose();
                return false;
            }

            return true;

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "❌ Error checking permissions: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
            dispose();
            return false;
        }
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

    private void saveSupplier() {
        try {
            String supplierCode = supplierCodeField.getText().trim();
            String supplierName = supplierNameField.getText().trim();

            if (supplierCode.isEmpty() || supplierName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Supplier Code and Name are required!");
                return;
            }

            // Validate company selection
            if (companyComboBox.getSelectedItem() == null) {
                JOptionPane.showMessageDialog(this, "Please select a company.");
                return;
            }

            // Extract company code from combo box selection (format: "CODE - Name")
            String selectedCompany = (String) companyComboBox.getSelectedItem();
            String compCode = selectedCompany.split(" - ")[0];

            // Check if supplier code already exists
            String checkSql = "SELECT COUNT(*) FROM suppliers WHERE supplier_code = ?";
            PreparedStatement checkStmt = connection.prepareStatement(checkSql);
            checkStmt.setString(1, supplierCode);
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            int count = rs.getInt(1);
            rs.close();
            checkStmt.close();

            if (count > 0) {
                // Update existing supplier
                String sql = "UPDATE suppliers SET supplier_name = ?, comp_code = ?, contact_person = ?, " +
                            "phone = ?, email = ?, address = ?, city = ?, state = ?, " +
                            "postal_code = ?, tax_id = ?, payment_terms = ?, credit_limit = ?, " +
                            "notes = ?, is_active = ?, modified_by = ?, modified_date = SYSDATE " +
                            "WHERE supplier_code = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, supplierName);
                stmt.setString(2, compCode);
                stmt.setString(3, contactPersonField.getText().trim());
                stmt.setString(4, phoneField.getText().trim());
                stmt.setString(5, emailField.getText().trim());
                stmt.setString(6, addressField.getText().trim());
                stmt.setString(7, cityField.getText().trim());
                stmt.setString(8, stateField.getText().trim());
                stmt.setString(9, postalCodeField.getText().trim());
                stmt.setString(10, taxIdField.getText().trim());
                stmt.setString(11, paymentTermsField.getText().trim());
                stmt.setDouble(12, Double.parseDouble(creditLimitField.getText().trim()));
                stmt.setString(13, notesArea.getText().trim());
                stmt.setString(14, activeCheckBox.isSelected() ? "Y" : "N");
                stmt.setString(15, currentUsername);
                stmt.setString(16, supplierCode);

                int rows = stmt.executeUpdate();
                stmt.close();

                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Supplier updated successfully!");
                    clearForm();
                    loadSuppliers();
                }
            } else {
                // Insert new supplier
                String sql = "INSERT INTO suppliers (supplier_id, supplier_code, supplier_name, comp_code, " +
                            "contact_person, phone, email, address, city, state, postal_code, " +
                            "tax_id, payment_terms, credit_limit, outstanding_balance, notes, " +
                            "is_active, created_by, created_date) " +
                            "VALUES (seq_suppliers.NEXTVAL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?, SYSDATE)";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, supplierCode);
                stmt.setString(2, supplierName);
                stmt.setString(3, compCode);
                stmt.setString(4, contactPersonField.getText().trim());
                stmt.setString(5, phoneField.getText().trim());
                stmt.setString(6, emailField.getText().trim());
                stmt.setString(7, addressField.getText().trim());
                stmt.setString(8, cityField.getText().trim());
                stmt.setString(9, stateField.getText().trim());
                stmt.setString(10, postalCodeField.getText().trim());
                stmt.setString(11, taxIdField.getText().trim());
                stmt.setString(12, paymentTermsField.getText().trim());
                stmt.setDouble(13, Double.parseDouble(creditLimitField.getText().trim()));
                stmt.setString(14, notesArea.getText().trim());
                stmt.setString(15, activeCheckBox.isSelected() ? "Y" : "N");
                stmt.setString(16, currentUsername);

                int rows = stmt.executeUpdate();
                stmt.close();

                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Supplier saved successfully!");
                    clearForm();
                    loadSuppliers();
                }
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            ex.printStackTrace();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numbers for Credit Limit!");
        }
    }

    private void loadSuppliers() {
        try {
            tableModel.setRowCount(0);

            String sql = "SELECT s.supplier_code, s.supplier_name, co.company_name, s.contact_person, s.phone, s.email, " +
                        "s.city, s.credit_limit, s.outstanding_balance, s.is_active " +
                        "FROM suppliers s " +
                        "LEFT JOIN companies co ON s.comp_code = co.comp_code " +
                        "WHERE s.comp_code = ? " +
                        "ORDER BY s.supplier_code";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getString("SUPPLIER_CODE"));
                row.add(rs.getString("SUPPLIER_NAME"));

                // Display company name (or "N/A" if null)
                String companyName = rs.getString("COMPANY_NAME");
                row.add(companyName != null ? companyName : "N/A");

                row.add(rs.getString("CONTACT_PERSON"));
                row.add(rs.getString("PHONE"));
                row.add(rs.getString("EMAIL"));
                row.add(rs.getString("CITY"));
                row.add(String.format("%.2f", rs.getDouble("CREDIT_LIMIT")));
                row.add(String.format("%.2f", rs.getDouble("OUTSTANDING_BALANCE")));
                row.add(rs.getString("IS_ACTIVE").equals("Y") ? "Yes" : "No");

                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading suppliers: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void editSupplier() {
        int selectedRow = supplierTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a supplier to edit!");
            return;
        }

        try {
            String supplierCode = tableModel.getValueAt(selectedRow, 0).toString();

            String sql = "SELECT s.*, co.company_name FROM suppliers s " +
                        "LEFT JOIN companies co ON s.comp_code = co.comp_code " +
                        "WHERE s.supplier_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, supplierCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                supplierCodeField.setText(rs.getString("SUPPLIER_CODE"));
                supplierCodeField.setEditable(false); // Don't allow code change
                supplierNameField.setText(rs.getString("SUPPLIER_NAME"));

                // Set company dropdown
                String compCode = rs.getString("COMP_CODE");
                String compName = rs.getString("COMPANY_NAME");
                if (compCode != null && compName != null) {
                    String companyItem = compCode + " - " + compName;
                    companyComboBox.setSelectedItem(companyItem);
                }

                contactPersonField.setText(rs.getString("CONTACT_PERSON"));
                phoneField.setText(rs.getString("PHONE"));
                emailField.setText(rs.getString("EMAIL"));
                addressField.setText(rs.getString("ADDRESS"));
                cityField.setText(rs.getString("CITY"));
                stateField.setText(rs.getString("STATE"));
                postalCodeField.setText(rs.getString("POSTAL_CODE"));
                taxIdField.setText(rs.getString("TAX_ID"));
                paymentTermsField.setText(rs.getString("PAYMENT_TERMS"));
                creditLimitField.setText(String.format("%.2f", rs.getDouble("CREDIT_LIMIT")));
                notesArea.setText(rs.getString("NOTES"));
                activeCheckBox.setSelected(rs.getString("IS_ACTIVE").equals("Y"));
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading supplier: " + ex.getMessage());
        }
    }

    private void deleteSupplier() {
        int selectedRow = supplierTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a supplier to delete!");
            return;
        }

        String supplierCode = tableModel.getValueAt(selectedRow, 0).toString();

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete supplier: " + supplierCode + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                String sql = "DELETE FROM suppliers WHERE supplier_code = ?";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, supplierCode);

                int rows = stmt.executeUpdate();
                stmt.close();

                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Supplier deleted successfully!");
                    clearForm();
                    loadSuppliers();
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this,
                    "Cannot delete supplier!\nIt may be referenced in purchase invoices.\n" +
                    "Error: " + ex.getMessage());
            }
        }
    }

    private void searchSuppliers(String searchText) {
        try {
            tableModel.setRowCount(0);

            String sql = "SELECT supplier_code, supplier_name, contact_person, phone, email, " +
                        "city, credit_limit, outstanding_balance, is_active " +
                        "FROM suppliers " +
                        "WHERE UPPER(supplier_code) LIKE ? OR UPPER(supplier_name) LIKE ? OR " +
                        "UPPER(contact_person) LIKE ? OR UPPER(city) LIKE ? " +
                        "ORDER BY supplier_code";

            PreparedStatement stmt = connection.prepareStatement(sql);
            String searchPattern = "%" + searchText.toUpperCase() + "%";
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            stmt.setString(3, searchPattern);
            stmt.setString(4, searchPattern);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getString("SUPPLIER_CODE"));
                row.add(rs.getString("SUPPLIER_NAME"));
                row.add(rs.getString("CONTACT_PERSON"));
                row.add(rs.getString("PHONE"));
                row.add(rs.getString("EMAIL"));
                row.add(rs.getString("CITY"));
                row.add(String.format("%.2f", rs.getDouble("CREDIT_LIMIT")));
                row.add(String.format("%.2f", rs.getDouble("OUTSTANDING_BALANCE")));
                row.add(rs.getString("IS_ACTIVE").equals("Y") ? "Yes" : "No");

                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error searching suppliers: " + ex.getMessage());
        }
    }

    private void clearForm() {
        supplierCodeField.setText("");
        supplierCodeField.setEditable(true);
        supplierNameField.setText("");
        contactPersonField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressField.setText("");
        cityField.setText("");
        stateField.setText("");
        postalCodeField.setText("");
        taxIdField.setText("");
        paymentTermsField.setText("Net 30");
        creditLimitField.setText("0.00");
        notesArea.setText("");
        activeCheckBox.setSelected(true);
    }
}
