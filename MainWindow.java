import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class MainWindow extends JFrame {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;
    private PermissionManager permissionManager;
    
    // Menu item declarations as instance variables
    private JMenuItem createCustomer;
    private JMenuItem createSupplier;
    private JMenuItem createCompany;
    private JMenuItem addCategory;
    private JMenuItem addProduct;
    private JMenuItem addExpenseHead;
    private JMenuItem manageUsers;
    private JMenuItem salesInvoice;
    private JMenuItem purchaseInvoice;
    private JMenuItem salesReturn;
    private JMenuItem cashReceipt;
    private JMenuItem supplierPayment;
    private JMenuItem expenseVoucher;
    private JMenuItem openingCashBalance;
    private JMenuItem loanEntry;
    private JMenuItem discountVouchers;
    private JMenuItem customerLedger;
    private JMenuItem supplierLedger;
    private JMenuItem productLedger;
    private JMenuItem accountsReceivable;
    private JMenuItem stockReport;
    private JMenuItem salesReport;
    private JMenuItem secondarySalesReport;
    private JMenuItem stockClosingReport;
    private JMenuItem cashBalanceSheet;
    private JMenuItem voucherFilter;

    // Quick Action Buttons as instance variables
    private JButton quickCustomerBtn;
    private JButton quickInvoiceBtn;
    private JButton quickProductBtn;
    private JButton quickReceiptBtn;

    public MainWindow() {
        initializeDB();
        showStartupDialog();
        if (currentCompanyCode != null && currentUsername != null) {
            createMainWindow();
            updateMenuPermissions();
        } else {
            System.exit(0);
        }
    }
    
    private void initializeDB() {
        try {
            // FIXED: Correct Oracle JDBC driver class name
            Class.forName("oracle.jdbc.OracleDriver");
            
            // Database connection URL
            String url = "jdbc:oracle:thin:@localhost:1521:XE";
            String username = "C##FMS_OWNER";
            String password = "user"; // Replace with actual password
            
            connection = DriverManager.getConnection(url, username, password);
            System.out.println("Database connected successfully!");
            
            // Initialize permission manager after successful connection
            this.permissionManager = new PermissionManager(connection);
            
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null, 
                "Oracle JDBC Driver not found!\n" +
                "Make sure ojdbc11.jar is in your classpath.\n" +
                "Error: " + e.getMessage());
            System.exit(1);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, 
                "Database connection failed!\n" +
                "URL: jdbc:oracle:thin:@localhost:1521:XE\n" +
                "User: C##FMS_OWNER\n" +
                "Error: " + e.getMessage() + "\n\n" +
                "Please check:\n" +
                "• Oracle Database is running\n" +
                "• Listener is active\n" +
                "• Username/password is correct\n" +
                "• Database instance is accessible");
            System.exit(1);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, 
                "Unexpected error during database connection: " + e.getMessage());
            System.exit(1);
        }
    }
    
    private void updateMenuPermissions() {
        try {
            // Master Data Menu Items - Updated to use new form-based permissions
            createCustomer.setEnabled(permissionManager.hasPermission(currentUsername, "access_customer"));
            createSupplier.setEnabled(permissionManager.hasPermission(currentUsername, "access_supplier"));
            createCompany.setEnabled(permissionManager.hasPermission(currentUsername, "access_company"));
            addCategory.setEnabled(permissionManager.hasPermission(currentUsername, "access_category"));
            addProduct.setEnabled(permissionManager.hasPermission(currentUsername, "access_product"));
            addExpenseHead.setEnabled(permissionManager.hasPermission(currentUsername, "access_expense_head"));
            manageUsers.setEnabled(permissionManager.hasPermission(currentUsername, "access_user_management"));

            // Transactions Menu Items - Updated to use new form-based permissions
            salesInvoice.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_invoice"));
            purchaseInvoice.setEnabled(permissionManager.hasPermission(currentUsername, "access_purchase_invoice"));
            salesReturn.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_return"));
            cashReceipt.setEnabled(permissionManager.hasPermission(currentUsername, "access_cash_receipts"));
            supplierPayment.setEnabled(permissionManager.hasPermission(currentUsername, "access_supplier_payment"));
            expenseVoucher.setEnabled(permissionManager.hasPermission(currentUsername, "access_expense"));
            openingCashBalance.setEnabled(permissionManager.hasPermission(currentUsername, "access_opening_cash_balance"));
            loanEntry.setEnabled(permissionManager.hasPermission(currentUsername, "access_loan_entry"));
            discountVouchers.setEnabled(permissionManager.hasPermission(currentUsername, "access_discount_vouchers"));

            // Reports Menu Items - Updated to use new form-based permissions
            customerLedger.setEnabled(permissionManager.hasPermission(currentUsername, "access_supplier_ledger"));
            supplierLedger.setEnabled(permissionManager.hasPermission(currentUsername, "access_supplier_ledger"));
            productLedger.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            accountsReceivable.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            stockReport.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            salesReport.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            secondarySalesReport.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            stockClosingReport.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            cashBalanceSheet.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));
            voucherFilter.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_report"));

            // Quick Action Buttons - Direct button reference approach
            quickCustomerBtn.setEnabled(permissionManager.hasPermission(currentUsername, "access_customer"));
            quickInvoiceBtn.setEnabled(permissionManager.hasPermission(currentUsername, "access_sales_invoice"));
            quickProductBtn.setEnabled(permissionManager.hasPermission(currentUsername, "access_product"));
            quickReceiptBtn.setEnabled(permissionManager.hasPermission(currentUsername, "access_cash_receipts"));
            
        } catch (Exception ex) {
            System.err.println("Error updating menu permissions: " + ex.getMessage());
        }
    }

    private void showStartupDialog() {
        StartupDialog startupDialog = new StartupDialog(this, connection);
        startupDialog.setVisible(true);
        currentCompanyCode = startupDialog.getSelectedCompanyCode();
        currentUsername = startupDialog.getSelectedUsername();

        // Load company name from database
        loadCompanyName();
    }

    private void loadCompanyName() {
        try {
            String sql = "SELECT company_name FROM companies WHERE comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentCompanyName = rs.getString("COMPANY_NAME");
            } else {
                currentCompanyName = currentCompanyCode; // Fallback to code if name not found
            }

            rs.close();
            stmt.close();
        } catch (SQLException e) {
            System.err.println("Error loading company name: " + e.getMessage());
            currentCompanyName = currentCompanyCode; // Fallback to code on error
        }
    }

    private void createMainWindow() {
        setTitle("FMS - " + currentCompanyName + " | User: " + currentUsername + " | Developed by: ASIF RAZA");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 700);
        setLocationRelativeTo(null);
        
        // Create Menu Bar
        JMenuBar menuBar = createMenuBar();
        setJMenuBar(menuBar);
        
        // Create main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(240, 245, 250));
        
        // Welcome panel with company info
        JPanel welcomePanel = new JPanel(new GridLayout(6, 1));
        welcomePanel.setBackground(new Color(240, 245, 250));
        welcomePanel.setBorder(BorderFactory.createEmptyBorder(50, 50, 50, 50));

        JLabel welcomeLabel = new JLabel("Financial Management System", JLabel.CENTER);
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 32));
        welcomeLabel.setForeground(new Color(0, 51, 102));

        JLabel companyLabel = new JLabel("Company: " + currentCompanyName, JLabel.CENTER);
        companyLabel.setFont(new Font("Arial", Font.BOLD, 18));
        companyLabel.setForeground(new Color(0, 102, 0));

        JLabel userLabel = new JLabel("User: " + currentUsername, JLabel.CENTER);
        userLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        JLabel dbInfoLabel = new JLabel("Connected to: Oracle XE - C##FMS_OWNER", JLabel.CENTER);
        dbInfoLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        JLabel statusLabel = new JLabel("Status: System Ready", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(new Color(0, 128, 0));

        JLabel developerLabel = new JLabel("Developed by: ASIF RAZA", JLabel.CENTER);
        developerLabel.setFont(new Font("Arial", Font.BOLD, 14));
        developerLabel.setForeground(new Color(51, 51, 153));

        welcomePanel.add(welcomeLabel);
        welcomePanel.add(companyLabel);
        welcomePanel.add(userLabel);
        welcomePanel.add(dbInfoLabel);
        welcomePanel.add(statusLabel);
        welcomePanel.add(developerLabel);
        
        mainPanel.add(welcomePanel, BorderLayout.CENTER);
        
        // Quick actions panel
        JPanel quickActionsPanel = new JPanel(new FlowLayout());
        quickActionsPanel.setBackground(new Color(220, 230, 240));
        quickActionsPanel.setBorder(BorderFactory.createTitledBorder("Quick Actions"));

        quickCustomerBtn = new JButton("Add Customer");
        quickInvoiceBtn = new JButton("Create Invoice");
        quickProductBtn = new JButton("Add Product");
        quickReceiptBtn = new JButton("Cash Receipt");
        JButton exitBtn = new JButton("Exit");

        // Style the exit button
        exitBtn.setBackground(new Color(220, 53, 69));
        exitBtn.setForeground(Color.WHITE);
        exitBtn.setFocusPainted(false);

        quickActionsPanel.add(quickCustomerBtn);
        quickActionsPanel.add(quickInvoiceBtn);
        quickActionsPanel.add(quickProductBtn);
        quickActionsPanel.add(quickReceiptBtn);
        quickActionsPanel.add(exitBtn);

        mainPanel.add(quickActionsPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Add action listeners
        quickCustomerBtn.addActionListener(e -> openCustomerForm());
        quickInvoiceBtn.addActionListener(e -> openSalesInvoiceForm());
        quickProductBtn.addActionListener(e -> openProductForm());
        quickReceiptBtn.addActionListener(e -> openCashReceiptsForm());
        exitBtn.addActionListener(e -> exitApplication());
    }
    
    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        // File Menu
        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);

        JMenuItem backupRestoreMenuItem = new JMenuItem("Backup & Restore");
        backupRestoreMenuItem.setMnemonic(KeyEvent.VK_B);
        backupRestoreMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_K, KeyEvent.ALT_DOWN_MASK));
        backupRestoreMenuItem.addActionListener(e -> openBackupRestore());

        JMenuItem exitMenuItem = new JMenuItem("Exit");
        exitMenuItem.setMnemonic(KeyEvent.VK_X);
        exitMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, KeyEvent.ALT_DOWN_MASK));
        exitMenuItem.addActionListener(e -> exitApplication());

        fileMenu.add(backupRestoreMenuItem);
        fileMenu.addSeparator();
        fileMenu.add(exitMenuItem);

        // Master Data Menu
        JMenu masterMenu = new JMenu("Master Data");
        masterMenu.setMnemonic(KeyEvent.VK_M);

        createCustomer = new JMenuItem("Create Customer");
        createCustomer.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.ALT_DOWN_MASK));

        createSupplier = new JMenuItem("Create Supplier");
        createSupplier.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, KeyEvent.ALT_DOWN_MASK));

        createCompany = new JMenuItem("Create Company");
        createCompany.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, KeyEvent.ALT_DOWN_MASK));

        addCategory = new JMenuItem("Add Category");
        addCategory.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, KeyEvent.ALT_DOWN_MASK));

        addProduct = new JMenuItem("Add Product");
        addProduct.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, KeyEvent.ALT_DOWN_MASK));

        addExpenseHead = new JMenuItem("Add Expense Head");
        addExpenseHead.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.ALT_DOWN_MASK));

        manageUsers = new JMenuItem("Manage Users");
        manageUsers.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, KeyEvent.ALT_DOWN_MASK | KeyEvent.SHIFT_DOWN_MASK));

        masterMenu.add(createCustomer);
        masterMenu.add(createSupplier);
        masterMenu.add(createCompany);
        masterMenu.add(addCategory);
        masterMenu.add(addProduct);
        masterMenu.add(addExpenseHead);
        masterMenu.add(manageUsers);
        
        // Transactions Menu
        JMenu transactionMenu = new JMenu("Transactions");
        transactionMenu.setMnemonic(KeyEvent.VK_T);

        salesInvoice = new JMenuItem("Sales Invoice");
        salesInvoice.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, KeyEvent.ALT_DOWN_MASK));

        purchaseInvoice = new JMenuItem("Purchase Invoice");
        purchaseInvoice.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, KeyEvent.ALT_DOWN_MASK | KeyEvent.SHIFT_DOWN_MASK));

        salesReturn = new JMenuItem("Sales Return");
        salesReturn.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, KeyEvent.ALT_DOWN_MASK));

        cashReceipt = new JMenuItem("Cash Receipt");
        cashReceipt.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_H, KeyEvent.ALT_DOWN_MASK));

        supplierPayment = new JMenuItem("Supplier Payment");
        supplierPayment.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, KeyEvent.ALT_DOWN_MASK));

        expenseVoucher = new JMenuItem("Expense Voucher");
        expenseVoucher.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.ALT_DOWN_MASK));

        openingCashBalance = new JMenuItem("Opening Cash Balance");
        openingCashBalance.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, KeyEvent.ALT_DOWN_MASK));

        loanEntry = new JMenuItem("Loan Entry");
        loanEntry.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, KeyEvent.ALT_DOWN_MASK));

        discountVouchers = new JMenuItem("Discount Vouchers");
        discountVouchers.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, KeyEvent.ALT_DOWN_MASK));

        transactionMenu.add(salesInvoice);
        transactionMenu.add(purchaseInvoice);
        transactionMenu.add(salesReturn);
        transactionMenu.add(cashReceipt);
        transactionMenu.add(supplierPayment);
        transactionMenu.add(expenseVoucher);
        transactionMenu.add(openingCashBalance);
        transactionMenu.add(loanEntry);
        transactionMenu.add(discountVouchers);

        // Reports Menu
        JMenu reportsMenu = new JMenu("Reports");
        reportsMenu.setMnemonic(KeyEvent.VK_R);

        customerLedger = new JMenuItem("Customer Ledger");
        customerLedger.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_1, KeyEvent.ALT_DOWN_MASK));

        supplierLedger = new JMenuItem("Supplier Ledger");
        supplierLedger.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_2, KeyEvent.ALT_DOWN_MASK));

        productLedger = new JMenuItem("Product Ledger");
        productLedger.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_3, KeyEvent.ALT_DOWN_MASK));

        accountsReceivable = new JMenuItem("Accounts Receivable");
        accountsReceivable.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_4, KeyEvent.ALT_DOWN_MASK));

        stockReport = new JMenuItem("Stock Report");
        stockReport.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_5, KeyEvent.ALT_DOWN_MASK));

        salesReport = new JMenuItem("Sales Report");
        salesReport.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_6, KeyEvent.ALT_DOWN_MASK));

        secondarySalesReport = new JMenuItem("Secondary Sales Report");
        secondarySalesReport.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_7, KeyEvent.ALT_DOWN_MASK));

        stockClosingReport = new JMenuItem("Stock Closing Report");
        stockClosingReport.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_8, KeyEvent.ALT_DOWN_MASK));

        cashBalanceSheet = new JMenuItem("Cash Balance Sheet");
        cashBalanceSheet.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_9, KeyEvent.ALT_DOWN_MASK));

        voucherFilter = new JMenuItem("Voucher Filter");
        voucherFilter.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_0, KeyEvent.ALT_DOWN_MASK));

        reportsMenu.add(customerLedger);
        reportsMenu.add(supplierLedger);
        reportsMenu.add(productLedger);
        reportsMenu.add(accountsReceivable);
        reportsMenu.add(stockReport);
        reportsMenu.add(salesReport);
        reportsMenu.add(secondarySalesReport);
        reportsMenu.add(stockClosingReport);
        reportsMenu.add(cashBalanceSheet);
        reportsMenu.addSeparator();
        reportsMenu.add(voucherFilter);
        
        menuBar.add(fileMenu);
        menuBar.add(masterMenu);
        menuBar.add(transactionMenu);
        menuBar.add(reportsMenu);
        
        // Add action listeners
        createCustomer.addActionListener(e -> openCustomerForm());
        createSupplier.addActionListener(e -> openSupplierForm());
        createCompany.addActionListener(e -> openCompanyForm());
        addCategory.addActionListener(e -> openCategoryForm());
        addProduct.addActionListener(e -> openProductForm());
        addExpenseHead.addActionListener(e -> openExpenseHeadForm());
        salesInvoice.addActionListener(e -> openSalesInvoiceForm());
        manageUsers.addActionListener(e -> openUserManagement());
        cashReceipt.addActionListener(e -> openCashReceiptsForm());
        customerLedger.addActionListener(e -> openCustomerLedger());
        productLedger.addActionListener(e -> openProductLedger());
        accountsReceivable.addActionListener(e -> openAccountsReceivable());
        stockReport.addActionListener(e -> openStockReport());
        salesReport.addActionListener(e -> openSalesReport());
        secondarySalesReport.addActionListener(e -> openSecondarySalesReport());
        stockClosingReport.addActionListener(e -> openStockClosingReport());
        cashBalanceSheet.addActionListener(e -> openCashBalanceSheet());
        voucherFilter.addActionListener(e -> openVoucherFilter());

        purchaseInvoice.addActionListener(e -> openPurchaseInvoiceForm());
        salesReturn.addActionListener(e -> openSalesReturnForm());
        supplierPayment.addActionListener(e -> openSupplierPaymentForm());
        expenseVoucher.addActionListener(e -> openExpenseForm());
        openingCashBalance.addActionListener(e -> openOpeningCashBalanceForm());
        loanEntry.addActionListener(e -> openLoanEntryForm());
        discountVouchers.addActionListener(e -> openDiscountVouchersForm());
        supplierLedger.addActionListener(e -> openSupplierLedger());

        return menuBar;
    }

    private void openSalesReport() {
        SalesReportForm salesReportForm = new SalesReportForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        salesReportForm.setVisible(true);
    }

    private void showComingSoon(String feature) {
        JOptionPane.showMessageDialog(this,
            feature + " - Coming in Phase 2!\n\n" +
            "Phase 1 Complete: Company Selection\n" +
            "Phase 2: Customer & Product Forms\n" +
            "Phase 3: Invoice & Transactions\n" +
            "Phase 4: Reports & Printing",
            "Feature in Development",
            JOptionPane.INFORMATION_MESSAGE);
    }

    private void openUserManagement() {
        UserManagementForm userForm = new UserManagementForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        userForm.setVisible(true);
    }

    private void openCustomerLedger() {
        CustomerLedgerReport ledgerReport = new CustomerLedgerReport(this, connection, currentCompanyCode, currentCompanyName);
        ledgerReport.setVisible(true);
    }

    private void openProductLedger() {
        ProductLedgerReport productLedgerReport = new ProductLedgerReport(this, connection, currentCompanyCode, currentCompanyName);
        productLedgerReport.setVisible(true);
    }

    private void openAccountsReceivable() {
        AccountsReceivableReport arReport = new AccountsReceivableReport(this, connection, currentCompanyCode, currentCompanyName);
        arReport.setVisible(true);
    }

    private void openStockReport() {
        StockReport stockReport = new StockReport(this, connection, currentCompanyCode, currentCompanyName);
        stockReport.setVisible(true);
    }

    private void openSecondarySalesReport() {
        SecondarySalesReport secondaryReport = new SecondarySalesReport(this, connection, currentCompanyCode, currentCompanyName);
        secondaryReport.setVisible(true);
    }

    private void openStockClosingReport() {
        StockClosingReport stockClosingReport = new StockClosingReport(this, connection, currentCompanyCode, currentCompanyName);
        stockClosingReport.setVisible(true);
    }

    private void openSalesInvoiceForm() {
        SalesInvoiceForm salesForm = new SalesInvoiceForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        salesForm.setVisible(true);
    }

    private void openCashReceiptsForm() {
        CashReceiptsForm receiptsForm = new CashReceiptsForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        receiptsForm.setVisible(true);
    }

    private void openCategoryForm() {
        CategoryForm categoryForm = new CategoryForm(this, connection, currentCompanyCode, currentCompanyName);
        categoryForm.setVisible(true);
    }

    private void openProductForm() {
        ProductForm productForm = new ProductForm(this, connection, currentCompanyCode, currentCompanyName);
        productForm.setVisible(true);
    }

    private void openCustomerForm() {
        CustomerForm customerForm = new CustomerForm(this, connection, currentUsername, currentCompanyCode, currentCompanyName);
        customerForm.setVisible(true);
    }

    private void openCompanyForm() {
        CompanyForm companyForm = new CompanyForm(this, connection);
        companyForm.setVisible(true);
    }

    private void openPurchaseInvoiceForm() {
        PurchaseInvoiceForm purchaseForm = new PurchaseInvoiceForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        purchaseForm.setVisible(true);
    }

    private void openSupplierForm() {
        SupplierForm supplierForm = new SupplierForm(this, connection, currentUsername, currentCompanyCode, currentCompanyName);
        supplierForm.setVisible(true);
    }

    private void openSalesReturnForm() {
        SalesReturnForm returnForm = new SalesReturnForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        returnForm.setVisible(true);
    }

    private void openLoanEntryForm() {
        LoanEntryForm loanForm = new LoanEntryForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        loanForm.setVisible(true);
    }

    private void openExpenseForm() {
        ExpenseForm expenseForm = new ExpenseForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        expenseForm.setVisible(true);
    }

    private void openExpenseHeadForm() {
        ExpenseHeadForm expenseHeadForm = new ExpenseHeadForm(this, connection, currentCompanyCode, currentCompanyName);
        expenseHeadForm.setVisible(true);
    }

    private void openOpeningCashBalanceForm() {
        OpeningCashBalanceForm openingBalanceForm = new OpeningCashBalanceForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        openingBalanceForm.setVisible(true);
    }

    private void openCashBalanceSheet() {
        CashBalanceSheetReport cashBalanceReport = new CashBalanceSheetReport(this, connection, currentCompanyCode, currentCompanyName);
        cashBalanceReport.setVisible(true);
    }

    private void openVoucherFilter() {
        VoucherFilterForm voucherFilterForm = new VoucherFilterForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        voucherFilterForm.setVisible(true);
    }

    private void openSupplierPaymentForm() {
        SupplierPaymentForm supplierPaymentForm = new SupplierPaymentForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        supplierPaymentForm.setVisible(true);
    }

    private void openSupplierLedger() {
        SupplierLedgerForm supplierLedgerForm = new SupplierLedgerForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        supplierLedgerForm.setVisible(true);
    }

    private void openDiscountVouchersForm() {
        DiscountVoucherForm discountForm = new DiscountVoucherForm(this, connection, currentCompanyCode, currentUsername, currentCompanyName);
        discountForm.setVisible(true);
    }

    private void openBackupRestore() {
        BackupRestoreDialog backupDialog = new BackupRestoreDialog(this, connection, currentCompanyCode, currentCompanyName);
        backupDialog.setVisible(true);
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
            System.out.println("Application exited by user.");
            System.exit(0);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> {
            new MainWindow().setVisible(true);
        });
    }
}