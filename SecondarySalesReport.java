import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;

public class SecondarySalesReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;

    private JTextField fromDateField, toDateField;
    private JButton fromDateButton, toDateButton;
    private JTable reportTable;
    private DefaultTableModel tableModel;
    private JButton generateButton, printButton, closeButton;

    public SecondarySalesReport(JFrame parent, Connection conn, String companyCode, String companyName) {
        super(parent, "Secondary Sales Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = companyCode;
        this.currentCompanyName = companyName;
        initializeForm();
    }

    private void initializeForm() {
        setSize(1000, 700);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        // Filter Panel
        JPanel filterPanel = createFilterPanel();
        add(filterPanel, BorderLayout.NORTH);

        // Report Table Panel
        JPanel tablePanel = createTablePanel();
        add(tablePanel, BorderLayout.CENTER);

        // Button Panel
        JPanel buttonPanel = createButtonPanel();
        add(buttonPanel, BorderLayout.SOUTH);

        // Set default dates (current month)
        setDefaultDates();
    }

    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Date Filter"));

        // From Date
        filterPanel.add(new JLabel("From Date:"));
        fromDateField = new JTextField(12);
        filterPanel.add(fromDateField);

        fromDateButton = new JButton("📅");
        fromDateButton.addActionListener(e -> showDatePicker(fromDateField));
        filterPanel.add(fromDateButton);

        // To Date
        filterPanel.add(new JLabel("To Date:"));
        toDateField = new JTextField(12);
        filterPanel.add(toDateField);

        toDateButton = new JButton("📅");
        toDateButton.addActionListener(e -> showDatePicker(toDateField));
        filterPanel.add(toDateButton);

        // Generate Button
        generateButton = new JButton("Generate Report");
        generateButton.addActionListener(e -> generateReport());
        filterPanel.add(generateButton);

        return filterPanel;
    }

    private JPanel createTablePanel() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Create table with columns
        String[] columns = {"Product Name", "Quantity"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                if (column == 1) return Double.class;
                return String.class;
            }
        };

        reportTable = new JTable(tableModel);
        reportTable.setFont(new Font("Arial", Font.PLAIN, 12));
        reportTable.setRowHeight(25);

        // Right align quantity column
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        reportTable.getColumnModel().getColumn(1).setCellRenderer(rightRenderer);

        // Set column widths
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(600);
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(150);

        JScrollPane scrollPane = new JScrollPane(reportTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        printButton = new JButton("Print Report");
        printButton.addActionListener(e -> printReport());
        buttonPanel.add(printButton);

        closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        buttonPanel.add(closeButton);

        return buttonPanel;
    }

    private void setDefaultDates() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Calendar cal = Calendar.getInstance();

        // Set to date as today
        toDateField.setText(sdf.format(cal.getTime()));

        // Set from date as first day of current month
        cal.set(Calendar.DAY_OF_MONTH, 1);
        fromDateField.setText(sdf.format(cal.getTime()));
    }

    private void showDatePicker(JTextField dateField) {
        JDialog dateDialog = new JDialog(this, "Select Date", true);
        dateDialog.setSize(300, 250);
        dateDialog.setLocationRelativeTo(this);
        dateDialog.setLayout(new BorderLayout());

        // Simple date picker using spinners
        JPanel datePanel = new JPanel(new GridLayout(3, 2, 10, 10));
        datePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        Calendar cal = Calendar.getInstance();

        // Try to parse existing date
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            Date existingDate = sdf.parse(dateField.getText());
            cal.setTime(existingDate);
        } catch (Exception ex) {
            // Use current date if parsing fails
        }

        datePanel.add(new JLabel("Day:"));
        SpinnerModel dayModel = new SpinnerNumberModel(cal.get(Calendar.DAY_OF_MONTH), 1, 31, 1);
        JSpinner daySpinner = new JSpinner(dayModel);
        datePanel.add(daySpinner);

        datePanel.add(new JLabel("Month:"));
        SpinnerModel monthModel = new SpinnerNumberModel(cal.get(Calendar.MONTH) + 1, 1, 12, 1);
        JSpinner monthSpinner = new JSpinner(monthModel);
        datePanel.add(monthSpinner);

        datePanel.add(new JLabel("Year:"));
        SpinnerModel yearModel = new SpinnerNumberModel(cal.get(Calendar.YEAR), 2000, 2100, 1);
        JSpinner yearSpinner = new JSpinner(yearModel);
        datePanel.add(yearSpinner);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> {
            int day = (Integer) daySpinner.getValue();
            int month = (Integer) monthSpinner.getValue();
            int year = (Integer) yearSpinner.getValue();
            dateField.setText(String.format("%02d/%02d/%04d", day, month, year));
            dateDialog.dispose();
        });
        buttonPanel.add(okButton);

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dateDialog.dispose());
        buttonPanel.add(cancelButton);

        dateDialog.add(datePanel, BorderLayout.CENTER);
        dateDialog.add(buttonPanel, BorderLayout.SOUTH);
        dateDialog.setVisible(true);
    }

    private void generateReport() {
        String fromDate = fromDateField.getText().trim();
        String toDate = toDateField.getText().trim();

        if (fromDate.isEmpty() || toDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select both From Date and To Date!");
            return;
        }

        try {
            tableModel.setRowCount(0);

            // Query to get sales grouped by category and product
            String sql = "SELECT c.cat_name, p.prod_name, SUM(si.quantity) as total_qty " +
                        "FROM sales_invoice_items si " +
                        "JOIN sales_invoices inv ON si.inv_id = inv.inv_id " +
                        "JOIN products p ON si.prod_code = p.prod_code " +
                        "JOIN categories c ON p.cat_code = c.cat_code " +
                        "WHERE inv.comp_code = ? " +
                        "AND inv.inv_date BETWEEN TO_DATE(?, 'dd/MM/yyyy') AND TO_DATE(?, 'dd/MM/yyyy') " +
                        "GROUP BY c.cat_name, p.prod_name, c.cat_code " +
                        "ORDER BY c.cat_code, p.prod_name";

            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, currentCompanyCode);
            stmt.setString(2, fromDate);
            stmt.setString(3, toDate);

            ResultSet rs = stmt.executeQuery();

            // Group data by category
            Map<String, java.util.List<ProductQty>> categoryMap = new LinkedHashMap<>();

            while (rs.next()) {
                String category = rs.getString("CAT_NAME");
                String productName = rs.getString("PROD_NAME");
                double quantity = rs.getDouble("TOTAL_QTY");

                if (!categoryMap.containsKey(category)) {
                    categoryMap.put(category, new ArrayList<>());
                }
                categoryMap.get(category).add(new ProductQty(productName, quantity));
            }

            // Populate table with grouped data
            for (Map.Entry<String, java.util.List<ProductQty>> entry : categoryMap.entrySet()) {
                String category = entry.getKey();
                java.util.List<ProductQty> products = entry.getValue();

                // Add category header row (bold)
                Vector<Object> categoryRow = new Vector<>();
                categoryRow.add("Category: " + category);
                categoryRow.add("");
                tableModel.addRow(categoryRow);

                // Add products in this category
                double categoryTotal = 0;
                for (ProductQty pq : products) {
                    Vector<Object> productRow = new Vector<>();
                    productRow.add("    " + pq.productName);
                    productRow.add(pq.quantity);
                    tableModel.addRow(productRow);
                    categoryTotal += pq.quantity;
                }

                // Add category total row
                Vector<Object> totalRow = new Vector<>();
                totalRow.add("Total " + category);
                totalRow.add(categoryTotal);
                tableModel.addRow(totalRow);

                // Add blank row for spacing
                Vector<Object> blankRow = new Vector<>();
                blankRow.add("");
                blankRow.add("");
                tableModel.addRow(blankRow);
            }

            // Apply custom renderer for bold category headers and totals
            reportTable.setDefaultRenderer(Object.class, new CategoryRenderer());

            rs.close();
            stmt.close();

            if (categoryMap.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No sales data found for the selected date range!");
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error generating report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void printReport() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data to print! Please generate the report first.");
            return;
        }

        try {
            StringBuilder report = new StringBuilder();
            report.append("=".repeat(70)).append("\n");
            report.append("           SECONDARY SALES REPORT\n");
            report.append("=".repeat(70)).append("\n");
            report.append("Company: ").append(currentCompanyName).append("\n");
            report.append("From Date: ").append(fromDateField.getText()).append("\n");
            report.append("To Date: ").append(toDateField.getText()).append("\n");
            report.append("=".repeat(70)).append("\n\n");

            for (int i = 0; i < tableModel.getRowCount(); i++) {
                String productName = (String) tableModel.getValueAt(i, 0);
                Object qtyObj = tableModel.getValueAt(i, 1);

                if (productName == null || productName.trim().isEmpty()) {
                    report.append("\n");
                    continue;
                }

                if (productName.startsWith("Category:")) {
                    report.append("\n").append(productName).append("\n");
                    report.append("-".repeat(70)).append("\n");
                } else if (productName.startsWith("Total ")) {
                    report.append("-".repeat(70)).append("\n");
                    report.append(String.format("%-50s %15.2f%n", productName, qtyObj));
                } else {
                    String qty = qtyObj != null ? String.format("%.2f", qtyObj) : "";
                    report.append(String.format("%-50s %15s%n", productName, qty));
                }
            }

            report.append("\n").append("=".repeat(70)).append("\n");
            report.append("End of Report\n");

            // Display in text area for printing
            JTextArea textArea = new JTextArea(report.toString());
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            textArea.setEditable(false);

            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(700, 600));

            JOptionPane.showMessageDialog(this, scrollPane, "Print Preview", JOptionPane.PLAIN_MESSAGE);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error generating print preview: " + ex.getMessage());
        }
    }

    // Helper class to store product and quantity
    private class ProductQty {
        String productName;
        double quantity;

        ProductQty(String productName, double quantity) {
            this.productName = productName;
            this.quantity = quantity;
        }
    }

    // Custom renderer for category headers and totals
    private class CategoryRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            String cellValue = value != null ? value.toString() : "";

            // Category header rows
            if (cellValue.startsWith("Category:")) {
                c.setFont(new Font("Arial", Font.BOLD, 13));
                c.setBackground(new Color(200, 220, 240));
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            // Total rows
            else if (cellValue.startsWith("Total ")) {
                c.setFont(new Font("Arial", Font.BOLD, 12));
                c.setBackground(new Color(240, 240, 200));
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            // Product rows
            else {
                c.setFont(new Font("Arial", Font.PLAIN, 12));
                c.setBackground(Color.WHITE);
                if (column == 0) {
                    setHorizontalAlignment(SwingConstants.LEFT);
                } else {
                    setHorizontalAlignment(SwingConstants.RIGHT);
                }
            }

            return c;
        }
    }
}
