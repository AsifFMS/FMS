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

public class PurchaseInvoiceForm extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;
    private String currentUsername;
    private Integer editingInvoiceId = null;
    private String supplierCity = "";

    // Header fields
    private JTextField invNumberField, supplierCodeField, invDateField, supplierInvNumberField;
    private JButton datePickerButton;
    private JLabel supplierNameLabel, supplierBalanceLabel, supplierContactLabel;

    // Line items table
    private JTable itemsTable;
    private DefaultTableModel itemsModel;
    private JTextField prodCodeField, quantityField, unitPriceField, discountField;
    private JLabel productNameLabel, currentStockLabel;
    private JLabel subTotalLabel, discountLabel, totalLabel;
    private JTextField taxField;

    // Buttons
    private JButton addItemButton, saveButton, clearButton, printButton, previewButton, editButton;

    	public PurchaseInvoiceForm(JFrame parent, Connection conn, String companyCode, String username, String 	companyName) {
        super(parent, "Purchase Invoice - " + companyName, true);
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

        generateInvoiceNumber();
    }

    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new GridLayout(6, 4, 10, 10));
        headerPanel.setBorder(BorderFactory.createTitledBorder("Purchase Invoice Header"));

        // Row 1
        headerPanel.add(new JLabel("Invoice Number:"));
        invNumberField = new JTextField();
        invNumberField.setEditable(false);
        headerPanel.add(invNumberField);

        headerPanel.add(new JLabel("Invoice Date:"));
        JPanel datePanel = new JPanel(new BorderLayout(5, 0));
        invDateField = new JTextField();
        invDateField.setText(new SimpleDateFormat("dd/MM/yyyy").format(new Date()));
        datePickerButton = new JButton("Calendar");
        datePickerButton.setPreferredSize(new Dimension(80, 25));
        datePickerButton.addActionListener(e -> showDatePicker());
        datePanel.add(invDateField, BorderLayout.CENTER);
        datePanel.add(datePickerButton, BorderLayout.EAST);
        headerPanel.add(datePanel);

        // Row 2
        headerPanel.add(new JLabel("Supplier Invoice No:"));
        supplierInvNumberField = new JTextField();
        headerPanel.add(supplierInvNumberField);

        headerPanel.add(new JLabel("Company:"));
        JLabel companyLabel = new JLabel(currentCompanyName);
        companyLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(companyLabel);

        // Row 3 - Supplier Code (First Input)
        headerPanel.add(new JLabel("Enter Supplier Code*:"));
        supplierCodeField = new JTextField();
        supplierCodeField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    loadSupplierByCode();
                }
            }
        });
        headerPanel.add(supplierCodeField);

        headerPanel.add(new JLabel("Created By:"));
        JLabel userLabel = new JLabel(currentUsername);
        userLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(userLabel);

        // Row 4 - Supplier Name
        headerPanel.add(new JLabel("Supplier Name:"));
        supplierNameLabel = new JLabel("-");
        supplierNameLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(supplierNameLabel);

        headerPanel.add(new JLabel(""));
        headerPanel.add(new JLabel(""));

        // Row 5 - Balance
        headerPanel.add(new JLabel("Outstanding Balance:"));
        supplierBalanceLabel = new JLabel("0.00");
        supplierBalanceLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(supplierBalanceLabel);

        headerPanel.add(new JLabel(""));
        headerPanel.add(new JLabel(""));

        // Row 6 - Contact
        headerPanel.add(new JLabel("Contact:"));
        supplierContactLabel = new JLabel("-");
        supplierContactLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        headerPanel.add(supplierContactLabel);

        headerPanel.add(new JLabel(""));
        headerPanel.add(new JLabel(""));

        return headerPanel;
    }

    private void showDatePicker() {
        JDialog dateDialog = new JDialog(this, "Select Date", true);
        dateDialog.setSize(350, 300);
        dateDialog.setLocationRelativeTo(this);
        dateDialog.setLayout(new BorderLayout(10, 10));

        Calendar cal = Calendar.getInstance();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            Date currentDate = sdf.parse(invDateField.getText());
            cal.setTime(currentDate);
        } catch (ParseException e) {
            // Use today's date if parsing fails
        }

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

        JPanel calendarPanel = new JPanel(new GridLayout(7, 7, 2, 2));
        calendarPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String day : days) {
            JLabel label = new JLabel(day, SwingConstants.CENTER);
            label.setFont(new Font("Arial", Font.BOLD, 12));
            calendarPanel.add(label);
        }

        ActionListener updateCalendar = e -> {
            while (calendarPanel.getComponentCount() > 7) {
                calendarPanel.remove(7);
            }

            Calendar tempCal = Calendar.getInstance();
            tempCal.set(Calendar.YEAR, (Integer) yearCombo.getSelectedItem());
            tempCal.set(Calendar.MONTH, monthCombo.getSelectedIndex());
            tempCal.set(Calendar.DAY_OF_MONTH, 1);

            int firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1;
            int daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH);

            for (int i = 0; i < firstDayOfWeek; i++) {
                calendarPanel.add(new JLabel(""));
            }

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
        updateCalendar.actionPerformed(null);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton todayButton = new JButton("Today");
        JButton cancelButton = new JButton("Cancel");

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
        itemsPanel.setBorder(BorderFactory.createTitledBorder("Purchase Items"));

        String[] columns = {"Product Code", "Product Name", "Quantity", "Unit Price", "Discount %", "Line Total", "Action"};
        itemsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 6;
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
        itemsTable.getColumnModel().getColumn(6).setCellRenderer(new ButtonRenderer());
        itemsTable.getColumnModel().getColumn(6).setCellEditor(new ButtonEditor(new JCheckBox()));

        JScrollPane tableScroll = new JScrollPane(itemsTable);

        JPanel addItemPanel = new JPanel(new GridLayout(2, 4, 10, 10));
        addItemPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // First Row
        addItemPanel.add(new JLabel("Enter Product Code*:"));
        prodCodeField = new JTextField();
        prodCodeField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    loadProductByCode();
                }
            }
        });
        addItemPanel.add(prodCodeField);

        addItemPanel.add(new JLabel("Product Name:"));
        productNameLabel = new JLabel("-");
        productNameLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        addItemPanel.add(productNameLabel);

        // Second Row
        addItemPanel.add(new JLabel("Quantity*:"));
        quantityField = new JTextField("1");
        addItemPanel.add(quantityField);

        addItemPanel.add(new JLabel("Unit Price*:"));
        unitPriceField = new JTextField("0.00");
        addItemPanel.add(unitPriceField);

        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));

        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        infoPanel.add(new JLabel("Current Stock:"));
        currentStockLabel = new JLabel("0.00");
        currentStockLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        currentStockLabel.setPreferredSize(new Dimension(100, 25));
        infoPanel.add(currentStockLabel);

        infoPanel.add(new JLabel("Discount %:"));
        discountField = new JTextField("0");
        discountField.setPreferredSize(new Dimension(80, 25));
        infoPanel.add(discountField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        addItemButton = new JButton("Add to Purchase");
        addItemButton.addActionListener(e -> addProductToPurchase());
        buttonPanel.add(addItemButton);
	JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);


        bottomPanel.add(infoPanel, BorderLayout.WEST);
        bottomPanel.add(buttonPanel, BorderLayout.EAST);

        JPanel itemsInputPanel = new JPanel(new BorderLayout());
        itemsInputPanel.add(addItemPanel, BorderLayout.CENTER);
        itemsInputPanel.add(bottomPanel, BorderLayout.SOUTH);

        itemsPanel.add(tableScroll, BorderLayout.CENTER);
        itemsPanel.add(itemsInputPanel, BorderLayout.SOUTH);

        return itemsPanel;
    }

    private JPanel createFooterPanel() {
        JPanel footerPanel = new JPanel(new BorderLayout(10, 10));

        JPanel totalsPanel = new JPanel(new GridLayout(2, 4, 10, 10));
        totalsPanel.setBorder(BorderFactory.createTitledBorder("Purchase Totals"));

        totalsPanel.add(new JLabel("Sub Total:"));
        subTotalLabel = new JLabel("0.00");
        subTotalLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalsPanel.add(subTotalLabel);

        totalsPanel.add(new JLabel("Discount:"));
        discountLabel = new JLabel("0.00");
        discountLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalsPanel.add(discountLabel);

        totalsPanel.add(new JLabel("Tax (GST):"));
        taxField = new JTextField("0.00");
        taxField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                updateTotal();
            }
        });
        totalsPanel.add(taxField);

        totalsPanel.add(new JLabel("Total Amount:"));
        totalLabel = new JLabel("0.00");
        totalLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        totalLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalLabel.setForeground(new Color(0, 128, 0));
        totalsPanel.add(totalLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        saveButton = new JButton("Save Purchase");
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

        saveButton.addActionListener(e -> savePurchaseInvoice());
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

    private void loadSupplierByCode() {
        String supplierCode = supplierCodeField.getText().trim();
        if (supplierCode.isEmpty()) {
            supplierNameLabel.setText("-");
            supplierBalanceLabel.setText("0.00");
            supplierContactLabel.setText("-");
            return;
        }

        try {
            String sql = "SELECT supplier_name, outstanding_balance, contact_person, phone, city " +
                        "FROM suppliers " +
                        "WHERE supplier_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, supplierCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                supplierNameLabel.setText(rs.getString("SUPPLIER_NAME"));
                supplierBalanceLabel.setText(String.format("%.2f", rs.getDouble("OUTSTANDING_BALANCE")));

                String contact = rs.getString("CONTACT_PERSON");
                String phone = rs.getString("PHONE");
                String contactInfo = (contact != null ? contact : "") +
                                    (phone != null ? " - " + phone : "");
                supplierContactLabel.setText(contactInfo.isEmpty() ? "-" : contactInfo);

                // Load supplier city
                supplierCity = rs.getString("CITY");
                if (supplierCity == null) supplierCity = "";
            } else {
                JOptionPane.showMessageDialog(this, "Supplier not found!");
                supplierNameLabel.setText("-");
                supplierBalanceLabel.setText("0.00");
                supplierContactLabel.setText("-");
                supplierCity = "";
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading supplier: " + ex.getMessage());
        }
    }

    private void loadProductByCode() {
        String prodCode = prodCodeField.getText().trim();
        if (prodCode.isEmpty()) {
            productNameLabel.setText("-");
            currentStockLabel.setText("0.00");
            return;
        }

        try {
            String sql = "SELECT prod_name, current_stock FROM products " +
                        "WHERE prod_code = ? AND comp_code = ? AND is_active = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, prodCode);
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                productNameLabel.setText(rs.getString("PROD_NAME"));
                currentStockLabel.setText(String.format("%.2f", rs.getDouble("CURRENT_STOCK")));
                quantityField.requestFocus();
            } else {
                JOptionPane.showMessageDialog(this, "Product not found in this company!");
                productNameLabel.setText("-");
                currentStockLabel.setText("0.00");
            }

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading product: " + ex.getMessage());
        }
    }

    private void addProductToPurchase() {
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
            String prodName = productNameLabel.getText();
            double quantity = Double.parseDouble(quantityField.getText());
            double unitPrice = Double.parseDouble(unitPriceField.getText());
            double discountPercent = Double.parseDouble(discountField.getText());

            if (quantity <= 0) {
                JOptionPane.showMessageDialog(this, "Quantity must be greater than 0!");
                return;
            }

            if (unitPrice <= 0) {
                JOptionPane.showMessageDialog(this, "Unit price must be greater than 0!");
                return;
            }

            double lineTotal = quantity * unitPrice * (1 - discountPercent / 100);

            Vector<Object> row = new Vector<>();
            row.add(prodCode);
            row.add(prodName);
            row.add(quantity);
            row.add(unitPrice);
            row.add(discountPercent);
            row.add(lineTotal);
            row.add("Delete");

            itemsModel.addRow(row);

            prodCodeField.setText("");
            productNameLabel.setText("-");
            currentStockLabel.setText("0.00");
            quantityField.setText("1");
            unitPriceField.setText("0.00");
            discountField.setText("0");
            prodCodeField.requestFocus();

            updateTotals();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numbers!");
        }
    }

    private void updateTotals() {
        double subTotal = 0;
        double totalDiscount = 0;

        for (int i = 0; i < itemsModel.getRowCount(); i++) {
            double lineTotal = (Double) itemsModel.getValueAt(i, 5);
            double discount = (Double) itemsModel.getValueAt(i, 4);
            double quantity = (Double) itemsModel.getValueAt(i, 2);
            double unitPrice = (Double) itemsModel.getValueAt(i, 3);

            subTotal += lineTotal;
            totalDiscount += (quantity * unitPrice * discount / 100);
        }

        subTotalLabel.setText(String.format("%.2f", subTotal));
        discountLabel.setText(String.format("%.2f", totalDiscount));

        // Tax is now editable - just update total
        updateTotal();
    }

    private void updateTotal() {
        try {
            double subTotal = Double.parseDouble(subTotalLabel.getText().replace(",", ""));
            double tax = Double.parseDouble(taxField.getText().trim());
            totalLabel.setText(String.format("%.2f", subTotal + tax));
        } catch (NumberFormatException e) {
            // If tax field has invalid value, just show subtotal
            totalLabel.setText(subTotalLabel.getText());
        }
    }

    private void generateInvoiceNumber() {
        try {
            String sql = "SELECT MAX(CAST(SUBSTR(inv_number, LENGTH(?) + 3) AS NUMBER)) " +
                        "FROM purchase_invoices WHERE inv_number LIKE ? AND comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, currentCompanyCode + "-P%");
            stmt.setString(3, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            int nextNum = 1;
            if (rs.next() && rs.getObject(1) != null) {
                nextNum = rs.getInt(1) + 1;
            }

            invNumberField.setText(currentCompanyCode + "-P" + String.format("%04d", nextNum));

            rs.close();
            stmt.close();
        } catch (SQLException ex) {
            invNumberField.setText(currentCompanyCode + "-P0001");
        }
    }

    private void savePurchaseInvoice() {
        if (supplierCodeField.getText().trim().isEmpty() || supplierNameLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please select a supplier!");
            return;
        }

        if (itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please add at least one item!");
            return;
        }

        try {
            connection.setAutoCommit(false);

            String supplierCode = supplierCodeField.getText().trim();
            String supplierInvNumber = supplierInvNumberField.getText().trim();
            double subTotal = Double.parseDouble(subTotalLabel.getText());
            double discount = Double.parseDouble(discountLabel.getText());
            double tax = Double.parseDouble(taxField.getText().trim());
            double totalAmount = Double.parseDouble(totalLabel.getText());

            String invDate = invDateField.getText();

            String sql = "INSERT INTO purchase_invoices (inv_id, inv_number, inv_date, supplier_code, " +
                        "supplier_inv_number, comp_code, sub_total, discount_amount, tax_amount, " +
                        "total_amount, balance_due, created_by) " +
                        "VALUES (seq_purchase_invoices.NEXTVAL, ?, TO_DATE(?, 'dd/MM/yyyy'), ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement stmt = connection.prepareStatement(sql, new String[]{"inv_id"});
            stmt.setString(1, invNumberField.getText());
            stmt.setString(2, invDate);
            stmt.setString(3, supplierCode);
            stmt.setString(4, supplierInvNumber.isEmpty() ? null : supplierInvNumber);
            stmt.setString(5, currentCompanyCode);
            stmt.setDouble(6, subTotal);
            stmt.setDouble(7, discount);
            stmt.setDouble(8, tax);
            stmt.setDouble(9, totalAmount);
            stmt.setDouble(10, totalAmount);
            stmt.setString(11, currentUsername);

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

                sql = "INSERT INTO purchase_invoice_items (item_id, inv_id, prod_code, quantity, unit_price, discount_percent, line_total) " +
                      "VALUES (seq_purchase_invoice_items.NEXTVAL, ?, ?, ?, ?, ?, ?)";

                stmt = connection.prepareStatement(sql);
                stmt.setInt(1, invId);
                stmt.setString(2, prodCode);
                stmt.setDouble(3, quantity);
                stmt.setDouble(4, unitPrice);
                stmt.setDouble(5, discountPercent);
                stmt.setDouble(6, lineTotal);
                stmt.executeUpdate();
                stmt.close();

                // Update product stock - ADD quantity for purchases
                sql = "UPDATE products SET current_stock = current_stock + ? WHERE prod_code = ? AND comp_code = ?";
                stmt = connection.prepareStatement(sql);
                stmt.setDouble(1, quantity);
                stmt.setString(2, prodCode);
                stmt.setString(3, currentCompanyCode);
                stmt.executeUpdate();
                stmt.close();
            }

            // Update supplier balance
            sql = "UPDATE suppliers SET outstanding_balance = outstanding_balance + ? WHERE supplier_code = ?";
            stmt = connection.prepareStatement(sql);
            stmt.setDouble(1, totalAmount);
            stmt.setString(2, supplierCode);
            stmt.executeUpdate();
            stmt.close();

            connection.commit();
            JOptionPane.showMessageDialog(this, "Purchase invoice saved successfully!\nInvoice Number: " + invNumberField.getText());

            clearInvoice();

        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "Error saving purchase invoice: " + ex.getMessage());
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
        String invNum = JOptionPane.showInputDialog(this, "Enter Purchase Invoice Number:");
        if (invNum == null || invNum.trim().isEmpty()) return;

        try {
            String sql = "SELECT * FROM purchase_invoices WHERE inv_number = ? AND comp_code = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, invNum.trim());
            stmt.setString(2, currentCompanyCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                editingInvoiceId = rs.getInt("INV_ID");
                invNumberField.setText(rs.getString("INV_NUMBER"));

                Date invDate = rs.getDate("INV_DATE");
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                invDateField.setText(sdf.format(invDate));

                supplierCodeField.setText(rs.getString("SUPPLIER_CODE"));
                supplierInvNumberField.setText(rs.getString("SUPPLIER_INV_NUMBER"));
                loadSupplierByCode();

                itemsModel.setRowCount(0);
                String itemSql = "SELECT * FROM purchase_invoice_items WHERE inv_id = ?";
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
                JOptionPane.showMessageDialog(this, "Purchase invoice not found!");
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
        supplierCodeField.setText("");
        supplierNameLabel.setText("-");
        supplierBalanceLabel.setText("0.00");
        supplierContactLabel.setText("-");
        supplierInvNumberField.setText("");
        prodCodeField.setText("");
        productNameLabel.setText("-");
        currentStockLabel.setText("0.00");
        quantityField.setText("1");
        unitPriceField.setText("0.00");
        discountField.setText("0");
        taxField.setText("0.00");
        editingInvoiceId = null;
        updateTotals();
        generateInvoiceNumber();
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

            // Get tax value
            double taxValue = 0.0;
            try {
                taxValue = Double.parseDouble(taxField.getText().trim());
            } catch (NumberFormatException e) {
                taxValue = 0.0;
            }

            // Create the printable invoice
            PurchaseInvoicePrintable printable = new PurchaseInvoicePrintable(
                currentCompanyName,
                invNumberField.getText(),
                invDateField.getText(),
                supplierInvNumberField.getText(),
                supplierNameLabel.getText(),
                supplierCity,
                itemsModel,
                taxValue
            );

            printerJob.setPrintable(printable, pageFormat);

            // Show Windows print dialog
            if (printerJob.printDialog()) {
                try {
                    printerJob.print();
                    JOptionPane.showMessageDialog(this,
                        "Purchase Invoice sent to printer successfully!",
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
            JDialog previewDialog = new JDialog(this, "Print Preview - Purchase Invoice", true);
            previewDialog.setSize(800, 900);
            previewDialog.setLocationRelativeTo(this);
            previewDialog.setLayout(new BorderLayout());

            // Get tax value
            double taxValue = 0.0;
            try {
                taxValue = Double.parseDouble(taxField.getText().trim());
            } catch (NumberFormatException e) {
                taxValue = 0.0;
            }

            // Create printable invoice
            PurchaseInvoicePrintable printable = new PurchaseInvoicePrintable(
                currentCompanyName,
                invNumberField.getText(),
                invDateField.getText(),
                supplierInvNumberField.getText(),
                supplierNameLabel.getText(),
                supplierCity,
                itemsModel,
                taxValue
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

    // Inner class for printing purchase invoice
    class PurchaseInvoicePrintable implements java.awt.print.Printable {
        private String companyName, invoiceNo, invoiceDate, supplierInvNo;
        private String supplierName, supplierCity;
        private DefaultTableModel items;
        private double taxAmount;

        public PurchaseInvoicePrintable(String companyName, String invoiceNo,
                                       String invoiceDate, String supplierInvNo,
                                       String supplierName, String supplierCity, DefaultTableModel items,
                                       double taxAmount) {
            this.companyName = companyName;
            this.invoiceNo = invoiceNo;
            this.invoiceDate = invoiceDate;
            this.supplierInvNo = supplierInvNo;
            this.supplierName = supplierName;
            this.supplierCity = supplierCity;
            this.items = items;
            this.taxAmount = taxAmount;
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
            String title = "PURCHASE INVOICE";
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
            y += lineHeight;

            g2d.setFont(headerFont);
            g2d.drawString("Supplier Inv:", x, y);
            g2d.setFont(normalFont);
            g2d.drawString(supplierInvNo, x + 100, y);
            y += lineHeight + 10;

            // Supplier details
            g2d.setFont(headerFont);
            g2d.drawString("Supplier:", x, y);
            y += lineHeight;

            g2d.setFont(normalFont);
            g2d.drawString("Name: " + supplierName, x + 10, y);
            y += lineHeight;
            g2d.drawString("City: " + (supplierCity.isEmpty() ? "-" : supplierCity), x + 10, y);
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
            double calcTotal = calcAfterDiscount + taxAmount;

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
            g2d.drawString(String.format("%.2f", taxAmount), totalsValueX, y);
            y += lineHeight + 5;

            // Draw line above total
            g2d.drawLine(totalsLabelX - 10, y, pageWidth + 20, y);
            y += 15;

            g2d.setFont(headerFont);
            g2d.drawString("TOTAL:", totalsLabelX, y);
            g2d.drawString(String.format("%.2f", calcTotal), totalsValueX, y);
            y += lineHeight + 20;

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
}
