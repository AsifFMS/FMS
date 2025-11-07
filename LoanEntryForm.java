import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Vector;

public class LoanEntryForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;

    // Section 1: Loan Taken From Party
    private JTextField partyNameField;
    private JTextField loanTakenAmountField;
    private JTextField loanTakenDateField;
    private JTextField loanTakenRemarksField;

    // Section 2: Loan Return to Party
    private JComboBox<String> partySelectionCombo;
    private JLabel outstandingLoanLabel;
    private JTextField loanReturnAmountField;
    private JTextField loanReturnDateField;
    private JTextField loanReturnRemarksField;

    // Tables
    private JTable loanTakenTable;
    private DefaultTableModel loanTakenTableModel;
    private JTable loanReturnTable;
    private DefaultTableModel loanReturnTableModel;

    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");

    public LoanEntryForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Loan Management - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
        loadLoanTakenData();
        loadLoanReturnData();
        loadPartyList();
    }

    private void initializeForm() {
        setSize(1400, 800);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Main panel
        JPanel mainPanel = new JPanel(new GridLayout(1, 2, 15, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Section 1: Loan Taken From Party
        JPanel section1 = createLoanTakenSection();

        // Section 2: Loan Return to Party
        JPanel section2 = createLoanReturnSection();

        mainPanel.add(section1);
        mainPanel.add(section2);

        add(mainPanel, BorderLayout.CENTER);

        // Close button
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.setBackground(Color.WHITE);
        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Arial", Font.BOLD, 13));
        closeButton.addActionListener(e -> dispose());
        bottomPanel.add(closeButton);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    // ==================== SECTION 1: LOAN TAKEN FROM PARTY ====================
    private JPanel createLoanTakenSection() {
        JPanel section = new JPanel(new BorderLayout(10, 10));
        section.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(0, 100, 0), 2),
            "LOAN TAKEN FROM PARTY",
            javax.swing.border.TitledBorder.CENTER,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 16),
            new Color(0, 100, 0)));
        section.setBackground(Color.WHITE);

        // Form panel
        JPanel formPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        formPanel.setBackground(new Color(240, 255, 240));

        // Party Name
        JLabel partyLabel = new JLabel("Party Name*:");
        partyLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(partyLabel);

        partyNameField = new JTextField();
        partyNameField.setFont(new Font("Arial", Font.PLAIN, 13));
        partyNameField.addActionListener(e -> loanTakenAmountField.requestFocus());
        formPanel.add(partyNameField);

        // Loan Taken Amount
        JLabel amountLabel = new JLabel("Loan Taken Amount*:");
        amountLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(amountLabel);

        loanTakenAmountField = new JTextField();
        loanTakenAmountField.setFont(new Font("Arial", Font.PLAIN, 13));
        loanTakenAmountField.addActionListener(e -> loanTakenDateField.requestFocus());
        formPanel.add(loanTakenAmountField);

        // Date
        JLabel dateLabel = new JLabel("Date*:");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(dateLabel);

        loanTakenDateField = new JTextField();
        loanTakenDateField.setFont(new Font("Arial", Font.PLAIN, 13));
        loanTakenDateField.setText(dateFormat.format(new Date()));
        loanTakenDateField.addActionListener(e -> loanTakenRemarksField.requestFocus());
        formPanel.add(loanTakenDateField);

        // Remarks
        JLabel remarksLabel = new JLabel("Remarks:");
        remarksLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(remarksLabel);

        loanTakenRemarksField = new JTextField();
        loanTakenRemarksField.setFont(new Font("Arial", Font.PLAIN, 13));
        loanTakenRemarksField.setText("Loan Taken");
        loanTakenRemarksField.addActionListener(e -> saveLoanTaken());
        formPanel.add(loanTakenRemarksField);

        // Empty row for spacing
        formPanel.add(new JLabel());
        formPanel.add(new JLabel());

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(new Color(240, 255, 240));

        JButton saveButton = new JButton("Save Loan Taken");
        saveButton.setFont(new Font("Arial", Font.BOLD, 14));
        saveButton.setBackground(new Color(34, 139, 34));
        saveButton.setForeground(Color.WHITE);
        saveButton.setPreferredSize(new Dimension(180, 35));
        saveButton.addActionListener(e -> saveLoanTaken());

        JButton clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.BOLD, 14));
        clearButton.setPreferredSize(new Dimension(100, 35));
        clearButton.addActionListener(e -> clearLoanTakenForm());

        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);

        // Table panel
        JPanel tablePanel = createLoanTakenTable();

        // Assemble section
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(240, 255, 240));
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        section.add(topPanel, BorderLayout.NORTH);
        section.add(tablePanel, BorderLayout.CENTER);

        return section;
    }

    private JPanel createLoanTakenTable() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Loan Taken History"));
        tablePanel.setBackground(Color.WHITE);

        String[] columns = {"ID", "Party Name", "Amount", "Date", "Remarks"};
        loanTakenTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        loanTakenTable = new JTable(loanTakenTableModel);
        loanTakenTable.setFont(new Font("Monospaced", Font.PLAIN, 11));
        loanTakenTable.setRowHeight(23);
        loanTakenTable.setSelectionBackground(new Color(220, 220, 220));

        // Column widths
        loanTakenTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        loanTakenTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        loanTakenTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        loanTakenTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        loanTakenTable.getColumnModel().getColumn(4).setPreferredWidth(150);

        // Right align amount
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        loanTakenTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(loanTakenTable);

        // Delete button
        JPanel deletePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        deletePanel.setBackground(Color.WHITE);
        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.setFont(new Font("Arial", Font.BOLD, 12));
        deleteButton.setBackground(new Color(220, 50, 50));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.addActionListener(e -> deleteLoanTaken());
        deletePanel.add(deleteButton);

        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(deletePanel, BorderLayout.SOUTH);

        return tablePanel;
    }

    // ==================== SECTION 2: LOAN RETURN TO PARTY ====================
    private JPanel createLoanReturnSection() {
        JPanel section = new JPanel(new BorderLayout(10, 10));
        section.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(178, 34, 34), 2),
            "LOAN RETURN TO PARTY",
            javax.swing.border.TitledBorder.CENTER,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 16),
            new Color(178, 34, 34)));
        section.setBackground(Color.WHITE);

        // Form panel
        JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        formPanel.setBackground(new Color(255, 240, 240));

        // Party Selection
        JLabel partySelLabel = new JLabel("Select Party*:");
        partySelLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(partySelLabel);

        partySelectionCombo = new JComboBox<>();
        partySelectionCombo.setFont(new Font("Arial", Font.PLAIN, 12));
        partySelectionCombo.setBackground(Color.WHITE);
        partySelectionCombo.addActionListener(e -> updateOutstandingLoan());
        formPanel.add(partySelectionCombo);

        // Outstanding Loan
        JLabel outstandingLabel = new JLabel("Outstanding Loan:");
        outstandingLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(outstandingLabel);

        outstandingLoanLabel = new JLabel("0.00");
        outstandingLoanLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
        outstandingLoanLabel.setForeground(new Color(178, 34, 34));
        outstandingLoanLabel.setOpaque(true);
        outstandingLoanLabel.setBackground(new Color(255, 250, 205));
        outstandingLoanLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        outstandingLoanLabel.setHorizontalAlignment(SwingConstants.CENTER);
        formPanel.add(outstandingLoanLabel);

        // Loan Return Amount
        JLabel returnAmtLabel = new JLabel("Loan Return Amount*:");
        returnAmtLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(returnAmtLabel);

        loanReturnAmountField = new JTextField();
        loanReturnAmountField.setFont(new Font("Arial", Font.PLAIN, 13));
        loanReturnAmountField.addActionListener(e -> loanReturnDateField.requestFocus());
        formPanel.add(loanReturnAmountField);

        // Date
        JLabel returnDateLabel = new JLabel("Date*:");
        returnDateLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(returnDateLabel);

        loanReturnDateField = new JTextField();
        loanReturnDateField.setFont(new Font("Arial", Font.PLAIN, 13));
        loanReturnDateField.setText(dateFormat.format(new Date()));
        loanReturnDateField.addActionListener(e -> loanReturnRemarksField.requestFocus());
        formPanel.add(loanReturnDateField);

        // Remarks
        JLabel returnRemarksLabel = new JLabel("Remarks:");
        returnRemarksLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(returnRemarksLabel);

        loanReturnRemarksField = new JTextField();
        loanReturnRemarksField.setFont(new Font("Arial", Font.PLAIN, 13));
        loanReturnRemarksField.setText("Loan Returned");
        loanReturnRemarksField.addActionListener(e -> saveLoanReturn());
        formPanel.add(loanReturnRemarksField);

        // Empty row
        formPanel.add(new JLabel());
        formPanel.add(new JLabel());

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(new Color(255, 240, 240));

        JButton returnButton = new JButton("Save Loan Return");
        returnButton.setFont(new Font("Arial", Font.BOLD, 14));
        returnButton.setBackground(new Color(178, 34, 34));
        returnButton.setForeground(Color.WHITE);
        returnButton.setPreferredSize(new Dimension(180, 35));
        returnButton.addActionListener(e -> saveLoanReturn());

        JButton clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.BOLD, 14));
        clearButton.setPreferredSize(new Dimension(100, 35));
        clearButton.addActionListener(e -> clearLoanReturnForm());

        buttonPanel.add(returnButton);
        buttonPanel.add(clearButton);

        // Table panel
        JPanel tablePanel = createLoanReturnTable();

        // Assemble section
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(255, 240, 240));
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        section.add(topPanel, BorderLayout.NORTH);
        section.add(tablePanel, BorderLayout.CENTER);

        return section;
    }

    private JPanel createLoanReturnTable() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Loan Return History"));
        tablePanel.setBackground(Color.WHITE);

        String[] columns = {"ID", "Party Name", "Amount", "Date", "Remarks"};
        loanReturnTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        loanReturnTable = new JTable(loanReturnTableModel);
        loanReturnTable.setFont(new Font("Monospaced", Font.PLAIN, 11));
        loanReturnTable.setRowHeight(23);
        loanReturnTable.setSelectionBackground(new Color(220, 220, 220));

        // Column widths
        loanReturnTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        loanReturnTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        loanReturnTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        loanReturnTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        loanReturnTable.getColumnModel().getColumn(4).setPreferredWidth(150);

        // Right align amount
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        loanReturnTable.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);

        JScrollPane scrollPane = new JScrollPane(loanReturnTable);

        // Delete button
        JPanel deletePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        deletePanel.setBackground(Color.WHITE);
        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.setFont(new Font("Arial", Font.BOLD, 12));
        deleteButton.setBackground(new Color(220, 50, 50));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.addActionListener(e -> deleteLoanReturn());
        deletePanel.add(deleteButton);

        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(deletePanel, BorderLayout.SOUTH);

        return tablePanel;
    }

    // ==================== LOAN TAKEN OPERATIONS ====================
    private void saveLoanTaken() {
        // Validate
        if (partyNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter party name!");
            partyNameField.requestFocus();
            return;
        }

        if (loanTakenAmountField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter loan amount!");
            loanTakenAmountField.requestFocus();
            return;
        }

        try {
            double amount = Double.parseDouble(loanTakenAmountField.getText().trim());
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "Amount must be greater than zero!");
                loanTakenAmountField.requestFocus();
                return;
            }

            // Create tables if needed
            createLoanTablesIfNeeded();

            // Insert loan taken
            String sql = "INSERT INTO loan_taken (loan_id, party_name, amount, loan_date, remarks, " +
                        "comp_code, created_by, created_date) " +
                        "VALUES (seq_loans.NEXTVAL, ?, ?, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, ?, SYSDATE)";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, partyNameField.getText().trim());
            stmt.setDouble(2, amount);
            stmt.setString(3, loanTakenDateField.getText().trim());
            stmt.setString(4, loanTakenRemarksField.getText().trim());
            stmt.setString(5, currentCompanyCode);
            stmt.setString(6, currentUsername);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this,
                    "Loan taken saved successfully!\n" +
                    "Party: " + partyNameField.getText() + "\n" +
                    "Amount: " + String.format("%.2f", amount) + "\n\n" +
                    "This amount has been added to cash balance.",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

                clearLoanTakenForm();
                loadLoanTakenData();
                loadPartyList();
            }
            stmt.close();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid amount format!");
            loanTakenAmountField.requestFocus();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error saving loan: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void loadLoanTakenData() {
        try {
            loanTakenTableModel.setRowCount(0);

            String sql = "SELECT loan_id, party_name, amount, loan_date, remarks " +
                        "FROM loan_taken " +
                        "WHERE comp_code = ? " +
                        "ORDER BY loan_date DESC, loan_id DESC";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("loan_id"));
                row.add(rs.getString("party_name"));
                row.add(String.format("%.2f", rs.getDouble("amount")));
                row.add(dateFormat.format(rs.getDate("loan_date")));
                row.add(rs.getString("remarks"));
                loanTakenTableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            // Table might not exist yet
            if (!ex.getMessage().contains("ORA-00942") && !ex.getMessage().contains("does not exist")) {
                JOptionPane.showMessageDialog(this, "Error loading loan data: " + ex.getMessage());
            }
        }
    }

    private void deleteLoanTaken() {
        int selectedRow = loanTakenTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a loan record to delete!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this loan record?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                int loanId = (Integer) loanTakenTableModel.getValueAt(selectedRow, 0);
                String sql = "DELETE FROM loan_taken WHERE loan_id = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, loanId);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Loan record deleted successfully!");
                    loadLoanTakenData();
                    loadPartyList();
                }
                stmt.close();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting loan: " + ex.getMessage());
            }
        }
    }

    private void clearLoanTakenForm() {
        partyNameField.setText("");
        loanTakenAmountField.setText("");
        loanTakenDateField.setText(dateFormat.format(new Date()));
        loanTakenRemarksField.setText("Loan Taken");
        partyNameField.requestFocus();
    }

    // ==================== LOAN RETURN OPERATIONS ====================
    private void loadPartyList() {
        try {
            partySelectionCombo.removeAllItems();

            String sql = "SELECT party_name, " +
                        "(SELECT COALESCE(SUM(amount), 0) FROM loan_taken WHERE party_name = lt.party_name AND comp_code = ?) - " +
                        "(SELECT COALESCE(SUM(amount), 0) FROM loan_return WHERE party_name = lt.party_name AND comp_code = ?) as outstanding " +
                        "FROM loan_taken lt " +
                        "WHERE comp_code = ? " +
                        "GROUP BY party_name " +
                        "HAVING (SELECT COALESCE(SUM(amount), 0) FROM loan_taken WHERE party_name = lt.party_name AND comp_code = ?) - " +
                        "       (SELECT COALESCE(SUM(amount), 0) FROM loan_return WHERE party_name = lt.party_name AND comp_code = ?) > 0 " +
                        "ORDER BY party_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, currentCompanyCode);
            stmt.setString(3, currentCompanyCode);
            stmt.setString(4, currentCompanyCode);
            stmt.setString(5, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String partyName = rs.getString("party_name");
                double outstanding = rs.getDouble("outstanding");
                partySelectionCombo.addItem(partyName + " - Outstanding: " + String.format("%.2f", outstanding));
            }

            rs.close();
            stmt.close();

            if (partySelectionCombo.getItemCount() > 0) {
                updateOutstandingLoan();
            } else {
                outstandingLoanLabel.setText("0.00");
            }

        } catch (SQLException ex) {
            // Table might not exist yet
            if (!ex.getMessage().contains("ORA-00942") && !ex.getMessage().contains("does not exist")) {
                System.out.println("Error loading party list: " + ex.getMessage());
            }
        }
    }

    private void updateOutstandingLoan() {
        String selectedItem = (String) partySelectionCombo.getSelectedItem();
        if (selectedItem == null || selectedItem.isEmpty()) {
            outstandingLoanLabel.setText("0.00");
            return;
        }

        // Extract party name (before " - Outstanding:")
        String partyName = selectedItem.split(" - Outstanding:")[0].trim();

        try {
            String sql = "SELECT " +
                        "(SELECT COALESCE(SUM(amount), 0) FROM loan_taken WHERE party_name = ? AND comp_code = ?) - " +
                        "(SELECT COALESCE(SUM(amount), 0) FROM loan_return WHERE party_name = ? AND comp_code = ?) as outstanding " +
                        "FROM DUAL";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, partyName);
            stmt.setString(2, currentCompanyCode);
            stmt.setString(3, partyName);
            stmt.setString(4, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double outstanding = rs.getDouble("outstanding");
                outstandingLoanLabel.setText(String.format("%.2f", outstanding));
            } else {
                outstandingLoanLabel.setText("0.00");
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            outstandingLoanLabel.setText("0.00");
        }
    }

    private void saveLoanReturn() {
        // Validate
        String selectedItem = (String) partySelectionCombo.getSelectedItem();
        if (selectedItem == null || selectedItem.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a party!");
            return;
        }

        if (loanReturnAmountField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter return amount!");
            loanReturnAmountField.requestFocus();
            return;
        }

        String partyName = selectedItem.split(" - Outstanding:")[0].trim();

        try {
            double returnAmount = Double.parseDouble(loanReturnAmountField.getText().trim());
            if (returnAmount <= 0) {
                JOptionPane.showMessageDialog(this, "Amount must be greater than zero!");
                loanReturnAmountField.requestFocus();
                return;
            }

            // Check outstanding
            double outstanding = Double.parseDouble(outstandingLoanLabel.getText());
            if (returnAmount > outstanding) {
                JOptionPane.showMessageDialog(this,
                    "Return amount cannot exceed outstanding loan!\n" +
                    "Outstanding: " + String.format("%.2f", outstanding),
                    "Invalid Amount",
                    JOptionPane.WARNING_MESSAGE);
                loanReturnAmountField.requestFocus();
                return;
            }

            // Create tables if needed
            createLoanTablesIfNeeded();

            // Insert loan return
            String sql = "INSERT INTO loan_return (return_id, party_name, amount, return_date, remarks, " +
                        "comp_code, created_by, created_date) " +
                        "VALUES (seq_loan_returns.NEXTVAL, ?, ?, TO_DATE(?, 'dd-MM-yyyy'), ?, ?, ?, SYSDATE)";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, partyName);
            stmt.setDouble(2, returnAmount);
            stmt.setString(3, loanReturnDateField.getText().trim());
            stmt.setString(4, loanReturnRemarksField.getText().trim());
            stmt.setString(5, currentCompanyCode);
            stmt.setString(6, currentUsername);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                double newOutstanding = outstanding - returnAmount;
                JOptionPane.showMessageDialog(this,
                    "Loan return saved successfully!\n" +
                    "Party: " + partyName + "\n" +
                    "Returned Amount: " + String.format("%.2f", returnAmount) + "\n" +
                    "Remaining Outstanding: " + String.format("%.2f", newOutstanding) + "\n\n" +
                    "This amount has been deducted from cash balance.",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

                clearLoanReturnForm();
                loadLoanReturnData();
                loadPartyList();
            }
            stmt.close();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid amount format!");
            loanReturnAmountField.requestFocus();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error saving loan return: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void loadLoanReturnData() {
        try {
            loanReturnTableModel.setRowCount(0);

            String sql = "SELECT return_id, party_name, amount, return_date, remarks " +
                        "FROM loan_return " +
                        "WHERE comp_code = ? " +
                        "ORDER BY return_date DESC, return_id DESC";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("return_id"));
                row.add(rs.getString("party_name"));
                row.add(String.format("%.2f", rs.getDouble("amount")));
                row.add(dateFormat.format(rs.getDate("return_date")));
                row.add(rs.getString("remarks"));
                loanReturnTableModel.addRow(row);
            }

            rs.close();
            stmt.close();

        } catch (SQLException ex) {
            // Table might not exist yet
            if (!ex.getMessage().contains("ORA-00942") && !ex.getMessage().contains("does not exist")) {
                JOptionPane.showMessageDialog(this, "Error loading return data: " + ex.getMessage());
            }
        }
    }

    private void deleteLoanReturn() {
        int selectedRow = loanReturnTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a return record to delete!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this return record?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                int returnId = (Integer) loanReturnTableModel.getValueAt(selectedRow, 0);
                String sql = "DELETE FROM loan_return WHERE return_id = ?";

                PreparedStatement stmt = connection.prepareStatement(sql);
                stmt.setInt(1, returnId);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Return record deleted successfully!");
                    loadLoanReturnData();
                    loadPartyList();
                }
                stmt.close();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error deleting return: " + ex.getMessage());
            }
        }
    }

    private void clearLoanReturnForm() {
        loanReturnAmountField.setText("");
        loanReturnDateField.setText(dateFormat.format(new Date()));
        loanReturnRemarksField.setText("Loan Returned");
        if (partySelectionCombo.getItemCount() > 0) {
            partySelectionCombo.setSelectedIndex(0);
        }
    }

    // ==================== DATABASE OPERATIONS ====================
    private void createLoanTablesIfNeeded() {
        try {
            DatabaseMetaData meta = connection.getMetaData();

            // Check loan_taken table
            ResultSet rs = meta.getTables(null, null, "LOAN_TAKEN", null);
            if (!rs.next()) {
                String createLoanTaken = "CREATE TABLE loan_taken (" +
                    "loan_id NUMBER PRIMARY KEY, " +
                    "party_name VARCHAR2(200) NOT NULL, " +
                    "amount NUMBER(15,2) NOT NULL, " +
                    "loan_date DATE NOT NULL, " +
                    "remarks VARCHAR2(500), " +
                    "comp_code VARCHAR2(20) NOT NULL, " +
                    "created_by VARCHAR2(50), " +
                    "created_date DATE DEFAULT SYSDATE)";

                Statement stmt = connection.createStatement();
                stmt.execute(createLoanTaken);
                stmt.close();
            }
            rs.close();

            // Check loan_return table
            rs = meta.getTables(null, null, "LOAN_RETURN", null);
            if (!rs.next()) {
                String createLoanReturn = "CREATE TABLE loan_return (" +
                    "return_id NUMBER PRIMARY KEY, " +
                    "party_name VARCHAR2(200) NOT NULL, " +
                    "amount NUMBER(15,2) NOT NULL, " +
                    "return_date DATE NOT NULL, " +
                    "remarks VARCHAR2(500), " +
                    "comp_code VARCHAR2(20) NOT NULL, " +
                    "created_by VARCHAR2(50), " +
                    "created_date DATE DEFAULT SYSDATE)";

                Statement stmt = connection.createStatement();
                stmt.execute(createLoanReturn);
                stmt.close();
            }
            rs.close();

            // Check sequences
            try {
                Statement stmt = connection.createStatement();
                stmt.execute("CREATE SEQUENCE seq_loans START WITH 1 INCREMENT BY 1");
                stmt.close();
            } catch (SQLException e) {
                // Sequence already exists
            }

            try {
                Statement stmt = connection.createStatement();
                stmt.execute("CREATE SEQUENCE seq_loan_returns START WITH 1 INCREMENT BY 1");
                stmt.close();
            } catch (SQLException e) {
                // Sequence already exists
            }

        } catch (SQLException ex) {
            System.out.println("Note: Tables may already exist: " + ex.getMessage());
        }
    }
}
