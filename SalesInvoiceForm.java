import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.util.Date;
import java.util.Vector;
import java.util.Calendar;

public class SalesInvoiceForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;
    private Integer editingInvoiceId = null;
    private double customerCreditLimit = 0.00;
    private double customerGstPercentage = 0.00;
    private String customerCity = "";
    
    // Header fields
    private JTextField invNumberField, custCodeField, invDateField;
    private JButton datePickerButton;
    private JLabel customerBalanceLabel, routeNameLabel;
    private JComboBox<String> customerSearchCombo;
    private JTextField customerSearchField;
    private java.util.List<CustomerData> allCustomers;
    
    // Line items table
    private JTable itemsTable;
    private DefaultTableModel itemsModel;
    private JTextField prodCodeField, quantityField, discountField, rateField;
    private JLabel productNameLabel;
    private double currentUnitPrice = 0.00;
    private JLabel subTotalLabel, discountLabel, totalLabel;
    private JTextField taxField;
    
    // Buttons
    private JButton addItemButton, saveButton, clearButton, printButton, previewButton, editButton;
    
    public SalesInvoiceForm(JFrame parent, Connection conn, String companyCode, String username, String companyName) {
        super(parent, "Sales Invoice - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentUsername = username;
        this.currentCompanyName = companyName;
        initializeForm();
    }
    
    private void initializeForm() {
        setSize(1200, 800);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel headerPanel = createHeaderPanel();
        JPanel itemsPanel = createItemsPanel();
        JPanel footerPanel = createFooterPanel();
        
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(itemsPanel, BorderLayout.CENTER);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);
        
        add(mainPanel, BorderLayout.CENTER);

        invNumberField.setText(generateInvoiceNumber());

        // Set initial focus on customer code field
        addWindowListener(new WindowAdapter() {
            public void windowOpened(WindowEvent e) {
                custCodeField.requestFocusInWindow();
            }
        });
    }
    
    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new GridLayout(5, 4, 10, 10));
        headerPanel.setBorder(BorderFactory.createTitledBorder("Invoice Header"));
        
        // Row 1
        headerPanel.add(new JLabel("Invoice Number:"));
        invNumberField = new JTextField();
        invNumberField.setEditable(false);
        headerPanel.add(invNumberField);
        
        headerPanel.add(new JLabel("Invoice Date:"));
        JPanel datePanel = new JPanel(new BorderLayout(5, 0));
        invDateField = new JTextField();
        invDateField.setText(new SimpleDateFormat("dd/MM/yyyy").format(new Date()));
        datePickerButton = new JButton("📅");
        datePickerButton.setPreferredSize(new Dimension(40, 25));
        datePickerButton.addActionListener(e -> showDatePicker());
        datePanel.add(invDateField, BorderLayout.CENTER);
        datePanel.add(datePickerButton, BorderLayout.EAST);
        headerPanel.add(datePanel);
        
        // Row 2 - Customer Code (First Input)
        headerPanel.add(new JLabel("Enter Customer Code*:"));
        custCodeField = new JTextField();
        custCodeField.addKeyListener(new KeyAdapter() {
            private boolean customerLoaded = false;

            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    if (!customerLoaded) {
                        // First Enter: Load customer details
                        loadCustomerByCode();
                        customerLoaded = true;
                    } else {
                        // Second Enter: Move focus to product code field
                        prodCodeField.requestFocus();
                        customerLoaded = false; // Reset for next customer entry
                    }
                }
            }

            public void keyTyped(KeyEvent e) {
                // Reset flag when user starts typing a new customer code
                if (e.getKeyChar() != KeyEvent.VK_ENTER) {
                    customerLoaded = false;
                }
            }
        });
        headerPanel.add(custCodeField);
        
        headerPanel.add(new JLabel("Company:"));
        JLabel companyLabel = new JLabel(currentCompanyName);
        companyLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(companyLabel);
        
        // Row 3 - Customer Name (Second Input) - NOW SEARCHABLE
        headerPanel.add(new JLabel("Search Customer*:"));

        // Create searchable customer combo box
        customerSearchField = new JTextField();
        customerSearchCombo = new JComboBox<>();
        customerSearchCombo.setEditable(true);
        customerSearchCombo.setMaximumRowCount(10);

        // Set the text field as the editor
        customerSearchCombo.setEditor(new javax.swing.plaf.basic.BasicComboBoxEditor() {
            @Override
            protected JTextField createEditorComponent() {
                return customerSearchField;
            }
        });

        // Add listener for typing in the search field
        customerSearchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    // Select the highlighted item
                    if (customerSearchCombo.getSelectedItem() != null) {
                        selectCustomerFromCombo();
                    }
                } else if (e.getKeyCode() != KeyEvent.VK_UP && e.getKeyCode() != KeyEvent.VK_DOWN) {
                    // Filter customers as user types
                    filterCustomers(customerSearchField.getText());
                }
            }
        });

        // Add listener for selecting from dropdown
        customerSearchCombo.addActionListener(e -> {
            if (e.getModifiers() != 0) { // Only respond to user actions, not programmatic changes
                selectCustomerFromCombo();
            }
        });

        headerPanel.add(customerSearchCombo);

        headerPanel.add(new JLabel("Created By:"));
        JLabel userLabel = new JLabel(currentUsername);
        userLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(userLabel);
        
        // Row 4 - Balance (Third Input)
        headerPanel.add(new JLabel("Outstanding Balance:"));
        customerBalanceLabel = new JLabel("0.00");
        customerBalanceLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(customerBalanceLabel);
        
        headerPanel.add(new JLabel(""));
        headerPanel.add(new JLabel(""));
        
        // Row 5 - Route Name (Fourth Input)
        headerPanel.add(new JLabel("Route Name:"));
        routeNameLabel = new JLabel("-");
        routeNameLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(routeNameLabel);
        
        headerPanel.add(new JLabel(""));
        headerPanel.add(new JLabel(""));

        // Load all customers AFTER all components are created
        loadAllCustomers();

        return headerPanel;
    }
    
    private void showDatePicker() {
        JDialog dateDialog = new JDialog(this, "Select Date", true);
        dateDialog.setSize(350, 300);
        dateDialog.setLocationRelativeTo(this);
        dateDialog.setLayout(new BorderLayout(10, 10));
        
        // Parse current date or use today
        Calendar cal = Calendar.getInstance();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            Date currentDate = sdf.parse(invDateField.getText());
            cal.setTime(currentDate);
        } catch (ParseException e) {
            // Use today's date if parsing fails
        }
        
        // Month and Year selector
        JPanel topPanel = new JPanel(new FlowLayout());
        String[] months = {"January", "February", "March", "April", "May", "June",
                          "July", "August", "September", "October", "November", "December"};
        JComboBox<String> monthCombo = new JComboBox<>(months);
        monthCombo.setSelectedIndex(cal.get(Calendar.MONTH));
        
        JComboBox<Integer> yearCombo = new JComboBox<>();
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        for (int i = currentYear - 5; i <= currentYear + 5; i++) {
            yearCombo.addItem(i);
        }
        yearCombo.setSelectedItem(cal.get(Calendar.YEAR));
        
        topPanel.add(new JLabel("Month:"));
        topPanel.add(monthCombo);
        topPanel.add(new JLabel("Year:"));
        topPanel.add(yearCombo);
        
        // Calendar grid
        JPanel calendarPanel = new JPanel(new GridLayout(7, 7, 2, 2));
        calendarPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Day headers
        String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String day : days) {
            JLabel label = new JLabel(day, SwingConstants.CENTER);
            label.setFont(new Font("Arial", Font.BOLD, 12));
            calendarPanel.add(label);
        }
        
        // Update calendar when month/year changes
        ActionListener updateCalendar = e -> {
            // Remove day buttons (keep headers)
            while (calendarPanel.getComponentCount() > 7) {
                calendarPanel.remove(7);
            }
            
            Calendar tempCal = Calendar.getInstance();
            tempCal.set(Calendar.YEAR, (Integer) yearCombo.getSelectedItem());
            tempCal.set(Calendar.MONTH, monthCombo.getSelectedIndex());
            tempCal.set(Calendar.DAY_OF_MONTH, 1);
            
            int firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1;
            int daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH);
            
            // Empty cells before first day
            for (int i = 0; i < firstDayOfWeek; i++) {
                calendarPanel.add(new JLabel(""));
            }
            
            // Day buttons
            for (int day = 1; day <= daysInMonth; day++) {
                JButton dayButton = new JButton(String.valueOf(day));
                int selectedDay = day;
                dayButton.addActionListener(ev -> {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                    Calendar selectedCal = Calendar.getInstance();
                    selectedCal.set(Calendar.YEAR, (Integer) yearCombo.getSelectedItem());
                    selectedCal.set(Calendar.MONTH, monthCombo.getSelectedIndex());
                    selectedCal.set(Calendar.DAY_OF_MONTH, selectedDay);
                    invDateField.setText(sdf.format(selectedCal.getTime()));
                    dateDialog.dispose();
                });
                calendarPanel.add(dayButton);
            }
            
            calendarPanel.revalidate();
            calendarPanel.repaint();
        };
        
        monthCombo.addActionListener(updateCalendar);
        yearCombo.addActionListener(updateCalendar);
        
        // Initialize calendar
        updateCalendar.actionPerformed(null);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton todayButton = new JButton("Today");
        JButton cancelButton = new JButton("Cancel");
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);
        
        todayButton.addActionListener(e -> {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            invDateField.setText(sdf.format(new Date()));
            dateDialog.dispose();
        });
        
        cancelButton.addActionListener(e -> dateDialog.dispose());
        
        buttonPanel.add(todayButton);
        buttonPanel.add(cancelButton);
        
        dateDialog.add(topPanel, BorderLayout.NORTH);
        dateDialog.add(calendarPanel, BorderLayout.CENTER);
        dateDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        dateDialog.setVisible(true);
    }
    
    private JPanel createItemsPanel() {
        JPanel itemsPanel = new JPanel(new BorderLayout(10, 10));
        itemsPanel.setBorder(BorderFactory.createTitledBorder("Invoice Items"));
        
        String[] columns = {"Product Code", "Product Name", "Quantity", "Unit Price", "Discount", "Rate", "Line Total", "Action"};
        itemsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 7;
            }
            
            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 2, 3, 4, 5 -> Double.class;
                    default -> String.class;
                };
            }
        };
        
        itemsTable = new JTable(itemsModel);
        itemsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        itemsTable.getColumnModel().getColumn(7).setCellRenderer(new ButtonRenderer());
        itemsTable.getColumnModel().getColumn(7).setCellEditor(new ButtonEditor(new JCheckBox()));
        
        JScrollPane tableScroll = new JScrollPane(itemsTable);
        
        // Add item panel - Horizontal layout
        JPanel addItemPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        addItemPanel.setBorder(BorderFactory.createTitledBorder("Product Entry"));

        // P-Code field
        addItemPanel.add(new JLabel("P-Code:"));
        prodCodeField = new JTextField(10);
        prodCodeField.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    loadProductByCode();
                    productNameLabel.requestFocus();
                }
            }
        });
        addItemPanel.add(prodCodeField);

        // Product Name (display only, but focusable for Enter navigation)
        addItemPanel.add(new JLabel("Product:"));
        productNameLabel = new JLabel("-");
        productNameLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        productNameLabel.setPreferredSize(new Dimension(200, 25));
        productNameLabel.setFocusable(true);
        productNameLabel.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    quantityField.requestFocus();
                }
            }
        });
        addItemPanel.add(productNameLabel);

        // Quantity field - empty by default for free entry
        addItemPanel.add(new JLabel("QTY:"));
        quantityField = new JTextField(6);
        quantityField.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                // Select all text for easy replacement
                quantityField.selectAll();
            }
        });
        quantityField.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    rateField.requestFocus();
                }
            }
        });
        addItemPanel.add(quantityField);

        // Rate field - EDITABLE - can be manually adjusted or modified by discount
        addItemPanel.add(new JLabel("Rate:"));
        rateField = new JTextField(8);
        rateField.setEditable(true);
        rateField.setBackground(Color.WHITE);
        rateField.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                // Select all text for easy editing
                rateField.selectAll();
            }
        });
        rateField.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    discountField.requestFocus();
                }
            }
        });
        addItemPanel.add(rateField);

        // Discount field - auto-suggests rate reduction (rate can still be manually edited)
        addItemPanel.add(new JLabel("Discount:"));
        discountField = new JTextField("0", 8);
        discountField.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                discountField.selectAll();
            }
        });
        discountField.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    updateRateWithDiscount();
                    addProductToInvoice();
                    // Focus returns to product code for next entry
                }
            }
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.VK_ENTER) {
                    updateRateWithDiscount(); // Auto-update rate suggestion
                }
            }
        });
        addItemPanel.add(discountField);

        // Add button
        addItemButton = new JButton("Add");
        addItemButton.addActionListener(e -> {
            updateRateWithDiscount();
            addProductToInvoice();
            // Focus returns to product code for next entry (handled in addProductToInvoice)
        });
        addItemPanel.add(addItemButton);

        // Swap positions: Product Entry at top (NORTH), Invoice Items table at center
        itemsPanel.add(addItemPanel, BorderLayout.NORTH);
        itemsPanel.add(tableScroll, BorderLayout.CENTER);

        return itemsPanel;
    }
    
    private JPanel createFooterPanel() {
        JPanel footerPanel = new JPanel(new BorderLayout(10, 10));
        
        JPanel totalsPanel = new JPanel(new GridLayout(2, 4, 10, 10));
        totalsPanel.setBorder(BorderFactory.createTitledBorder("Invoice Totals"));
        
        totalsPanel.add(new JLabel("Sub Total:"));
        subTotalLabel = new JLabel("0.00");
        subTotalLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalsPanel.add(subTotalLabel);
        
        totalsPanel.add(new JLabel("Discount:"));
        discountLabel = new JLabel("0.00");
        discountLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalsPanel.add(discountLabel);
        
        totalsPanel.add(new JLabel("GST:"));
        taxField = new JTextField("0.00");
        taxField.setEditable(false); // GST is auto-calculated from customer data
        taxField.setBackground(Color.LIGHT_GRAY);
        totalsPanel.add(taxField);
        
        totalsPanel.add(new JLabel("Total Amount:"));
        totalLabel = new JLabel("0.00");
        totalLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalLabel.setForeground(Color.BLUE);
        totalsPanel.add(totalLabel);
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        saveButton = new JButton("Save Invoice");
        saveButton.setMnemonic(KeyEvent.VK_S);
        saveButton.setToolTipText("Alt+S to Save");

        clearButton = new JButton("Clear Form");
        clearButton.setMnemonic(KeyEvent.VK_C);
        clearButton.setToolTipText("Alt+C to Clear");

        printButton = new JButton("Print Invoice");
        printButton.setMnemonic(KeyEvent.VK_P);
        printButton.setToolTipText("Alt+P to Print");

        previewButton = new JButton("Print Preview");
        previewButton.setMnemonic(KeyEvent.VK_V);
        previewButton.setToolTipText("Alt+V to Preview");

        editButton = new JButton("Load Invoice");
        editButton.setMnemonic(KeyEvent.VK_L);
        editButton.setToolTipText("Alt+L to Load");

        JButton closeButton = new JButton("Close");
        closeButton.setMnemonic(KeyEvent.VK_X);
        closeButton.setToolTipText("Alt+X to Close");

        saveButton.addActionListener(e -> saveInvoice());
        clearButton.addActionListener(e -> clearInvoice());
        printButton.addActionListener(e -> printInvoice());
        previewButton.addActionListener(e -> showPrintPreview());
        editButton.addActionListener(e -> loadInvoiceForEdit());
        closeButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(editButton);
        buttonPanel.add(previewButton);
        buttonPanel.add(printButton);
        buttonPanel.add(closeButton);
        
        footerPanel.add(totalsPanel, BorderLayout.CENTER);
        footerPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        return footerPanel;
    }
    
    private void loadCustomerByCode() {
        String custCode = custCodeField.getText().trim();
        if (custCode.isEmpty()) {
            customerSearchField.setText("");
            customerBalanceLabel.setText("0.00");
            routeNameLabel.setText("-");
            return;
        }
        
        try {
            // FIXED: Load customer with route, credit limit, GST percentage and city, filtered by company
            String sql = "SELECT cust_name, outstanding_balance, route, credit_limit, tax_percentage, city " +
                        "FROM customers " +
                        "WHERE cust_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, custCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String customerName = rs.getString("CUST_NAME");
                customerSearchField.setText(customerName);
                double outstandingBalance = rs.getDouble("OUTSTANDING_BALANCE");
                customerBalanceLabel.setText(String.format("%.2f", outstandingBalance));

                String route = rs.getString("ROUTE");
                routeNameLabel.setText(route != null && !route.trim().isEmpty() ? route : "-");

                // Load credit limit, GST percentage and city
                customerCreditLimit = rs.getDouble("CREDIT_LIMIT");
                customerGstPercentage = rs.getDouble("TAX_PERCENTAGE");
                customerCity = rs.getString("CITY");
                if (customerCity == null) customerCity = "";

                // Automatically calculate and set GST based on current subtotal
                updateTotals();
            } else {
                JOptionPane.showMessageDialog(this, "Customer not found!");
                customerSearchField.setText("");
                customerBalanceLabel.setText("0.00");
                routeNameLabel.setText("-");
                customerCreditLimit = 0.00;
                customerGstPercentage = 0.00;
                customerCity = "";
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customer: " + ex.getMessage());
        }
    }

    private void loadAllCustomers() {
        allCustomers = new java.util.ArrayList<>();
        try {
            String sql = "SELECT cust_code, cust_name, outstanding_balance, route, credit_limit, tax_percentage, city " +
                        "FROM customers " +
                        "WHERE comp_code = ? AND is_active = 'Y' " +
                        "ORDER BY cust_name";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            customerSearchCombo.removeAllItems();

            while (rs.next()) {
                CustomerData customer = new CustomerData(
                    rs.getString("CUST_CODE"),
                    rs.getString("CUST_NAME"),
                    rs.getDouble("OUTSTANDING_BALANCE"),
                    rs.getString("ROUTE"),
                    rs.getDouble("CREDIT_LIMIT"),
                    rs.getDouble("TAX_PERCENTAGE"),
                    rs.getString("CITY")
                );
                allCustomers.add(customer);
                customerSearchCombo.addItem(customer.toString());
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading customers: " + ex.getMessage());
        }
    }

    private void filterCustomers(String searchText) {
        if (searchText == null) searchText = "";
        searchText = searchText.toLowerCase().trim();

        customerSearchCombo.removeAllItems();

        if (searchText.isEmpty()) {
            // Show all customers if search is empty
            for (CustomerData customer : allCustomers) {
                customerSearchCombo.addItem(customer.toString());
            }
        } else {
            // Filter customers by name or code
            boolean foundAny = false;
            for (CustomerData customer : allCustomers) {
                if (customer.custName.toLowerCase().contains(searchText) ||
                    customer.custCode.toLowerCase().contains(searchText)) {
                    customerSearchCombo.addItem(customer.toString());
                    foundAny = true;
                }
            }

            // If no matches, show message
            if (!foundAny) {
                customerSearchCombo.addItem("No customers found");
            }
        }

        // Show dropdown
        customerSearchCombo.setPopupVisible(true);
    }

    private void selectCustomerFromCombo() {
        // Safety check: ensure all components are initialized
        if (customerBalanceLabel == null || routeNameLabel == null || itemsModel == null) {
            return; // Components not yet initialized
        }

        String selectedItem = (String) customerSearchCombo.getSelectedItem();
        if (selectedItem == null || selectedItem.equals("No customers found")) {
            return;
        }

        // Extract customer code from the selected item (format: "CODE - Name")
        String custCode = selectedItem.split(" - ")[0].trim();

        // Find the customer in our list
        for (CustomerData customer : allCustomers) {
            if (customer.custCode.equals(custCode)) {
                // Populate all customer fields
                custCodeField.setText(customer.custCode);
                customerSearchField.setText(customer.custName);
                customerBalanceLabel.setText(String.format("%.2f", customer.outstandingBalance));
                routeNameLabel.setText(customer.route != null && !customer.route.trim().isEmpty() ? customer.route : "-");

                customerCreditLimit = customer.creditLimit;
                customerGstPercentage = customer.taxPercentage;
                customerCity = customer.city != null ? customer.city : "";

                // Update GST calculation (only if items table exists)
                updateTotals();

                // Hide dropdown and move focus to product field
                customerSearchCombo.setPopupVisible(false);
                if (prodCodeField != null) {
                    prodCodeField.requestFocus();
                }
                break;
            }
        }
    }

    private void loadProductByCode() {
        String prodCode = prodCodeField.getText().trim();
        if (prodCode.isEmpty()) {
            productNameLabel.setText("-");
            currentUnitPrice = 0.00;
            rateField.setText("");
            return;
        }

        try {
            // FIXED: Filter by comp_code to show only company's products
            String sql = "SELECT prod_name, unit_price, current_stock FROM products " +
                        "WHERE prod_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prodCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                productNameLabel.setText(rs.getString("PROD_NAME"));
                currentUnitPrice = rs.getDouble("UNIT_PRICE");
                rateField.setText(String.format("%.2f", currentUnitPrice));
                discountField.setText("0");
                quantityField.setText("1");
                quantityField.requestFocus();
                quantityField.selectAll();
            } else {
                JOptionPane.showMessageDialog(this, "Product not found in this company!");
                productNameLabel.setText("-");
                currentUnitPrice = 0.00;
                rateField.setText("");
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading product: " + ex.getMessage());
        }
    }

    private void updateRateWithDiscount() {
        try {
            double discount = Double.parseDouble(discountField.getText().trim());
            double newRate = currentUnitPrice - discount;
            if (newRate < 0) newRate = 0;
            rateField.setText(String.format("%.2f", newRate));
        } catch (NumberFormatException e) {
            rateField.setText(String.format("%.2f", currentUnitPrice));
        }
    }
    
    private void addProductToInvoice() {
        if (prodCodeField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter product code!");
            return;
        }

        if (productNameLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please load product details first!");
            return;
        }

        try {
            String prodCode = prodCodeField.getText().trim();

            // FIXED: Filter by comp_code
            String sql = "SELECT prod_name, current_stock FROM products " +
                        "WHERE prod_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prodCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String prodName = rs.getString("PROD_NAME");
                double currentStock = rs.getDouble("CURRENT_STOCK");

                // Validate quantity
                String qtyText = quantityField.getText().trim();
                if (qtyText.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter quantity!");
                    return;
                }

                double quantity = Double.parseDouble(qtyText);
                double discountAmount = Double.parseDouble(discountField.getText());

                // Get the rate from the rate field (can be manually edited or auto-calculated)
                String rateText = rateField.getText().trim();
                if (rateText.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter rate!");
                    return;
                }
                double rateAfterDiscount = Double.parseDouble(rateText);
                if (rateAfterDiscount < 0) rateAfterDiscount = 0;

                if (quantity > currentStock) {
                    JOptionPane.showMessageDialog(this, "Insufficient stock! Available: " + currentStock);
                    return;
                }

                // Line total = quantity * rate
                double lineTotal = quantity * rateAfterDiscount;

                Vector<Object> row = new Vector<>();
                row.add(prodCode);
                row.add(prodName);
                row.add(quantity);
                row.add(currentUnitPrice); // Original unit price
                row.add(discountAmount);
                row.add(rateAfterDiscount); // Rate after discount
                row.add(lineTotal);
                row.add("Delete");

                itemsModel.addRow(row);

                prodCodeField.setText("");
                productNameLabel.setText("-");
                currentUnitPrice = 0.00;
                rateField.setText("");
                quantityField.setText("");
                discountField.setText("0");
                prodCodeField.requestFocus();

                updateTotals();

            } else {
                JOptionPane.showMessageDialog(this, "Product not found!");
            }

            rs.close();
            stmt.close();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numbers!");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }
    
    private void updateTotals() {
        // Safety check: ensure components are initialized
        if (itemsModel == null || subTotalLabel == null || discountLabel == null ||
            taxField == null || totalLabel == null) {
            return; // Components not yet initialized
        }

        double subTotal = 0;
        double totalDiscount = 0;

        for (int i = 0; i < itemsModel.getRowCount(); i++) {
            double lineTotal = (Double) itemsModel.getValueAt(i, 6); // Line total is now column 6
            double discountAmount = (Double) itemsModel.getValueAt(i, 4);
            double quantity = (Double) itemsModel.getValueAt(i, 2);
            double unitPrice = (Double) itemsModel.getValueAt(i, 3);

            // Subtotal is before discount
            subTotal += (quantity * unitPrice);
            // Discount is total discount amount
            totalDiscount += (quantity * discountAmount);
        }

        subTotalLabel.setText(String.format("%.2f", subTotal));
        discountLabel.setText(String.format("%.2f", totalDiscount));

        // Calculate GST automatically based on customer's GST percentage
        double afterDiscount = subTotal - totalDiscount;
        double gstAmount = afterDiscount * (customerGstPercentage / 100);
        taxField.setText(String.format("%.2f", gstAmount));

        // Update final total
        updateTotal();
    }

    private void updateTotal() {
        // Safety check: ensure components are initialized
        if (subTotalLabel == null || discountLabel == null || taxField == null || totalLabel == null) {
            return; // Components not yet initialized
        }

        try {
            double subTotal = Double.parseDouble(subTotalLabel.getText().replace(",", ""));
            double discount = Double.parseDouble(discountLabel.getText().replace(",", ""));
            double tax = Double.parseDouble(taxField.getText().trim());
            // Total = SubTotal - Discount + Tax
            totalLabel.setText(String.format("%.2f", subTotal - discount + tax));
        } catch (NumberFormatException e) {
            // If tax field has invalid value, just show subtotal minus discount
            try {
                double subTotal = Double.parseDouble(subTotalLabel.getText().replace(",", ""));
                double discount = Double.parseDouble(discountLabel.getText().replace(",", ""));
                totalLabel.setText(String.format("%.2f", subTotal - discount));
            } catch (NumberFormatException ex) {
                totalLabel.setText("0.00");
            }
        }
    }

    private String generateInvoiceNumber() {
        try {
            // New format: CompanyName + "inv" + auto number (e.g., "ABCCompanyinv0001")
            String prefix = currentCompanyName + "inv";

            // Get the next invoice number for this company
            // Note: Called within a transaction for isolation
            String sql = "SELECT NVL(MAX(CAST(SUBSTR(inv_number, LENGTH(?) + 1) AS NUMBER)), 0) AS max_num " +
                        "FROM sales_invoices WHERE inv_number LIKE ? AND comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prefix);
            stmt.setString(2, prefix + "%");
            stmt.setString(3, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            int nextNum = 1;
            if (rs.next()) {
                nextNum = rs.getInt("max_num") + 1;
            }

            String invoiceNumber = prefix + String.format("%04d", nextNum);

            rs.close();
            stmt.close();

            return invoiceNumber;
        } catch (SQLException ex) {
            return currentCompanyName + "inv0001";
        }
    }
    
    private void saveInvoice() {
        if (custCodeField.getText().trim().isEmpty() || customerSearchField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a customer!");
            return;
        }

        if (itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please add at least one item!");
            return;
        }

        try {
            connection.setAutoCommit(false);

            String custCode = custCodeField.getText().trim();
            double subTotal = Double.parseDouble(subTotalLabel.getText());
            double discount = Double.parseDouble(discountLabel.getText());
            double tax = Double.parseDouble(taxField.getText().trim());
            double totalAmount = Double.parseDouble(totalLabel.getText());

            // Check credit limit
            double currentBalance = Double.parseDouble(customerBalanceLabel.getText().replace(",", ""));
            double newBalance = currentBalance + totalAmount;

            if (customerCreditLimit > 0 && newBalance > customerCreditLimit) {
                JOptionPane.showMessageDialog(this,
                    "Credit Limit Exceeded!\n\n" +
                    "Customer Credit Limit: " + String.format("%.2f", customerCreditLimit) + "\n" +
                    "Current Outstanding: " + String.format("%.2f", currentBalance) + "\n" +
                    "This Invoice: " + String.format("%.2f", totalAmount) + "\n" +
                    "Total After Invoice: " + String.format("%.2f", newBalance) + "\n\n" +
                    "Invoice cannot be saved!",
                    "Credit Limit Exceeded",
                    JOptionPane.ERROR_MESSAGE);
                connection.rollback();
                connection.setAutoCommit(true);
                return;
            }

            String invDate = invDateField.getText();

            // Generate invoice number INSIDE transaction with locking
            String invoiceNumber = generateInvoiceNumber();

            String sql = "INSERT INTO sales_invoices (inv_id, inv_number, inv_date, cust_code, comp_code, " +
                        "sub_total, discount_amount, tax_amount, total_amount, balance_due, created_by) " +
                        "VALUES (seq_sales_invoices.NEXTVAL, ?, TO_DATE(?, 'dd/MM/yyyy'), ?, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement stmt = connection.prepareStatement(sql, new String[]{"inv_id"});
            stmt.setString(1, invoiceNumber);
            stmt.setString(2, invDate);
            stmt.setString(3, custCode);
            stmt.setString(4, currentCompanyCode);
            stmt.setDouble(5, subTotal);
            stmt.setDouble(6, discount);
            stmt.setDouble(7, tax);
            stmt.setDouble(8, totalAmount);
            stmt.setDouble(9, totalAmount);
            stmt.setString(10, currentUsername);
            
            stmt.executeUpdate();
            
            ResultSet rs = stmt.getGeneratedKeys();
            int invId = 0;
            if (rs.next()) {
                invId = rs.getInt(1);
            }
            rs.close();
            stmt.close();
            
            for (int i = 0; i < itemsModel.getRowCount(); i++) {
                String prodCode = (String) itemsModel.getValueAt(i, 0);
                double quantity = (Double) itemsModel.getValueAt(i, 2);
                double unitPrice = (Double) itemsModel.getValueAt(i, 3);
                double discountPercent = (Double) itemsModel.getValueAt(i, 4);
                double lineTotal = (Double) itemsModel.getValueAt(i, 5);
                
                sql = "INSERT INTO sales_invoice_items (item_id, inv_id, prod_code, quantity, unit_price, discount_percent, line_total) " +
                      "VALUES (seq_sales_invoice_items.NEXTVAL, ?, ?, ?, ?, ?, ?)";
                
                stmt = connection.prepareStatement(sql);
                stmt.setInt(1, invId);
                stmt.setString(2, prodCode);
                stmt.setDouble(3, quantity);
                stmt.setDouble(4, unitPrice);
                stmt.setDouble(5, discountPercent);
                stmt.setDouble(6, lineTotal);
                stmt.executeUpdate();
                stmt.close();
                
                sql = "UPDATE products SET current_stock = current_stock - ? WHERE prod_code = ? AND comp_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, quantity);
                stmt.setString(2, prodCode);
                stmt.setString(3, currentCompanyCode);
                stmt.executeUpdate();
                stmt.close();
            }
            
            sql = "UPDATE customers SET outstanding_balance = outstanding_balance + ? WHERE cust_code = ?";
            stmt = connection.prepareStatement(sql);
            stmt.setDouble(1, totalAmount);
            stmt.setString(2, custCode);
            stmt.executeUpdate();
            stmt.close();
            
            connection.commit();
            JOptionPane.showMessageDialog(this, "Invoice saved successfully!\nInvoice Number: " + invoiceNumber);

            // Update the display with the actual saved invoice number
            invNumberField.setText(invoiceNumber);

            clearInvoice();

            // Set focus back to customer code field for next invoice
            custCodeField.requestFocusInWindow();
            
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error saving invoice: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    private void loadInvoiceForEdit() {
        String invNum = JOptionPane.showInputDialog(this, "Enter Invoice Number:");
        if (invNum == null || invNum.trim().isEmpty()) return;
        
        try {
            String sql = "SELECT * FROM sales_invoices WHERE inv_number = ? AND comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, invNum.trim());
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                editingInvoiceId = rs.getInt("INV_ID");
                invNumberField.setText(rs.getString("INV_NUMBER"));
                
                // Format date for display
                Date invDate = rs.getDate("INV_DATE");
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                invDateField.setText(sdf.format(invDate));
                
                custCodeField.setText(rs.getString("CUST_CODE"));
                loadCustomerByCode();
                
                // Load items
                itemsModel.setRowCount(0);
                String itemSql = "SELECT * FROM sales_invoice_items WHERE inv_id = ?";
                PreparedStatement itemStmt = connection.prepareStatement(itemSql);
                itemStmt.setInt(1, editingInvoiceId);
                ResultSet itemRs = itemStmt.executeQuery();
                
                while (itemRs.next()) {
                    String prodCode = itemRs.getString("PROD_CODE");
                    String prodName = getProductName(prodCode);
                    
                    Vector<Object> row = new Vector<>();
                    row.add(prodCode);
                    row.add(prodName);
                    row.add(itemRs.getDouble("QUANTITY"));
                    row.add(itemRs.getDouble("UNIT_PRICE"));
                    row.add(itemRs.getDouble("DISCOUNT_PERCENT"));
                    row.add(itemRs.getDouble("LINE_TOTAL"));
                    row.add("Delete");
                    
                    itemsModel.addRow(row);
                }
                
                itemRs.close();
                itemStmt.close();
                updateTotals();
                
            } else {
                JOptionPane.showMessageDialog(this, "Invoice not found!");
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading invoice: " + ex.getMessage());
        }
    }
    
    private String getProductName(String prodCode) {
        try {
            String sql = "SELECT prod_name FROM products WHERE prod_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prodCode);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String name = rs.getString("PROD_NAME");
                rs.close();
                stmt.close();
                return name;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return "Unknown";
    }
    
    private void clearInvoice() {
        itemsModel.setRowCount(0);
        custCodeField.setText("");
        customerSearchField.setText("");
        customerBalanceLabel.setText("0.00");
        routeNameLabel.setText("-");
        prodCodeField.setText("");
        productNameLabel.setText("-");
        currentUnitPrice = 0.00;
        rateField.setText("");
        quantityField.setText("");
        discountField.setText("0");
        taxField.setText("0.00");
        customerCreditLimit = 0.00;
        customerGstPercentage = 0.00;
        editingInvoiceId = null;
        updateTotals();
        invNumberField.setText(generateInvoiceNumber());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        invDateField.setText(sdf.format(new Date()));
    }
    
    private void printInvoice() {
        if (itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Cannot print empty invoice!");
            return;
        }

        try {
            // Create print job
            java.awt.print.PrinterJob printerJob = java.awt.print.PrinterJob.getPrinterJob();
            java.awt.print.PageFormat pageFormat = printerJob.defaultPage();

            // Set page to portrait mode
            pageFormat.setOrientation(java.awt.print.PageFormat.PORTRAIT);

            // Create the printable invoice
            InvoicePrintable printable = new InvoicePrintable(
                currentCompanyName,
                invNumberField.getText(),
                invDateField.getText(),
                customerSearchField.getText(),
                customerCity,
                itemsModel,
                customerGstPercentage
            );

            printerJob.setPrintable(printable, pageFormat);

            // Show Windows print dialog
            if (printerJob.printDialog()) {
                try {
                    printerJob.print();
                    JOptionPane.showMessageDialog(this,
                        "Invoice sent to printer successfully!",
                        "Print Success",
                        JOptionPane.INFORMATION_MESSAGE);
                } catch (java.awt.print.PrinterException pe) {
                    JOptionPane.showMessageDialog(this,
                        "Print error: " + pe.getMessage(),
                        "Print Error",
                        JOptionPane.ERROR_MESSAGE);
                    pe.printStackTrace();
                }
            }
            // If user cancels print dialog, do nothing

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error preparing print: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void showPrintPreview() {
        if (itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Cannot preview empty invoice!");
            return;
        }

        try {
            // Create preview dialog
            JDialog previewDialog = new JDialog(this, "Print Preview - Sales Invoice", true);
            previewDialog.setSize(800, 900);
            previewDialog.setLocationRelativeTo(this);
            previewDialog.setLayout(new BorderLayout());

            // Create printable invoice
            InvoicePrintable printable = new InvoicePrintable(
                currentCompanyName,
                invNumberField.getText(),
                invDateField.getText(),
                customerSearchField.getText(),
                customerCity,
                itemsModel,
                customerGstPercentage
            );

            // Create preview panel with fixed size
            JPanel previewPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2d = (Graphics2D) g;

                    // Light gray background
                    g2d.setColor(new Color(200, 200, 200));
                    g2d.fillRect(0, 0, getWidth(), getHeight());

                    // Create white "paper" area
                    int paperWidth = 550;
                    int paperHeight = 750;
                    int paperX = (getWidth() - paperWidth) / 2;
                    int paperY = 20;

                    g2d.setColor(Color.WHITE);
                    g2d.fillRect(paperX, paperY, paperWidth, paperHeight);
                    g2d.setColor(Color.BLACK);
                    g2d.drawRect(paperX, paperY, paperWidth, paperHeight);

                    // Create a proper page format for preview
                    java.awt.print.PageFormat pageFormat = new java.awt.print.PageFormat();
                    pageFormat.setOrientation(java.awt.print.PageFormat.PORTRAIT);

                    // Set paper size (A4: 595 x 842 points)
                    java.awt.print.Paper paper = new java.awt.print.Paper();
                    paper.setSize(595, 842);
                    paper.setImageableArea(36, 36, 523, 770);
                    pageFormat.setPaper(paper);

                    // Translate and scale to fit paper area
                    Graphics2D g2dCopy = (Graphics2D) g2d.create();
                    g2dCopy.translate(paperX, paperY);

                    double scaleX = (double) paperWidth / pageFormat.getWidth();
                    double scaleY = (double) paperHeight / pageFormat.getHeight();
                    double scale = Math.min(scaleX, scaleY);
                    g2dCopy.scale(scale, scale);

                    try {
                        printable.print(g2dCopy, pageFormat, 0);
                    } catch (Exception e) {
                        g2d.setColor(Color.RED);
                        g2d.setFont(new Font("Arial", Font.BOLD, 14));
                        g2d.drawString("Error rendering preview: " + e.getMessage(), paperX + 20, paperY + 40);
                        e.printStackTrace();
                    } finally {
                        g2dCopy.dispose();
                    }
                }
            };

            previewPanel.setPreferredSize(new Dimension(600, 800));
            previewPanel.setBackground(new Color(200, 200, 200));

            JScrollPane scrollPane = new JScrollPane(previewPanel);
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);

            // Button panel
            JPanel buttonPanel = new JPanel(new FlowLayout());
            JButton printBtn = new JButton("Print");
            JButton closeBtn = new JButton("Close");

            printBtn.addActionListener(e -> {
                previewDialog.dispose();
                printInvoice();
            });

            closeBtn.addActionListener(e -> previewDialog.dispose());

            buttonPanel.add(printBtn);
            buttonPanel.add(closeBtn);

            previewDialog.add(scrollPane, BorderLayout.CENTER);
            previewDialog.add(buttonPanel, BorderLayout.SOUTH);

            previewDialog.setVisible(true);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error showing preview: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private String getCompanyName(String compCode) {
        try {
            String sql = "SELECT comp_name FROM companies WHERE comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, compCode);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String name = rs.getString("comp_name");
                rs.close();
                stmt.close();
                return name;
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return currentCompanyCode; // Fallback to code if name not found
    }

    // Inner class for printing invoice
    class InvoicePrintable implements java.awt.print.Printable {
        private String companyName, invoiceNo, invoiceDate;
        private String custName, custCity;
        private DefaultTableModel items;
        private double customerGstPercent;

        public InvoicePrintable(String companyName, String invoiceNo,
                               String invoiceDate, String custName, String custCity,
                               DefaultTableModel items, double customerGstPercent) {
            this.companyName = companyName;
            this.invoiceNo = invoiceNo;
            this.invoiceDate = invoiceDate;
            this.custName = custName;
            this.custCity = custCity;
            this.items = items;
            this.customerGstPercent = customerGstPercent;
        }

        @Override
        public int print(Graphics graphics, java.awt.print.PageFormat pageFormat, int pageIndex) {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }

            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

            // Set rendering hints for better quality
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int y = 20;
            int lineHeight = 20;
            int x = 20;
            int pageWidth = (int) pageFormat.getImageableWidth() - 40;

            // Title
            Font titleFont = new Font("Arial", Font.BOLD, 18);
            g2d.setFont(titleFont);
            String title = "SALES INVOICE";
            FontMetrics fm = g2d.getFontMetrics();
            int titleWidth = fm.stringWidth(title);
            g2d.drawString(title, (pageWidth - titleWidth) / 2, y);
            y += lineHeight + 10;

            // Company info
            Font headerFont = new Font("Arial", Font.BOLD, 12);
            Font normalFont = new Font("Arial", Font.PLAIN, 11);

            g2d.setFont(headerFont);
            g2d.drawString(companyName, x, y);
            y += lineHeight + 5;

            // Separator line
            g2d.drawLine(x, y, pageWidth, y);
            y += 15;

            // Invoice details
            g2d.setFont(headerFont);
            g2d.drawString("Invoice No:", x, y);
            g2d.setFont(normalFont);
            g2d.drawString(invoiceNo, x + 100, y);

            g2d.setFont(headerFont);
            g2d.drawString("Date:", pageWidth - 150, y);
            g2d.setFont(normalFont);
            g2d.drawString(invoiceDate, pageWidth - 90, y);
            y += lineHeight + 10;

            // Customer details
            g2d.setFont(headerFont);
            g2d.drawString("Bill To:", x, y);
            y += lineHeight;

            g2d.setFont(normalFont);
            g2d.drawString("Customer: " + custName, x + 10, y);
            y += lineHeight;
            g2d.drawString("City: " + (custCity.isEmpty() ? "-" : custCity), x + 10, y);
            y += lineHeight + 10;

            // Separator line
            g2d.drawLine(x, y, pageWidth, y);
            y += 15;

            // Table header - Compact alignment
            g2d.setFont(headerFont);
            int col1 = x;                    // Product name column
            int col2 = x + 200;              // Quantity column
            int col3 = x + 250;              // Discount column
            int col4 = x + 310;              // Price column
            int col5 = x + 380;              // Total column

            g2d.drawString("Product", col1, y);
            g2d.drawString("Qty", col2, y);
            g2d.drawString("Disc%", col3, y);
            g2d.drawString("Price", col4, y);
            g2d.drawString("Total", col5, y);
            y += 5;

            g2d.drawLine(x, y, pageWidth, y);
            y += 15;

            // Table items - Fixed alignment and formula
            g2d.setFont(normalFont);
            for (int i = 0; i < items.getRowCount(); i++) {
                String prodName = (String) items.getValueAt(i, 1);
                double qty = (Double) items.getValueAt(i, 2);
                double price = (Double) items.getValueAt(i, 3);
                double discPercent = (Double) items.getValueAt(i, 4);

                // Calculate line total correctly: (qty * price) - discount amount
                double lineSubTotal = qty * price;
                double discountAmount = (lineSubTotal * discPercent) / 100.0;
                double lineTotal = lineSubTotal - discountAmount;

                // Truncate product name if too long
                if (prodName.length() > 25) {
                    prodName = prodName.substring(0, 22) + "...";
                }

                g2d.drawString(prodName, col1, y);
                g2d.drawString(String.format("%.2f", qty), col2, y);
                g2d.drawString(String.format("%.1f", discPercent), col3, y);
                g2d.drawString(String.format("%.2f", price), col4, y);
                g2d.drawString(String.format("%.2f", lineTotal), col5, y);
                y += lineHeight;
            }

            y += 10;
            g2d.drawLine(x, y, x + pageWidth, y);
            y += 20;

            // Calculate totals from items
            double calcSubTotal = 0;
            double calcTotalDiscount = 0;

            for (int i = 0; i < items.getRowCount(); i++) {
                double quantity = (Double) items.getValueAt(i, 2);
                double unitPrice = (Double) items.getValueAt(i, 3);
                double discPercent = (Double) items.getValueAt(i, 4);

                double lineSubTotal = quantity * unitPrice;
                double lineDiscount = (lineSubTotal * discPercent) / 100.0;

                calcSubTotal += lineSubTotal;
                calcTotalDiscount += lineDiscount;
            }

            double calcAfterDiscount = calcSubTotal - calcTotalDiscount;
            double calcTax = calcAfterDiscount * (customerGstPercent / 100);
            double calcTotal = calcAfterDiscount + calcTax;

            // Totals section - Right aligned
            g2d.setFont(normalFont);
            int totalsLabelX = pageWidth - 150;
            int totalsValueX = pageWidth - 50;

            g2d.drawString("Sub Total:", totalsLabelX, y);
            g2d.drawString(String.format("%.2f", calcSubTotal), totalsValueX, y);
            y += lineHeight;

            g2d.drawString("Discount:", totalsLabelX, y);
            g2d.drawString(String.format("%.2f", calcTotalDiscount), totalsValueX, y);
            y += lineHeight;

            g2d.drawString("Tax:", totalsLabelX, y);
            g2d.drawString(String.format("%.2f", calcTax), totalsValueX, y);
            y += lineHeight + 5;

            // Draw line above total
            g2d.drawLine(totalsLabelX - 10, y, pageWidth + 20, y);
            y += 15;

            g2d.setFont(headerFont);
            g2d.drawString("TOTAL:", totalsLabelX, y);
            g2d.drawString(String.format("%.2f", calcTotal), totalsValueX, y);
            y += lineHeight + 20;

            // Footer
            g2d.setFont(new Font("Arial", Font.ITALIC, 10));
            g2d.drawString("Thank you for your business!", x, y);
            y += lineHeight;

            // Print timestamp
            g2d.setFont(new Font("Arial", Font.PLAIN, 8));
            String timestamp = "Printed: " + new java.text.SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new java.util.Date()) + " | Developed by: ASIF RAZA";
            g2d.drawString(timestamp, x, (int) pageFormat.getImageableHeight() - 10);

            return PAGE_EXISTS;
        }
    }
    
    class ButtonRenderer extends JButton implements javax.swing.table.TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
        }
        
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setText((value == null) ? "Delete" : value.toString());
            return this;
        }
    }
    
    class ButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean isPushed;
        private int row;
        
        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }
        
        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            label = (value == null) ? "Delete" : value.toString();
            button.setText(label);
            this.row = row;
            isPushed = true;
            return button;
        }
        
        public Object getCellEditorValue() {
            if (isPushed) {
                itemsModel.removeRow(row);
                updateTotals();
            }
            isPushed = false;
            return label;
        }
        
        public boolean stopCellEditing() {
            isPushed = false;
            return super.stopCellEditing();
        }
    }

    // Inner class to store customer data
    class CustomerData {
        String custCode;
        String custName;
        double outstandingBalance;
        String route;
        double creditLimit;
        double taxPercentage;
        String city;

        public CustomerData(String custCode, String custName, double outstandingBalance,
                          String route, double creditLimit, double taxPercentage, String city) {
            this.custCode = custCode;
            this.custName = custName;
            this.outstandingBalance = outstandingBalance;
            this.route = route;
            this.creditLimit = creditLimit;
            this.taxPercentage = taxPercentage;
            this.city = city;
        }

        @Override
        public String toString() {
            return custCode + " - " + custName;
        }
    }
}