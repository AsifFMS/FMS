import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Vector;

public class ExpenseForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Form fields
    private JTextField headCodeField;
    private JTextField headNameField;
    private JTextField amountField;
    private JTextField remarksField;
    private JTextField dateField;

    // Table
    private JTable expenseTable;
    private DefaultTableModel tableModel;

    // Buttons
    private JButton editButton, addButton, saveButton, exitButton;

    // Editing state
    private boolean isEditing = false;
    private int editingRow = -1;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public ExpenseForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Add Expense - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
        loadExpenses();
    }

    private void initializeForm() {
        setSize(1000, 650);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Form panel
        JPanel formPanel = createFormPanel();

        // Table panel
        JPanel tablePanel = createTablePanel();

        // Split pane
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setTopComponent(formPanel);
        splitPane.setBottomComponent(tablePanel);
        splitPane.setDividerLocation(220);
        splitPane.setResizeWeight(0.35);

        mainPanel.add(splitPane, BorderLayout.CENTER);
        add(mainPanel, BorderLayout.CENTER);

        // Set current date
        setCurrentDate();
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new BorderLayout(10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Expense Entry",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 13),
            Color.BLACK));
        formPanel.setBackground(Color.WHITE);

        // Fields panel
        JPanel fieldsPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        fieldsPanel.setBackground(Color.WHITE);

        // Expense Head Code
        JLabel headCodeLabel = new JLabel("Expense Head Code*:");
        headCodeLabel.setFont(new Font("Arial", Font.BOLD, 12));
        fieldsPanel.add(headCodeLabel);

        headCodeField = new JTextField();
        headCodeField.setFont(new Font("Arial", Font.PLAIN, 13));
        headCodeField.addActionListener(e -> {
            loadExpenseHeadName();
            amountField.requestFocus();
        });
        headCodeField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.VK_ENTER) {
                    loadExpenseHeadName();
                }
            }
        });
        fieldsPanel.add(headCodeField);

        // Expense Head Name
        JLabel headNameLabel = new JLabel("Expense Head Name:");
        headNameLabel.setFont(new Font("Arial", Font.BOLD, 12));
        fieldsPanel.add(headNameLabel);

        headNameField = new JTextField();
        headNameField.setFont(new Font("Arial", Font.PLAIN, 13));
        headNameField.setEditable(false);
        headNameField.setBackground(new Color(240, 240, 240));
        fieldsPanel.add(headNameField);

        // Amount
        JLabel amountLabel = new JLabel("Amount*:");
        amountLabel.setFont(new Font("Arial", Font.BOLD, 12));
        fieldsPanel.add(amountLabel);

        amountField = new JTextField();
        amountField.setFont(new Font("Arial", Font.PLAIN, 13));
        amountField.addActionListener(e -> remarksField.requestFocus());
        fieldsPanel.add(amountField);

        // Remarks
        JLabel remarksLabel = new JLabel("Remarks:");
        remarksLabel.setFont(new Font("Arial", Font.BOLD, 12));
        fieldsPanel.add(remarksLabel);

        remarksField = new JTextField();
        remarksField.setFont(new Font("Arial", Font.PLAIN, 13));
        remarksField.addActionListener(e -> dateField.requestFocus());
        fieldsPanel.add(remarksField);

        // Date
        JLabel dateLabel = new JLabel("Date*:");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 12));
        fieldsPanel.add(dateLabel);

        dateField = new JTextField();
        dateField.setFont(new Font("Arial", Font.PLAIN, 13));
        dateField.addActionListener(e -> saveExpense());
        fieldsPanel.add(dateField);

        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(Color.WHITE);

        editButton = new JButton("Edit");
        editButton.setFont(new Font("Arial", Font.BOLD, 13));
        editButton.setBackground(new Color(30, 144, 255));
        editButton.setForeground(Color.WHITE);
        editButton.addActionListener(e -> editSelectedExpense());

        addButton = new JButton("Add Expense");
        addButton.setFont(new Font("Arial", Font.BOLD, 13));
        addButton.setBackground(new Color(50, 150, 50));
        addButton.setForeground(Color.WHITE);
        addButton.addActionListener(e -> saveExpense());

        saveButton = new JButton("Save");
        saveButton.setFont(new Font("Arial", Font.BOLD, 13));
        saveButton.setBackground(new Color(34, 139, 34));
        saveButton.setForeground(Color.WHITE);
        saveButton.addActionListener(e -> saveExpense());

        exitButton = new JButton("Exit");
        exitButton.setFont(new Font("Arial", Font.BOLD, 13));
        exitButton.addActionListener(e -> dispose());

        buttonPanel.add(editButton);
        buttonPanel.add(addButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(exitButton);

        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(buttonPanel, BorderLayout.SOUTH);

        return formPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Expense List",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 13),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        String[] columns = {"ID", "Head Code", "Head Name", "Amount", "Remarks", "Date", "Created By"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        expenseTable = new JTable(tableModel);
        expenseTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        expenseTable.setRowHeight(25);
        expenseTable.setBackground(Color.WHITE);
        expenseTable.setSelectionBackground(new Color(220, 220, 220));
        expenseTable.setSelectionForeground(Color.BLACK);

        // Header styling
        JTableHeader header = expenseTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 12));
        header.setBackground(new Color(240, 240, 240));
        header.setForeground(Color.BLACK);

        // Column widths
        expenseTable.getColumnModel().getColumn(0).setPreferredWidth(50);  // ID
        expenseTable.getColumnModel().getColumn(1).setPreferredWidth(120); // Head Code
        expenseTable.getColumnModel().getColumn(2).setPreferredWidth(200); // Head Name
        expenseTable.getColumnModel().getColumn(3).setPreferredWidth(100); // Amount
        expenseTable.getColumnModel().getColumn(4).setPreferredWidth(250); // Remarks
        expenseTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Date
        expenseTable.getColumnModel().getColumn(6).setPreferredWidth(100); // Created By

        // Right align amount
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        expenseTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(expenseTable);
        scrollPane.setBackground(Color.WHITE);

        // Table action buttons
        JPanel tableButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        tableButtonPanel.setBackground(Color.WHITE);

        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.setFont(new Font("Arial", Font.BOLD, 12));
        deleteButton.setBackground(new Color(220, 50, 50));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.addActionListener(e -> deleteSelectedExpense());

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setFont(new Font("Arial", Font.BOLD, 12));
        refreshButton.addActionListener(e -> loadExpenses());

        tableButtonPanel.add(deleteButton);
        tableButtonPanel.add(refreshButton);

        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(tableButtonPanel, BorderLayout.SOUTH);

        return tablePanel;
    }

    private void setCurrentDate() {
        dateField.setText(dateFormat.format(new Date()));
    }

    private void loadExpenseHeadName() {
        String headCode = headCodeField.getText().trim();
        if (headCode.isEmpty()) {
            headNameField.setText("");
            return;
        }

        try {
            String sql = "SELECT head_name FROM expense_heads " +
                        "WHERE head_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, headCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                headNameField.setText(rs.getString("head_name"));
            } else {
                headNameField.setText("(Not Found)");
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            headNameField.setText("(Error loading)");
            System.out.println("Note: expense_heads table may not exist: " + ex.getMessage());
        }
    }

    private void saveExpense() {
        // Validate required fields
        if (headCodeField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter expense head code!");
            headCodeField.requestFocus();
            return;
        }

        if (headNameField.getText().trim().isEmpty() || headNameField.getText().contains("Not Found")) {
            JOptionPane.showMessageDialog(this, "Invalid expense head code! Please enter a valid code.");
            headCodeField.requestFocus();
            return;
        }

        if (amountField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter amount!");
            amountField.requestFocus();
            return;
        }

        if (dateField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter date!");
            dateField.requestFocus();
            return;
        }

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "Amount must be greater than zero!");
                amountField.requestFocus();
                return;
            }

            // Create table if it doesn't exist
            createExpenseTableIfNeeded();

            if (isEditing) {
                // Update existing expense
                String sql = "UPDATE expenses SET head_code = ?, amount = ?, remarks = ?, " +
                            "expense_date = TO_DATE(?, 'dd-MM-yyyy') WHERE expense_id = ?";
                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, headCodeField.getText().trim());
                stmt.setDouble(2, amount);
                stmt.setString(3, remarksField.getText().trim());
                stmt.setString(4, dateField.getText().trim());
                stmt.setInt(5, editingRow);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Expense updated successfully!");
                    clearForm();
                    loadExpenses();
                }
                stmt.close();

            } else {
                // Insert new expense
                String sql = "INSERT INTO expenses (expense_id, head_code, amount, remarks, expense_date, " +
                            "comp_code, created_by, created_date) " +
                            "VALUES (seq_expenses.NEXTVAL, ?, ?, ?, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, SYSDATE)";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setString(1, headCodeField.getText().trim());
                stmt.setDouble(2, amount);
                stmt.setString(3, remarksField.getText().trim());
                stmt.setString(4, dateField.getText().trim());
                stmt.setString(5, currentCompanyCode);
                stmt.setString(6, currentUsername);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Expense added successfully!");
                    clearForm();
                    loadExpenses();
                }
                stmt.close();
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid amount format!");
            amountField.requestFocus();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void createExpenseTableIfNeeded() {
        try {
            DatabaseMetaData meta = connection.getMetaData();
            ResultSet rs = meta.getTables(null, null, "EXPENSES", null);

            if (!rs.next()) {
                String createTable = "CREATE TABLE expenses (" +
                    "expense_id NUMBER PRIMARY KEY, " +
                    "head_code VARCHAR2(20) NOT NULL, " +
                    "amount NUMBER(15,2) NOT NULL, " +
                    "remarks VARCHAR2(500), " +
                    "expense_date DATE NOT NULL, " +
                    "comp_code VARCHAR2(20) NOT NULL, " +
                    "created_by VARCHAR2(50), " +
                    "created_date DATE DEFAULT SYSDATE)";

                Statement stmt = connection.createStatement();
                stmt.execute(createTable);
                stmt.execute("CREATE SEQUENCE seq_expenses START WITH 1 INCREMENT BY 1");
                stmt.close();

                System.out.println("Expenses table created successfully!");
            }
            rs.close();

        } catch (SQLException ex) {
            System.out.println("Note: Tables may already exist: " + ex.getMessage());
        }
    }

    private void loadExpenses() {
        try {
            tableModel.setRowCount(0);

            String sql = "SELECT e.expense_id, e.head_code, h.head_name, e.amount, e.remarks, " +
                        "e.expense_date, e.created_by " +
                        "FROM expenses e " +
                        "LEFT JOIN expense_heads h ON e.head_code = h.head_code AND e.comp_code = h.comp_code " +
                        "WHERE e.comp_code = ? " +
                        "ORDER BY e.expense_date DESC, e.expense_id DESC";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("expense_id"));
                row.add(rs.getString("head_code"));
                row.add(rs.getString("head_name"));
                row.add(String.format("%.2f", rs.getDouble("amount")));
                row.add(rs.getString("remarks"));
                row.add(dateFormat.format(rs.getDate("expense_date")));
                row.add(rs.getString("created_by"));

                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            // Table might not exist yet
            if (ex.getMessage().contains("ORA-00942") || ex.getMessage().contains("does not exist")) {
                createExpenseTableIfNeeded();
            } else {
                JOptionPane.showMessageDialog(this, "Error loading expenses: " + ex.getMessage());
            }
        }
    }

    private void editSelectedExpense() {
        int selectedRow = expenseTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an expense to edit!");
            return;
        }

        isEditing = true;
        editingRow = (Integer) tableModel.getValueAt(selectedRow, 0);

        headCodeField.setText((String) tableModel.getValueAt(selectedRow, 1));
        headNameField.setText((String) tableModel.getValueAt(selectedRow, 2));
        String amountStr = (String) tableModel.getValueAt(selectedRow, 3);
        amountField.setText(amountStr);
        remarksField.setText((String) tableModel.getValueAt(selectedRow, 4));
        dateField.setText((String) tableModel.getValueAt(selectedRow, 5));

        headCodeField.requestFocus();
    }

    private void deleteSelectedExpense() {
        int selectedRow = expenseTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an expense to delete!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this expense?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                int expenseId = (Integer) tableModel.getValueAt(selectedRow, 0);
                String sql = "DELETE FROM expenses WHERE expense_id = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, expenseId);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Expense deleted successfully!");
                    loadExpenses();
                }
                stmt.close();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting expense: " + ex.getMessage());
            }
        }
    }

    private void clearForm() {
        headCodeField.setText("");
        headNameField.setText("");
        amountField.setText("");
        remarksField.setText("");
        setCurrentDate();
        isEditing = false;
        editingRow = -1;
        headCodeField.requestFocus();
    }
}
