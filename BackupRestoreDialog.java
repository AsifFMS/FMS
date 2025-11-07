import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class BackupRestoreDialog extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private JTextArea logArea;
    private JButton backupButton, restoreButton, closeButton;
    private JProgressBar progressBar;

    public BackupRestoreDialog(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Backup & Restore - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeDialog();
    }

    private void initializeDialog() {
        setSize(700, 500);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Title Panel
        JPanel titlePanel = new JPanel();
        titlePanel.setBackground(new Color(52, 152, 219));
        JLabel titleLabel = new JLabel("Database Backup & Restore");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(Color.WHITE);
        titlePanel.add(titleLabel);

        // Info Panel
        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        infoPanel.add(new JLabel("Company: " + currentCompanyName + " (" + currentCompanyCode + ")"));
        infoPanel.add(new JLabel("Note: Backup creates SQL export file. Restore imports from SQL file."));

        // Log Area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Operation Log"));

        // Progress Bar
        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setVisible(false);

        // Buttons Panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        backupButton = new JButton("Backup Database");
        backupButton.setMnemonic(KeyEvent.VK_B);
        backupButton.setToolTipText("Alt+B to Backup");
        backupButton.setBackground(new Color(46, 204, 113));
        backupButton.setForeground(Color.WHITE);
        backupButton.setFocusPainted(false);

        restoreButton = new JButton("Restore Database");
        restoreButton.setMnemonic(KeyEvent.VK_R);
        restoreButton.setToolTipText("Alt+R to Restore");
        restoreButton.setBackground(new Color(241, 196, 15));
        restoreButton.setForeground(Color.WHITE);
        restoreButton.setFocusPainted(false);

        closeButton = new JButton("Close");
        closeButton.setMnemonic(KeyEvent.VK_C);
        closeButton.setToolTipText("Alt+C to Close");

        backupButton.addActionListener(e -> performBackup());
        restoreButton.addActionListener(e -> performRestore());
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(backupButton);
        buttonPanel.add(restoreButton);
        buttonPanel.add(closeButton);

        // Layout
        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        centerPanel.add(infoPanel, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(progressBar, BorderLayout.SOUTH);

        add(titlePanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        logMessage("Backup & Restore Dialog Ready.");
    }

    private void performBackup() {
        // Select backup location
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Backup File");

        // Generate default filename with timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String defaultFilename = "FMS_Backup_" + currentCompanyCode + "_" + sdf.format(new Date()) + ".sql";
        fileChooser.setSelectedFile(new File(defaultFilename));

        FileNameExtensionFilter filter = new FileNameExtensionFilter("SQL Files (*.sql)", "sql");
        fileChooser.setFileFilter(filter);

        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();

            // Ensure .sql extension
            final File backupFile;
            if (!selectedFile.getName().toLowerCase().endsWith(".sql")) {
                backupFile = new File(selectedFile.getAbsolutePath() + ".sql");
            } else {
                backupFile = selectedFile;
            }

            // Perform backup in background thread
            SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
                @Override
                protected Void doInBackground() throws Exception {
                    backupDatabase(backupFile);
                    return null;
                }

                @Override
                protected void process(java.util.List<String> chunks) {
                    for (String message : chunks) {
                        logMessage(message);
                    }
                }

                @Override
                protected void done() {
                    try {
                        get();
                        progressBar.setVisible(false);
                        backupButton.setEnabled(true);
                        restoreButton.setEnabled(true);
                        JOptionPane.showMessageDialog(BackupRestoreDialog.this,
                            "Backup completed successfully!\n\nFile: " + backupFile.getAbsolutePath(),
                            "Backup Successful", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception e) {
                        progressBar.setVisible(false);
                        backupButton.setEnabled(true);
                        restoreButton.setEnabled(true);
                        JOptionPane.showMessageDialog(BackupRestoreDialog.this,
                            "Backup failed: " + e.getMessage(),
                            "Backup Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };

            backupButton.setEnabled(false);
            restoreButton.setEnabled(false);
            progressBar.setVisible(true);
            progressBar.setIndeterminate(true);
            worker.execute();
        }
    }

    private void backupDatabase(File backupFile) throws Exception {
        logMessage("Starting backup to: " + backupFile.getAbsolutePath());

        try (PrintWriter writer = new PrintWriter(new FileWriter(backupFile))) {
            // Write header
            writer.println("-- FMS Database Backup");
            writer.println("-- Company: " + currentCompanyName + " (" + currentCompanyCode + ")");
            writer.println("-- Date: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            writer.println("-- Generated by FMS Backup System");
            writer.println();

            // Get all tables to backup
            String[] tables = {
                "COMPANIES", "USERS", "USER_PERMISSIONS", "CUSTOMERS", "SUPPLIERS",
                "CATEGORIES", "PRODUCTS", "EXPENSE_HEADS", "SALES_INVOICES",
                "SALES_INVOICE_ITEMS", "SALES_RETURNS", "SALES_RETURN_ITEMS",
                "PURCHASE_INVOICES", "PURCHASE_INVOICE_ITEMS", "PAYMENT_RECEIPTS",
                "SUPPLIER_PAYMENTS", "EXPENSES", "OPENING_CASH_BALANCE",
                "LOAN_TAKEN", "LOAN_RETURN", "CASH_BALANCE"
            };

            for (String tableName : tables) {
                try {
                    backupTable(writer, tableName);
                    logMessage("Backed up table: " + tableName);
                } catch (SQLException e) {
                    logMessage("Warning: Could not backup table " + tableName + " - " + e.getMessage());
                }
            }

            writer.println();
            writer.println("-- Backup completed");
            writer.println("COMMIT;");

            logMessage("Backup completed successfully!");
        }
    }

    private void backupTable(PrintWriter writer, String tableName) throws SQLException {
        writer.println();
        writer.println("-- Table: " + tableName);
        writer.println("-- =====================================");

        // Check if table has COMP_CODE column
        boolean hasCompCode = false;
        if (!tableName.equals("COMPANIES") && !tableName.equals("USERS") && !tableName.equals("USER_PERMISSIONS")) {
            try {
                DatabaseMetaData metaData = connection.getMetaData();
                ResultSet columns = metaData.getColumns(null, null, tableName, "COMP_CODE");
                hasCompCode = columns.next();
                columns.close();
            } catch (SQLException e) {
                // If can't check, assume no COMP_CODE
                hasCompCode = false;
            }
        }

        // Get table data
        String selectSql = "SELECT * FROM " + tableName;

        // Filter by company if table has comp_code column
        if (hasCompCode) {
            selectSql += " WHERE comp_code = '" + currentCompanyCode + "'";
        }

        Statement stmt = connection.createStatement();
        ResultSet rs = stmt.executeQuery(selectSql);
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();

        // Get column names
        StringBuilder columns = new StringBuilder();
        for (int i = 1; i <= columnCount; i++) {
            if (i > 1) columns.append(", ");
            columns.append(metaData.getColumnName(i));
        }

        int rowCount = 0;
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
        SimpleDateFormat timestampFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");

        while (rs.next()) {
            StringBuilder values = new StringBuilder();
            for (int i = 1; i <= columnCount; i++) {
                if (i > 1) values.append(", ");

                Object value = rs.getObject(i);
                int columnType = metaData.getColumnType(i);

                if (value == null) {
                    values.append("NULL");
                } else if (columnType == Types.DATE) {
                    // Format DATE columns with TO_DATE function
                    Date dateValue = rs.getDate(i);
                    values.append("TO_DATE('").append(dateFormat.format(dateValue))
                          .append("', 'dd-MM-yyyy')");
                } else if (columnType == Types.TIMESTAMP) {
                    // Format TIMESTAMP columns with TO_TIMESTAMP function
                    Timestamp tsValue = rs.getTimestamp(i);
                    values.append("TO_TIMESTAMP('").append(timestampFormat.format(tsValue))
                          .append("', 'dd-MM-yyyy HH24:MI:SS')");
                } else if (value instanceof String) {
                    values.append("'").append(value.toString().replace("'", "''")).append("'");
                } else {
                    values.append(value.toString());
                }
            }

            writer.println("INSERT INTO " + tableName + " (" + columns + ") VALUES (" + values + ");");
            rowCount++;
        }

        writer.println("-- " + rowCount + " rows");
        rs.close();
        stmt.close();
    }

    private void performRestore() {
        // Ask user what to do with existing data
        String[] options = {"Clear & Restore", "Skip Duplicates", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this,
            "How would you like to restore?\n\n" +
            "Clear & Restore: Delete all existing data for this company, then restore backup\n" +
            "Skip Duplicates: Keep existing data, add new records only (recommended)\n\n" +
            "WARNING: It is recommended to backup current data first!",
            "Restore Options",
            JOptionPane.YES_NO_CANCEL_OPTION,
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[1]);

        if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
            return; // User cancelled
        }

        final boolean clearExisting = (choice == 0);

        // Select restore file
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Backup File to Restore");
        FileNameExtensionFilter filter = new FileNameExtensionFilter("SQL Files (*.sql)", "sql");
        fileChooser.setFileFilter(filter);

        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            final File restoreFile = fileChooser.getSelectedFile();

            // Perform restore in background thread
            SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
                @Override
                protected Void doInBackground() throws Exception {
                    restoreDatabase(restoreFile, clearExisting);
                    return null;
                }

                @Override
                protected void process(java.util.List<String> chunks) {
                    for (String message : chunks) {
                        logMessage(message);
                    }
                }

                @Override
                protected void done() {
                    try {
                        get();
                        progressBar.setVisible(false);
                        backupButton.setEnabled(true);
                        restoreButton.setEnabled(true);
                        JOptionPane.showMessageDialog(BackupRestoreDialog.this,
                            "Restore completed successfully!\n\nPlease restart the application.",
                            "Restore Successful", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception e) {
                        progressBar.setVisible(false);
                        backupButton.setEnabled(true);
                        restoreButton.setEnabled(true);

                        // Try to rollback on error
                        try {
                            if (!connection.getAutoCommit()) {
                                connection.rollback();
                                logMessage("Transaction rolled back due to error");
                            }
                        } catch (SQLException ex) {
                            logMessage("Error during rollback: " + ex.getMessage());
                        }

                        JOptionPane.showMessageDialog(BackupRestoreDialog.this,
                            "Restore failed: " + e.getMessage() + "\n\nTransaction has been rolled back.",
                            "Restore Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };

            backupButton.setEnabled(false);
            restoreButton.setEnabled(false);
            progressBar.setVisible(true);
            progressBar.setIndeterminate(true);
            worker.execute();
        }
    }

    private void restoreDatabase(File restoreFile, boolean clearExisting) throws Exception {
        logMessage("Starting restore from: " + restoreFile.getAbsolutePath());
        logMessage("Mode: " + (clearExisting ? "Clear & Restore" : "Skip Duplicates"));

        // Save original auto-commit state
        boolean originalAutoCommit = true;
        try {
            originalAutoCommit = connection.getAutoCommit();
            logMessage("Original auto-commit state: " + originalAutoCommit);
        } catch (SQLException e) {
            logMessage("Warning: Could not get auto-commit state: " + e.getMessage());
        }

        try {
            // Disable auto-commit for transaction management
            if (originalAutoCommit) {
                try {
                    connection.setAutoCommit(false);
                    logMessage("Auto-commit disabled for restore operation");

                    // Verify it was actually disabled
                    boolean currentState = connection.getAutoCommit();
                    if (currentState) {
                        throw new SQLException("Failed to disable auto-commit. Current state is still: " + currentState);
                    }
                } catch (SQLException e) {
                    logMessage("ERROR: Could not disable auto-commit: " + e.getMessage());
                    throw new Exception("Cannot proceed with restore. Auto-commit must be disabled for transaction safety.", e);
                }
            } else {
                logMessage("Auto-commit already disabled");
            }

            // Clear existing data if requested
            if (clearExisting) {
                logMessage("");
                logMessage("Clearing existing data for company: " + currentCompanyCode);
                clearExistingData();
                logMessage("Existing data cleared successfully");
                logMessage("");
            }

            try (BufferedReader reader = new BufferedReader(new FileReader(restoreFile))) {
                Statement stmt = connection.createStatement();
                String line;
                StringBuilder sqlCommand = new StringBuilder();
                int lineCount = 0;
                int successCount = 0;
                int duplicateCount = 0;
                int dateErrorCount = 0;
                int otherErrorCount = 0;

                while ((line = reader.readLine()) != null) {
                    lineCount++;
                    line = line.trim();

                    // Skip comments and empty lines
                    if (line.startsWith("--") || line.isEmpty()) {
                        continue;
                    }

                    // Skip COMMIT statements in the SQL file
                    if (line.equalsIgnoreCase("COMMIT;")) {
                        continue;
                    }

                    sqlCommand.append(line);

                    // If line ends with semicolon, execute the command
                    if (line.endsWith(";")) {
                        try {
                            String sql = sqlCommand.toString();
                            sql = sql.substring(0, sql.length() - 1); // Remove semicolon
                            stmt.executeUpdate(sql);
                            successCount++;

                            if (successCount % 100 == 0) {
                                logMessage("Inserted " + successCount + " records...");
                            }
                        } catch (SQLException e) {
                            // Categorize the error
                            if (e.getErrorCode() == 1) {
                                // ORA-00001: unique constraint violated (duplicate)
                                duplicateCount++;
                                if (duplicateCount <= 5) {
                                    logMessage("Line " + lineCount + ": Skipped duplicate entry");
                                } else if (duplicateCount == 6) {
                                    logMessage("(Suppressing further duplicate messages...)");
                                }
                            } else if (e.getErrorCode() == 1861) {
                                // ORA-01861: date format error
                                dateErrorCount++;
                                logMessage("Line " + lineCount + ": Date format error - " + e.getMessage());
                            } else {
                                otherErrorCount++;
                                logMessage("Line " + lineCount + ": " + e.getMessage());
                            }
                        }
                        sqlCommand = new StringBuilder();
                    } else {
                        sqlCommand.append(" ");
                    }
                }

                stmt.close();

                // Commit the transaction only if auto-commit was disabled
                if (!connection.getAutoCommit()) {
                    logMessage("");
                    logMessage("Committing transaction...");
                    connection.commit();
                    logMessage("Transaction committed successfully");
                } else {
                    logMessage("WARNING: Auto-commit is enabled, changes auto-committed");
                }

                logMessage("");
                logMessage("==============================================");
                logMessage("RESTORE COMPLETED");
                logMessage("==============================================");
                logMessage("Successfully inserted: " + successCount + " records");
                if (duplicateCount > 0) {
                    logMessage("Duplicates skipped:    " + duplicateCount + " records");
                }
                if (dateErrorCount > 0) {
                    logMessage("Date format errors:    " + dateErrorCount + " records");
                }
                if (otherErrorCount > 0) {
                    logMessage("Other errors:          " + otherErrorCount + " records");
                }
                logMessage("==============================================");
            }
        } catch (Exception e) {
            // Rollback on any error
            logMessage("ERROR: " + e.getMessage());
            try {
                if (!connection.getAutoCommit()) {
                    connection.rollback();
                    logMessage("Transaction rolled back");
                }
            } catch (SQLException ex) {
                logMessage("Error during rollback: " + ex.getMessage());
            }
            throw e; // Re-throw to be caught by SwingWorker
        } finally {
            // Restore original auto-commit state only if we changed it
            if (originalAutoCommit) {
                try {
                    boolean currentState = connection.getAutoCommit();
                    if (!currentState) {
                        connection.setAutoCommit(true);
                        logMessage("Auto-commit restored to: true");
                    } else {
                        logMessage("Auto-commit already restored to: true");
                    }
                } catch (SQLException e) {
                    logMessage("Warning: Could not restore auto-commit state: " + e.getMessage());
                }
            }
        }
    }

    private void clearExistingData() throws SQLException {
        // Delete data in reverse order (respecting foreign key constraints)
        String[] tables = {
            "SALES_INVOICE_ITEMS", "SALES_INVOICES",
            "SALES_RETURN_ITEMS", "SALES_RETURNS",
            "PURCHASE_INVOICE_ITEMS", "PURCHASE_INVOICES",
            "PAYMENT_RECEIPTS", "SUPPLIER_PAYMENTS",
            "EXPENSES", "EXPENSE_HEADS",
            "PRODUCTS", "CATEGORIES",
            "OPENING_CASH_BALANCE", "CASH_BALANCE",
            "LOAN_TAKEN", "LOAN_RETURN",
            "CUSTOMERS", "SUPPLIERS"
        };

        Statement stmt = connection.createStatement();
        int totalDeleted = 0;

        for (String table : tables) {
            try {
                // Check if table has COMP_CODE column
                boolean hasCompCode = false;
                if (!table.equals("COMPANIES") && !table.equals("USERS") && !table.equals("USER_PERMISSIONS")) {
                    try {
                        DatabaseMetaData metaData = connection.getMetaData();
                        ResultSet columns = metaData.getColumns(null, null, table, "COMP_CODE");
                        hasCompCode = columns.next();
                        columns.close();
                    } catch (SQLException e) {
                        hasCompCode = false;
                    }
                }

                // Delete with company filter if applicable
                String deleteSql;
                if (hasCompCode) {
                    deleteSql = "DELETE FROM " + table + " WHERE comp_code = '" + currentCompanyCode + "'";
                } else {
                    // Skip tables without company code (like COMPANIES, USERS)
                    continue;
                }

                int deleted = stmt.executeUpdate(deleteSql);
                if (deleted > 0) {
                    logMessage("  Deleted " + deleted + " records from " + table);
                    totalDeleted += deleted;
                }
            } catch (SQLException e) {
                // Table may not exist, that's ok
                logMessage("  Skipped " + table + " (table may not exist)");
            }
        }

        stmt.close();
        logMessage("Total records deleted: " + totalDeleted);
    }

    private void logMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
            logArea.append("[" + sdf.format(new Date()) + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
}
