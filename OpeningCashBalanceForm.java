import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Vector;

public class OpeningCashBalanceForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Form fields
    private JTextField dateField;
    private JTextField amountField;
    private JTextField remarksField;
    private JLabel currentBalanceLabel;

    // Table
    private JTable balanceTable;
    private DefaultTableModel tableModel;

    // Buttons
    private JButton saveButton, clearButton, exitButton;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public OpeningCashBalanceForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Opening Cash Balance - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
        loadCurrentBalance();
        loadBalanceHistory();
    }

    private void initializeForm() {
        setSize(900, 600);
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
        splitPane.setDividerLocation(280);
        splitPane.setResizeWeight(0.45);

        mainPanel.add(splitPane, BorderLayout.CENTER);
        add(mainPanel, BorderLayout.CENTER);

        // Set current date
        setCurrentDate();
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new BorderLayout(10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Set Opening Cash Balance",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14),
            Color.BLACK));
        formPanel.setBackground(Color.WHITE);

        // Current balance display
        JPanel currentBalancePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        currentBalancePanel.setBackground(new Color(240, 248, 255));
        currentBalancePanel.setBorder(BorderFactory.createLineBorder(new Color(70, 130, 180), 2));

        JLabel currentLabel = new JLabel("Current Opening Balance:");
        currentLabel.setFont(new Font("Arial", Font.BOLD, 14));
        currentBalancePanel.add(currentLabel);

        currentBalanceLabel = new JLabel("0.00");
        currentBalanceLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
        currentBalanceLabel.setForeground(new Color(0, 100, 0));
        currentBalancePanel.add(currentBalanceLabel);

        // Fields panel
        JPanel fieldsPanel = new JPanel(new GridLayout(3, 2, 15, 15));
        fieldsPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        fieldsPanel.setBackground(Color.WHITE);

        // Date
        JLabel dateLabel = new JLabel("Date*:");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 13));
        fieldsPanel.add(dateLabel);

        dateField = new JTextField();
        dateField.setFont(new Font("Arial", Font.PLAIN, 14));
        dateField.addActionListener(e -> amountField.requestFocus());
        fieldsPanel.add(dateField);

        // Amount
        JLabel amountLabel = new JLabel("Opening Cash Amount*:");
        amountLabel.setFont(new Font("Arial", Font.BOLD, 13));
        fieldsPanel.add(amountLabel);

        amountField = new JTextField();
        amountField.setFont(new Font("Arial", Font.PLAIN, 14));
        amountField.addActionListener(e -> remarksField.requestFocus());
        fieldsPanel.add(amountField);

        // Remarks
        JLabel remarksLabel = new JLabel("Remarks:");
        remarksLabel.setFont(new Font("Arial", Font.BOLD, 13));
        fieldsPanel.add(remarksLabel);

        remarksField = new JTextField();
        remarksField.setFont(new Font("Arial", Font.PLAIN, 14));
        remarksField.setText("Opening Cash Balance");
        remarksField.addActionListener(e -> saveOpeningBalance());
        fieldsPanel.add(remarksField);

        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttonPanel.setBackground(Color.WHITE);

        saveButton = new JButton("Save Opening Balance");
        saveButton.setFont(new Font("Arial", Font.BOLD, 14));
        saveButton.setBackground(new Color(34, 139, 34));
        saveButton.setForeground(Color.WHITE);
        saveButton.setPreferredSize(new Dimension(200, 35));
        saveButton.addActionListener(e -> saveOpeningBalance());

        clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.BOLD, 14));
        clearButton.setPreferredSize(new Dimension(100, 35));
        clearButton.addActionListener(e -> clearForm());

        exitButton = new JButton("Exit");
        exitButton.setFont(new Font("Arial", Font.BOLD, 14));
        exitButton.setPreferredSize(new Dimension(100, 35));
        exitButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(exitButton);

        // Assemble form panel
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(Color.WHITE);
        centerPanel.add(currentBalancePanel, BorderLayout.NORTH);
        centerPanel.add(fieldsPanel, BorderLayout.CENTER);

        formPanel.add(centerPanel, BorderLayout.CENTER);
        formPanel.add(buttonPanel, BorderLayout.SOUTH);

        return formPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK),
            "Opening Balance History",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14),
            Color.BLACK));
        tablePanel.setBackground(Color.WHITE);

        String[] columns = {"ID", "Date", "Amount", "Remarks", "Created By", "Created Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        balanceTable = new JTable(tableModel);
        balanceTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        balanceTable.setRowHeight(25);
        balanceTable.setBackground(Color.WHITE);
        balanceTable.setSelectionBackground(new Color(220, 220, 220));
        balanceTable.setSelectionForeground(Color.BLACK);

        // Header styling
        JTableHeader header = balanceTable.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 12));
        header.setBackground(new Color(240, 240, 240));
        header.setForeground(Color.BLACK);

        // Column widths
        balanceTable.getColumnModel().getColumn(0).setPreferredWidth(50);   // ID
        balanceTable.getColumnModel().getColumn(1).setPreferredWidth(100);  // Date
        balanceTable.getColumnModel().getColumn(2).setPreferredWidth(120);  // Amount
        balanceTable.getColumnModel().getColumn(3).setPreferredWidth(250);  // Remarks
        balanceTable.getColumnModel().getColumn(4).setPreferredWidth(120);  // Created By
        balanceTable.getColumnModel().getColumn(5).setPreferredWidth(150);  // Created Date

        // Right align amount
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        balanceTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(balanceTable);
        scrollPane.setBackground(Color.WHITE);

        // Table buttons
        JPanel tableButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        tableButtonPanel.setBackground(Color.WHITE);

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setFont(new Font("Arial", Font.BOLD, 12));
        refreshButton.addActionListener(e -> {
            loadCurrentBalance();
            loadBalanceHistory();
        });

        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.setFont(new Font("Arial", Font.BOLD, 12));
        deleteButton.setBackground(new Color(220, 50, 50));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.addActionListener(e -> deleteSelectedBalance());

        tableButtonPanel.add(refreshButton);
        tableButtonPanel.add(deleteButton);

        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(tableButtonPanel, BorderLayout.SOUTH);

        return tablePanel;
    }

    private void setCurrentDate() {
        dateField.setText(dateFormat.format(new Date()));
    }

    private void loadCurrentBalance() {
        try {
            // Get the most recent opening balance
            String sql = "SELECT amount FROM opening_cash_balance " +
                        "WHERE comp_code = ? " +
                        "ORDER BY balance_date DESC, balance_id DESC " +
                        "FETCH FIRST 1 ROWS ONLY";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double balance = rs.getDouble("amount");
                currentBalanceLabel.setText(String.format("%.2f", balance));
            } else {
                currentBalanceLabel.setText("0.00");
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            // Table might not exist yet
            if (ex.getMessage().contains("ORA-00942") || ex.getMessage().contains("does not exist")) {
                createOpeningBalanceTable();
                currentBalanceLabel.setText("0.00");
            } else {
                System.out.println("Error loading balance: " + ex.getMessage());
                currentBalanceLabel.setText("0.00");
            }
        }
    }

    private void loadBalanceHistory() {
        try {
            tableModel.setRowCount(0);

            String sql = "SELECT balance_id, balance_date, amount, remarks, created_by, created_date " +
                        "FROM opening_cash_balance " +
                        "WHERE comp_code = ? " +
                        "ORDER BY balance_date DESC, balance_id DESC";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("balance_id"));
                row.add(dateFormat.format(rs.getDate("balance_date")));
                row.add(String.format("%.2f", rs.getDouble("amount")));
                row.add(rs.getString("remarks"));
                row.add(rs.getString("created_by"));

                Timestamp createdDate = rs.getTimestamp("created_date");
                SimpleDateFormat fullDateFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
                row.add(fullDateFormat.format(createdDate));

                tableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            // Table might not exist yet
            if (ex.getMessage().contains("ORA-00942") || ex.getMessage().contains("does not exist")) {
                createOpeningBalanceTable();
            } else {
                JOptionPane.showMessageDialog(this, "Error loading balance history: " + ex.getMessage());
            }
        }
    }

    private void createOpeningBalanceTable() {
        try {
            String createTable = "CREATE TABLE opening_cash_balance (" +
                "balance_id NUMBER PRIMARY KEY, " +
                "balance_date DATE NOT NULL, " +
                "amount NUMBER(15,2) NOT NULL, " +
                "remarks VARCHAR2(500), " +
                "comp_code VARCHAR2(20) NOT NULL, " +
                "created_by VARCHAR2(50), " +
                "created_date TIMESTAMP DEFAULT SYSTIMESTAMP, " +
                "CONSTRAINT uk_opening_balance UNIQUE (balance_date, comp_code))";

            Statement stmt = connection.createStatement();
            stmt.execute(createTable);
            stmt.execute("CREATE SEQUENCE seq_opening_balance START WITH 1 INCREMENT BY 1");
            stmt.close();

            System.out.println("Opening cash balance table created successfully!");

        } catch (SQLException ex) {
            System.out.println("Note: Table may already exist: " + ex.getMessage());
        }
    }

    private void saveOpeningBalance() {
        // Validate date
        if (dateField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter date!");
            dateField.requestFocus();
            return;
        }

        // Validate amount
        if (amountField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter opening cash amount!");
            amountField.requestFocus();
            return;
        }

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            if (amount < 0) {
                JOptionPane.showMessageDialog(this, "Amount cannot be negative!");
                amountField.requestFocus();
                return;
            }

            // Create table if needed
            createOpeningBalanceTable();

            // Insert opening balance
            String sql = "INSERT INTO opening_cash_balance (balance_id, balance_date, amount, remarks, " +
                        "comp_code, created_by, created_date) " +
                        "VALUES (seq_opening_balance.NEXTVAL, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, ?, ?, SYSTIMESTAMP)";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, dateField.getText().trim());
            stmt.setDouble(2, amount);
            stmt.setString(3, remarksField.getText().trim());
            stmt.setString(4, currentCompanyCode);
            stmt.setString(5, currentUsername);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this,
                    "Opening cash balance saved successfully!\nAmount: " + String.format("%.2f", amount),
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);
                clearForm();
                loadCurrentBalance();
                loadBalanceHistory();
            }
            stmt.close();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid amount format! Please enter a valid number.");
            amountField.requestFocus();
        } catch (SQLException ex) {
            // Check for specific error codes
            if (ex.getErrorCode() == 1) {
                // ORA-00001: unique constraint violated
                JOptionPane.showMessageDialog(this,
                    "An opening balance already exists for this date and company!\n" +
                    "Please choose a different date or update the existing record.",
                    "Duplicate Entry",
                    JOptionPane.WARNING_MESSAGE);
            } else if (ex.getErrorCode() == 1861) {
                // ORA-01861: literal does not match format string
                JOptionPane.showMessageDialog(this,
                    "Invalid date format! Please use the format: dd-MM-yyyy\n" +
                    "Example: 01-01-2025",
                    "Date Format Error",
                    JOptionPane.ERROR_MESSAGE);
                dateField.requestFocus();
            } else {
                JOptionPane.showMessageDialog(this,
                    "Database error: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    private void deleteSelectedBalance() {
        int selectedRow = balanceTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a balance record to delete!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this opening balance record?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                int balanceId = (Integer) tableModel.getValueAt(selectedRow, 0);
                String sql = "DELETE FROM opening_cash_balance WHERE balance_id = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, balanceId);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Balance record deleted successfully!");
                    loadCurrentBalance();
                    loadBalanceHistory();
                }
                stmt.close();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting balance record: " + ex.getMessage());
            }
        }
    }

    private void clearForm() {
        amountField.setText("");
        remarksField.setText("Opening Cash Balance");
        setCurrentDate();
        amountField.requestFocus();
    }
}
