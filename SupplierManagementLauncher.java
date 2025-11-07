import javax.swing.*;
import java.awt.*;
import java.sql.*;

/**
 * Standalone Launcher for Supplier Payment and Ledger Forms
 *
 * Use this to test the new supplier features independently
 * until MainWindow is recompiled with the new menu items.
 */
public class SupplierManagementLauncher extends JFrame {
    private Connection connection;
    private String currentCompanyCode = "COMP1"; // Default company
    private String currentCompanyName = "Test Company";
    private String currentUsername = "admin";

    public SupplierManagementLauncher() {
        super("Supplier Management - Launcher");

        // Connect to database
        connectToDatabase();

        // Create UI
        setSize(500, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        createUI();
    }

    private void connectToDatabase() {
        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            String url = "jdbc:oracle:thin:@localhost:1521:XE";
            String username = "C##FMS_OWNER";
            String password = "user";

            connection = DriverManager.getConnection(url, username, password);
            System.out.println("✓ Database connected successfully!");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Database connection failed: " + e.getMessage(),
                "Connection Error",
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            System.exit(1);
        }
    }

    private void createUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(20, 20));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        mainPanel.setBackground(new Color(240, 240, 245));

        // Title
        JLabel titleLabel = new JLabel("Supplier Management System", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(new Color(50, 50, 100));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Buttons panel
        JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 10, 15));
        buttonPanel.setBackground(new Color(240, 240, 245));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));

        // Company selector
        JPanel companyPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        companyPanel.setBackground(new Color(240, 240, 245));
        companyPanel.add(new JLabel("Company:"));
        JComboBox<String> companyCombo = new JComboBox<>();
        loadCompanies(companyCombo);
        companyCombo.addActionListener(e -> {
            String selected = (String) companyCombo.getSelectedItem();
            if (selected != null) {
                String[] parts = selected.split(" - ");
                currentCompanyCode = parts[0];
                currentCompanyName = parts.length > 1 ? parts[1] : parts[0];
            }
        });
        companyPanel.add(companyCombo);
        buttonPanel.add(companyPanel);

        // Supplier Payment button
        JButton paymentButton = new JButton("Supplier Payment");
        paymentButton.setFont(new Font("Arial", Font.BOLD, 16));
        paymentButton.setBackground(new Color(50, 150, 50));
        paymentButton.setForeground(Color.WHITE);
        paymentButton.setFocusPainted(false);
        paymentButton.addActionListener(e -> openSupplierPaymentForm());
        buttonPanel.add(paymentButton);

        // Supplier Ledger button
        JButton ledgerButton = new JButton("Supplier Ledger");
        ledgerButton.setFont(new Font("Arial", Font.BOLD, 16));
        ledgerButton.setBackground(new Color(50, 100, 200));
        ledgerButton.setForeground(Color.WHITE);
        ledgerButton.setFocusPainted(false);
        ledgerButton.addActionListener(e -> openSupplierLedger());
        buttonPanel.add(ledgerButton);

        // Exit button
        JButton exitButton = new JButton("Exit");
        exitButton.setFont(new Font("Arial", Font.BOLD, 16));
        exitButton.setBackground(new Color(200, 50, 50));
        exitButton.setForeground(Color.WHITE);
        exitButton.setFocusPainted(false);
        exitButton.addActionListener(e -> {
            try {
                if (connection != null) connection.close();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            System.exit(0);
        });
        buttonPanel.add(exitButton);

        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        // Info panel
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        infoPanel.setBackground(new Color(240, 240, 245));
        JLabel infoLabel = new JLabel("User: " + currentUsername);
        infoLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        infoPanel.add(infoLabel);
        mainPanel.add(infoPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void loadCompanies(JComboBox<String> combo) {
        try {
            String sql = "SELECT comp_code, company_name FROM companies ORDER BY company_name";
            Statement stmt = connection.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            while (rs.next()) {
                String compCode = rs.getString("comp_code");
                String compName = rs.getString("company_name");
                combo.addItem(compCode + " - " + compName);

                // Set first as default
                if (combo.getItemCount() == 1) {
                    currentCompanyCode = compCode;
                    currentCompanyName = compName;
                }
            }

            rs.close();
            stmt.close();

            if (combo.getItemCount() == 0) {
                combo.addItem("COMP1 - Default Company");
            }

        } catch (SQLException e) {
            System.err.println("Error loading companies: " + e.getMessage());
            combo.addItem("COMP1 - Default Company");
        }
    }

    private void openSupplierPaymentForm() {
        SupplierPaymentForm paymentForm = new SupplierPaymentForm(
            this, connection, currentCompanyCode, currentUsername, currentCompanyName
        );
        paymentForm.setVisible(true);
    }

    private void openSupplierLedger() {
        SupplierLedgerForm ledgerForm = new SupplierLedgerForm(
            this, connection, currentCompanyCode, currentUsername, currentCompanyName
        );
        ledgerForm.setVisible(true);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            SupplierManagementLauncher launcher = new SupplierManagementLauncher();
            launcher.setVisible(true);
        });
    }
}
