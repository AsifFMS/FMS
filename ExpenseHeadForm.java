import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class ExpenseHeadForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private JTextField headCodeField, headNameField, descField;
    private JCheckBox activeCheckBox;
    private JTable headTable;
    private DefaultTableModel tableModel;
    private boolean isEditing = false;
    private int editingId = -1;

    public ExpenseHeadForm(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Expense Head Management - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
        loadExpenseHeads();
    }

    private void initializeForm() {
        setSize(900, 650);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setDividerLocation(220);
        splitPane.setResizeWeight(0.4);

        // Form panel
        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Expense Head Details",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)));
        formPanel.setBackground(Color.WHITE);

        JLabel codeLabel = new JLabel("Expense Head Code*:");
        codeLabel.setFont(new Font("Arial", Font.BOLD, 12));
        formPanel.add(codeLabel);
        headCodeField = new JTextField();
        headCodeField.setFont(new Font("Arial", Font.PLAIN, 12));
        formPanel.add(headCodeField);

        JLabel nameLabel = new JLabel("Expense Head Name*:");
        nameLabel.setFont(new Font("Arial", Font.BOLD, 12));
        formPanel.add(nameLabel);
        headNameField = new JTextField();
        headNameField.setFont(new Font("Arial", Font.PLAIN, 12));
        formPanel.add(headNameField);

        JLabel descLabel = new JLabel("Description:");
        descLabel.setFont(new Font("Arial", Font.BOLD, 12));
        formPanel.add(descLabel);
        descField = new JTextField();
        descField.setFont(new Font("Arial", Font.PLAIN, 12));
        formPanel.add(descField);

        JLabel statusLabel = new JLabel("Status:");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 12));
        formPanel.add(statusLabel);
        activeCheckBox = new JCheckBox("Active", true);
        activeCheckBox.setFont(new Font("Arial", Font.PLAIN, 12));
        activeCheckBox.setBackground(Color.WHITE);
        formPanel.add(activeCheckBox);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(Color.WHITE);

        JButton saveButton = new JButton("Save");
        saveButton.setFont(new Font("Arial", Font.BOLD, 12));
        saveButton.setBackground(new Color(50, 150, 50));
        saveButton.setForeground(Color.WHITE);
        saveButton.addActionListener(e -> saveExpenseHead());

        JButton clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.BOLD, 12));
        clearButton.addActionListener(e -> clearForm());

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setFont(new Font("Arial", Font.BOLD, 12));
        refreshButton.addActionListener(e -> loadExpenseHeads());

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 12));
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(closeButton);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(Color.WHITE);
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Table panel
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Expense Head List",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)));
        tablePanel.setBackground(Color.WHITE);

        String[] columns = {"ID", "Head Code", "Head Name", "Description", "Status", "Created Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        headTable = new JTable(tableModel);
        headTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        headTable.setRowHeight(25);
        headTable.setBackground(Color.WHITE);
        headTable.setSelectionBackground(new Color(220, 220, 220));
        headTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        headTable.getTableHeader().setBackground(new Color(240, 240, 240));

        JScrollPane tableScroll = new JScrollPane(headTable);
        tableScroll.setBackground(Color.WHITE);

        // Action buttons for table
        JPanel tableButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        tableButtonPanel.setBackground(Color.WHITE);

        JButton editButton = new JButton("Edit Selected");
        editButton.setFont(new Font("Arial", Font.BOLD, 12));
        editButton.setBackground(new Color(30, 144, 255));
        editButton.setForeground(Color.WHITE);
        editButton.addActionListener(e -> editSelectedHead());

        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.setFont(new Font("Arial", Font.BOLD, 12));
        deleteButton.setBackground(new Color(220, 50, 50));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.addActionListener(e -> deleteSelectedHead());

        tableButtonPanel.add(editButton);
        tableButtonPanel.add(deleteButton);

        tablePanel.add(tableScroll, BorderLayout.CENTER);
        tablePanel.add(tableButtonPanel, BorderLayout.SOUTH);

        splitPane.setTopComponent(topPanel);
        splitPane.setBottomComponent(tablePanel);

        add(splitPane, BorderLayout.CENTER);
    }

    private void loadExpenseHeads() {
        try {
            tableModel.setRowCount(0);

            String sql = "SELECT head_id, head_code, head_name, head_description, is_active, created_date " +
                        "FROM expense_heads WHERE comp_code = ? ORDER BY head_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("head_id"));
                row.add(rs.getString("head_code"));
                row.add(rs.getString("head_name"));
                row.add(rs.getString("head_description"));
                row.add(rs.getString("is_active").equals("Y") ? "Active" : "Inactive");
                row.add(rs.getDate("created_date"));

                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            // Table might not exist yet, create it
            if (ex.getMessage().contains("ORA-00942") || ex.getMessage().contains("does not exist")) {
                createExpenseHeadTable();
                loadExpenseHeads(); // Try again
            } else {
                JOptionPane.showMessageDialog(this, "Error loading expense heads: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    private void createExpenseHeadTable() {
        try {
            String createTable = "CREATE TABLE expense_heads (" +
                "head_id NUMBER PRIMARY KEY, " +
                "head_code VARCHAR2(20) NOT NULL, " +
                "head_name VARCHAR2(100) NOT NULL, " +
                "head_description VARCHAR2(500), " +
                "comp_code VARCHAR2(20) NOT NULL, " +
                "is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')), " +
                "created_date DATE DEFAULT SYSDATE, " +
                "CONSTRAINT uk_expense_head UNIQUE (head_code, comp_code))";

            Statement stmt = connection.createStatement();
            stmt.execute(createTable);

            // Create sequence
            stmt.execute("CREATE SEQUENCE seq_expense_heads START WITH 1 INCREMENT BY 1");

            stmt.close();

            JOptionPane.showMessageDialog(this, "Expense heads table created successfully!");

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error creating table: " + ex.getMessage());
        }
    }

    private void saveExpenseHead() {
        // Validate required fields
        if (headCodeField.getText().trim().isEmpty() || headNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in required fields (Code and Name).");
            headCodeField.requestFocus();
            return;
        }

        try {
            if (isEditing) {
                // Update existing record
                String sql = "UPDATE expense_heads SET head_code = ?, head_name = ?, " +
                            "head_description = ?, is_active = ? WHERE head_id = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, headCodeField.getText().trim());
                stmt.setString(2, headNameField.getText().trim());
                stmt.setString(3, descField.getText().trim());
                stmt.setString(4, activeCheckBox.isSelected() ? "Y" : "N");
                stmt.setInt(5, editingId);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Expense head updated successfully!");
                    clearForm();
                    loadExpenseHeads();
                }
                stmt.close();

            } else {
                // Check if code already exists
                String checkSql = "SELECT COUNT(*) FROM expense_heads WHERE head_code = ? AND comp_code = ?";
                PreparedStatement checkStmt = connection.prepareStatement(checkSql);
                checkStmt.setString(1, headCodeField.getText().trim());
                checkStmt.setString(2, currentCompanyCode);
                ResultSet rs = checkStmt.executeQuery();
                rs.next();
                int count = rs.getInt(1);
                rs.close();
                checkStmt.close();

                if (count > 0) {
                    JOptionPane.showMessageDialog(this, "Expense head code already exists! Use a different code.");
                    headCodeField.requestFocus();
                    return;
                }

                // Insert new record
                String sql = "INSERT INTO expense_heads (head_id, head_code, head_name, head_description, " +
                            "comp_code, is_active, created_date) " +
                            "VALUES (seq_expense_heads.NEXTVAL, ?, ?, ?, ?, ?, SYSDATE)";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, headCodeField.getText().trim());
                stmt.setString(2, headNameField.getText().trim());
                stmt.setString(3, descField.getText().trim());
                stmt.setString(4, currentCompanyCode);
                stmt.setString(5, activeCheckBox.isSelected() ? "Y" : "N");

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Expense head saved successfully!");
                    clearForm();
                    loadExpenseHeads();
                }
                stmt.close();
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void editSelectedHead() {
        int selectedRow = headTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an expense head to edit!");
            return;
        }

        isEditing = true;
        editingId = (Integer) tableModel.getValueAt(selectedRow, 0);
        headCodeField.setText((String) tableModel.getValueAt(selectedRow, 1));
        headNameField.setText((String) tableModel.getValueAt(selectedRow, 2));
        descField.setText((String) tableModel.getValueAt(selectedRow, 3));
        String status = (String) tableModel.getValueAt(selectedRow, 4);
        activeCheckBox.setSelected(status.equals("Active"));

        headCodeField.requestFocus();
    }

    private void deleteSelectedHead() {
        int selectedRow = headTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an expense head to delete!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this expense head?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                int headId = (Integer) tableModel.getValueAt(selectedRow, 0);
                String sql = "DELETE FROM expense_heads WHERE head_id = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, headId);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Expense head deleted successfully!");
                    loadExpenseHeads();
                }
                stmt.close();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting expense head: " + ex.getMessage());
            }
        }
    }

    private void clearForm() {
        headCodeField.setText("");
        headNameField.setText("");
        descField.setText("");
        activeCheckBox.setSelected(true);
        isEditing = false;
        editingId = -1;
        headCodeField.requestFocus();
    }
}
