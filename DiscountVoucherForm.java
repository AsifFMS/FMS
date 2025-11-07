import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DiscountVoucherForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;
    private Integer editingDiscountId = null;

    // Form fields
    private JTextField voucherNumberField, voucherDateField, amountField, reasonField;
    private JComboBox<String> customerCombo;
    private JTextField customerSearchField;

    // Table
    private JTable discountTable;
    private DefaultTableModel tableModel;

    // Buttons
    private JButton saveButton, editButton, deleteButton, clearButton, closeButton;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    public DiscountVoucherForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Discount Vouchers - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
    }

    private void initializeForm() {
        setSize(1100, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel entryPanel = createEntryPanel();
        JPanel tablePanel = createTablePanel();
        JPanel buttonPanel = createButtonPanel();

        mainPanel.add(entryPanel, BorderLayout.NORTH);
        mainPanel.add(tablePanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        loadCustomers();
        loadDiscountVouchers();
        voucherNumberField.setText(generateVoucherNumber());
        voucherDateField.setText(dateFormat.format(new Date()));
    }

    private JPanel createEntryPanel() {
        JPanel entryPanel = new JPanel(new GridBagLayout());
        entryPanel.setBorder(BorderFactory.createTitledBorder("Discount Voucher Entry"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: Voucher Number and Date
        gbc.gridx = 0; gbc.gridy = 0;
        entryPanel.add(new JLabel("Voucher Number:"), gbc);

        gbc.gridx = 1;
        voucherNumberField = new JTextField(20);
        voucherNumberField.setEditable(false);
        voucherNumberField.setBackground(Color.LIGHT_GRAY);
        entryPanel.add(voucherNumberField, gbc);

        gbc.gridx = 2;
        entryPanel.add(new JLabel("Date:"), gbc);

        gbc.gridx = 3;
        voucherDateField = new JTextField(15);
        entryPanel.add(voucherDateField, gbc);

        // Row 2: Customer Search
        gbc.gridx = 0; gbc.gridy = 1;
        entryPanel.add(new JLabel("Search Customer:"), gbc);

        gbc.gridx = 1;
        customerSearchField = new JTextField(20);
        customerSearchField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                filterCustomers(customerSearchField.getText());
            }
        });
        entryPanel.add(customerSearchField, gbc);

        gbc.gridx = 2;
        entryPanel.add(new JLabel("Customer:"), gbc);

        gbc.gridx = 3;
        customerCombo = new JComboBox<>();
        customerCombo.setPreferredSize(new Dimension(250, 25));
        entryPanel.add(customerCombo, gbc);

        // Row 3: Amount and Reason
        gbc.gridx = 0; gbc.gridy = 2;
        entryPanel.add(new JLabel("Discount Amount:"), gbc);

        gbc.gridx = 1;
        amountField = new JTextField(20);
        entryPanel.add(amountField, gbc);

        gbc.gridx = 2;
        entryPanel.add(new JLabel("Reason:"), gbc);

        gbc.gridx = 3;
        reasonField = new JTextField(30);
        entryPanel.add(reasonField, gbc);

        return entryPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Discount Vouchers List"));

        String[] columns = {"ID", "Voucher No", "Date", "Customer Code", "Customer Name", "Amount", "Reason", "Created By"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        discountTable = new JTable(tableModel);
        discountTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        discountTable.setRowHeight(25);

        // Hide ID column
        discountTable.getColumnModel().getColumn(0).setMinWidth(0);
        discountTable.getColumnModel().getColumn(0).setMaxWidth(0);
        discountTable.getColumnModel().getColumn(0).setWidth(0);

        // Set column widths
        discountTable.getColumnModel().getColumn(1).setPreferredWidth(120); // Voucher No
        discountTable.getColumnModel().getColumn(2).setPreferredWidth(100); // Date
        discountTable.getColumnModel().getColumn(3).setPreferredWidth(100); // Cust Code
        discountTable.getColumnModel().getColumn(4).setPreferredWidth(200); // Cust Name
        discountTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Amount
        discountTable.getColumnModel().getColumn(6).setPreferredWidth(200); // Reason
        discountTable.getColumnModel().getColumn(7).setPreferredWidth(100); // Created By

        discountTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    loadSelectedVoucher();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(discountTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout());

        saveButton = new JButton("Save Discount");
        saveButton.setMnemonic(KeyEvent.VK_S);
        saveButton.addActionListener(e -> saveDiscountVoucher());

        editButton = new JButton("Edit Selected");
        editButton.setMnemonic(KeyEvent.VK_E);
        editButton.addActionListener(e -> loadSelectedVoucher());

        deleteButton = new JButton("Delete Selected");
        deleteButton.setMnemonic(KeyEvent.VK_D);
        deleteButton.addActionListener(e -> deleteDiscountVoucher());

        clearButton = new JButton("Clear Form");
        clearButton.setMnemonic(KeyEvent.VK_C);
        clearButton.addActionListener(e -> clearForm());

        closeButton = new JButton("Close");
        closeButton.setMnemonic(KeyEvent.VK_X);
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(closeButton);

        return buttonPanel;
    }

    private void loadCustomers() {
        try {
            customerCombo.removeAllItems();

            String sql = "SELECT cust_code, cust_name FROM customers " +
                        "WHERE is_active = 'Y' AND comp_code = ? " +
                        "ORDER BY cust_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                customerCombo.addItem(rs.getString("cust_code") + " - " + rs.getString("cust_name"));
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customers: " + ex.getMessage());
        }
    }

    private void filterCustomers(String searchText) {
        if (searchText == null || searchText.trim().isEmpty()) {
            loadCustomers();
            return;
        }

        try {
            customerCombo.removeAllItems();

            String search = searchText.trim().toUpperCase();
            String sql = "SELECT cust_code, cust_name FROM customers " +
                        "WHERE is_active = 'Y' AND comp_code = ? " +
                        "AND (UPPER(cust_code) LIKE ? OR UPPER(cust_name) LIKE ?) " +
                        "ORDER BY cust_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, "%" + search + "%");
            stmt.setString(3, "%" + search + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                customerCombo.addItem(rs.getString("cust_code") + " - " + rs.getString("cust_name"));
            }

            rs.close();
            stmt.close();

            if (customerCombo.getItemCount() > 0) {
                customerCombo.showPopup();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error filtering customers: " + ex.getMessage());
        }
    }

    private String generateVoucherNumber() {
        try {
            String prefix = "DV-" + currentCompanyCode + "-";

            String sql = "SELECT NVL(MAX(CAST(SUBSTR(voucher_number, LENGTH(?) + 1) AS NUMBER)), 0) AS max_num " +
                        "FROM discount_vouchers WHERE voucher_number LIKE ? AND comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prefix);
            stmt.setString(2, prefix + "%");
            stmt.setString(3, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            int nextNum = 1;
            if (rs.next()) {
                nextNum = rs.getInt("max_num") + 1;
            }

            String voucherNumber = prefix + String.format("%05d", nextNum);

            rs.close();
            stmt.close();

            return voucherNumber;
        } catch (SQLException ex) {
            return "DV-" + currentCompanyCode + "-00001";
        }
    }

    private void saveDiscountVoucher() {
        // Validation
        if (customerCombo.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Please select a customer!");
            return;
        }

        if (amountField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter discount amount!");
            return;
        }

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "Discount amount must be greater than 0!");
                return;
            }

            String custCode = ((String) customerCombo.getSelectedItem()).split(" - ")[0];
            String voucherDate = voucherDateField.getText().trim();
            String reason = reasonField.getText().trim();

            connection.setAutoCommit(false);

            if (editingDiscountId == null) {
                // Insert new discount voucher
                String sql = "INSERT INTO discount_vouchers (discount_id, voucher_number, voucher_date, " +
                            "cust_code, comp_code, discount_amount, reason, created_by, created_date) " +
                            "VALUES (seq_discount_vouchers.NEXTVAL, ?, TO_DATE(?, 'dd/MM/yyyy'), ?, ?, ?, ?, ?, SYSDATE)";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, voucherNumberField.getText());
                stmt.setString(2, voucherDate);
                stmt.setString(3, custCode);
                stmt.setString(4, currentCompanyCode);
                stmt.setDouble(5, amount);
                stmt.setString(6, reason);
                stmt.setString(7, currentUsername);
                stmt.executeUpdate();
                stmt.close();

                // Update customer outstanding balance (reduce by discount amount)
                sql = "UPDATE customers SET outstanding_balance = outstanding_balance - ? WHERE cust_code = ? AND comp_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, amount);
                stmt.setString(2, custCode);
                stmt.setString(3, currentCompanyCode);
                stmt.executeUpdate();
                stmt.close();

                connection.commit();
                JOptionPane.showMessageDialog(this, "Discount voucher saved successfully!");
            } else {
                // Update existing discount voucher
                // First, get the old amount to reverse the customer balance update
                String sql = "SELECT discount_amount, cust_code FROM discount_vouchers WHERE discount_id = ?";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, editingDiscountId);
                ResultSet rs = stmt.executeQuery();

                double oldAmount = 0;
                String oldCustCode = "";
                if (rs.next()) {
                    oldAmount = rs.getDouble("discount_amount");
                    oldCustCode = rs.getString("cust_code");
                }
                rs.close();
                stmt.close();

                // Reverse old discount from old customer
                sql = "UPDATE customers SET outstanding_balance = outstanding_balance + ? WHERE cust_code = ? AND comp_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, oldAmount);
                stmt.setString(2, oldCustCode);
                stmt.setString(3, currentCompanyCode);
                stmt.executeUpdate();
                stmt.close();

                // Update the discount voucher
                sql = "UPDATE discount_vouchers SET voucher_date = TO_DATE(?, 'dd/MM/yyyy'), " +
                      "cust_code = ?, discount_amount = ?, reason = ? WHERE discount_id = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setString(1, voucherDate);
                stmt.setString(2, custCode);
                stmt.setDouble(3, amount);
                stmt.setString(4, reason);
                stmt.setInt(5, editingDiscountId);
                stmt.executeUpdate();
                stmt.close();

                // Apply new discount to new customer
                sql = "UPDATE customers SET outstanding_balance = outstanding_balance - ? WHERE cust_code = ? AND comp_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, amount);
                stmt.setString(2, custCode);
                stmt.setString(3, currentCompanyCode);
                stmt.executeUpdate();
                stmt.close();

                connection.commit();
                JOptionPane.showMessageDialog(this, "Discount voucher updated successfully!");
            }

            clearForm();
            loadDiscountVouchers();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid amount!");
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error saving discount voucher: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void loadDiscountVouchers() {
        try {
            tableModel.setRowCount(0);

            String sql = "SELECT dv.discount_id, dv.voucher_number, dv.voucher_date, " +
                        "dv.cust_code, c.cust_name, dv.discount_amount, dv.reason, dv.created_by " +
                        "FROM discount_vouchers dv " +
                        "JOIN customers c ON dv.cust_code = c.cust_code " +
                        "WHERE dv.comp_code = ? " +
                        "ORDER BY dv.voucher_date DESC, dv.discount_id DESC";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("discount_id"),
                    rs.getString("voucher_number"),
                    dateFormat.format(rs.getDate("voucher_date")),
                    rs.getString("cust_code"),
                    rs.getString("cust_name"),
                    String.format("%.2f", rs.getDouble("discount_amount")),
                    rs.getString("reason"),
                    rs.getString("created_by")
                });
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading discount vouchers: " + ex.getMessage());
        }
    }

    private void loadSelectedVoucher() {
        int selectedRow = discountTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a discount voucher to edit!");
            return;
        }

        editingDiscountId = (Integer) tableModel.getValueAt(selectedRow, 0);
        voucherNumberField.setText((String) tableModel.getValueAt(selectedRow, 1));
        voucherDateField.setText((String) tableModel.getValueAt(selectedRow, 2));

        String custCode = (String) tableModel.getValueAt(selectedRow, 3);
        String custName = (String) tableModel.getValueAt(selectedRow, 4);

        // Select customer in combo
        for (int i = 0; i < customerCombo.getItemCount(); i++) {
            if (customerCombo.getItemAt(i).startsWith(custCode + " - ")) {
                customerCombo.setSelectedIndex(i);
                break;
            }
        }

        amountField.setText(tableModel.getValueAt(selectedRow, 5).toString());
        reasonField.setText((String) tableModel.getValueAt(selectedRow, 6));

        saveButton.setText("Update Discount");
    }

    private void deleteDiscountVoucher() {
        int selectedRow = discountTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a discount voucher to delete!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this discount voucher?\nThis will restore the discount amount to the customer's balance.",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            connection.setAutoCommit(false);

            int discountId = (Integer) tableModel.getValueAt(selectedRow, 0);

            // Get discount details
            String sql = "SELECT cust_code, discount_amount FROM discount_vouchers WHERE discount_id = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setInt(1, discountId);
            ResultSet rs = stmt.executeQuery();

            String custCode = "";
            double amount = 0;
            if (rs.next()) {
                custCode = rs.getString("cust_code");
                amount = rs.getDouble("discount_amount");
            }
            rs.close();
            stmt.close();

            // Restore the discount amount to customer balance (increase)
            sql = "UPDATE customers SET outstanding_balance = outstanding_balance + ? WHERE cust_code = ? AND comp_code = ?";
            stmt = connection.prepareStatement(sql);
            stmt.setDouble(1, amount);
            stmt.setString(2, custCode);
            stmt.setString(3, currentCompanyCode);
            stmt.executeUpdate();
            stmt.close();

            // Delete the discount voucher
            sql = "DELETE FROM discount_vouchers WHERE discount_id = ?";
            stmt = connection.prepareStatement(sql);
            stmt.setInt(1, discountId);
            stmt.executeUpdate();
            stmt.close();

            connection.commit();
            JOptionPane.showMessageDialog(this, "Discount voucher deleted successfully!");

            clearForm();
            loadDiscountVouchers();

        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error deleting discount voucher: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void clearForm() {
        editingDiscountId = null;
        voucherNumberField.setText(generateVoucherNumber());
        voucherDateField.setText(dateFormat.format(new Date()));
        customerCombo.setSelectedIndex(-1);
        customerSearchField.setText("");
        amountField.setText("");
        reasonField.setText("");
        saveButton.setText("Save Discount");
        discountTable.clearSelection();
    }
}
