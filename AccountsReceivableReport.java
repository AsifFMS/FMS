import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class AccountsReceivableReport extends JDialog {
    private Connection connection;
    private String currentCompanyCode;
    private String currentCompanyName;

    private JTable reportTable;
    private DefaultTableModel tableModel;
    private JLabel totalBalanceLabel;

    public AccountsReceivableReport(JFrame parent, Connection conn, String compCode, String companyName) {
        super(parent, "Accounts Receivable Report - " + companyName, true);
        this.connection = conn;
        this.currentCompanyCode = compCode;
        this.currentCompanyName = companyName;


        initializeUI();
        loadReport();
    }

    private void initializeUI() {
        setLayout(new BorderLayout(10, 10));
        setSize(900, 650);
        setLocationRelativeTo(getParent());
        getContentPane().setBackground(Color.WHITE);

        // Header panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("ACCOUNTS RECEIVABLE REPORT", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(Color.BLACK);

        JLabel companyLabel = new JLabel("Company: " + currentCompanyName, JLabel.CENTER);
        companyLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy");
        JLabel dateLabel = new JLabel("As on Date: " + sdf.format(new Date()), JLabel.CENTER);
        dateLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        JPanel titlePanel = new JPanel(new GridLayout(3, 1));
        titlePanel.setBackground(Color.WHITE);
        titlePanel.add(titleLabel);
        titlePanel.add(companyLabel);
        titlePanel.add(dateLabel);

        headerPanel.add(titlePanel, BorderLayout.CENTER);

        add(headerPanel, BorderLayout.NORTH);

        // Table panel
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        String[] columns = {"S.No", "Customer Code", "Customer Name", "Balance"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        reportTable = new JTable(tableModel);
        reportTable.setBackground(Color.WHITE);
        reportTable.setGridColor(Color.BLACK);
        reportTable.setShowGrid(true);
        reportTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        reportTable.getTableHeader().setBackground(new Color(220, 220, 220));
        reportTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        reportTable.setRowHeight(25);

        // Column widths
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(50);  // S.No
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(120); // Code
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(300); // Name
        reportTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Balance

        // Right align balance column
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        reportTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        // Center align S.No column
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        reportTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

        JScrollPane scrollPane = new JScrollPane(reportTable);
        scrollPane.setBackground(Color.WHITE);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        // Total panel
        JPanel totalPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        totalPanel.setBackground(Color.WHITE);
        totalPanel.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, Color.BLACK));

        totalBalanceLabel = new JLabel("Total Balance: 0.00");
        totalBalanceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalBalanceLabel.setForeground(Color.BLACK);
        totalPanel.add(totalBalanceLabel);

        tablePanel.add(totalPanel, BorderLayout.SOUTH);

        add(tablePanel, BorderLayout.CENTER);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(Color.WHITE);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(120, 35));
        refreshBtn.addActionListener(e -> loadReport());

        JButton printBtn = new JButton("Print");
        printBtn.setPreferredSize(new Dimension(120, 35));
        printBtn.addActionListener(e -> printReport());

        JButton closeBtn = new JButton("Close");
        closeBtn.setPreferredSize(new Dimension(120, 35));
        closeBtn.addActionListener(e -> dispose());

        buttonPanel.add(refreshBtn);
        buttonPanel.add(printBtn);
        buttonPanel.add(closeBtn);


        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void loadReport() {
        tableModel.setRowCount(0);
        double totalBalance = 0.0;
        int serialNo = 1;

        try {
            // Query to get all customers with their outstanding balance filtered by company
            String sql = "SELECT c.cust_code, c.cust_name, c.outstanding_balance " +
                        "FROM customers c " +
                        "WHERE c.is_active = 'Y' " +
                        "AND c.comp_code = ? " +
                        "AND c.outstanding_balance > 0 " +
                        "ORDER BY c.outstanding_balance DESC, c.cust_name";

            PreparedStatement pst = connection.prepareStatement(sql);
            pst.setString(1, currentCompanyCode);

            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                String custCode = rs.getString("cust_code");
                String custName = rs.getString("cust_name");
                double balance = rs.getDouble("outstanding_balance");

                Object[] row = {
                    serialNo++,
                    custCode,
                    custName,
                    String.format("%.2f", balance)
                };

                tableModel.addRow(row);
                totalBalance += balance;
            }

            rs.close();
            pst.close();

            // Update total label
            totalBalanceLabel.setText("Total Receivable: " + String.format("%.2f", totalBalance));

            if (tableModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this,
                    "No customers with outstanding balance found!",
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Error loading report: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }

    private void printReport() {
        PrinterJob printerJob = PrinterJob.getPrinterJob();
        printerJob.setPrintable(new AccountsReceivablePrintable());

        // Set to A4 size
        PageFormat pageFormat = printerJob.defaultPage();
        Paper paper = pageFormat.getPaper();
        paper.setSize(595, 842); // A4 in points
        paper.setImageableArea(36, 36, 523, 770); // 0.5 inch margins
        pageFormat.setPaper(paper);

        if (printerJob.printDialog()) {
            try {
                printerJob.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error printing: " + ex.getMessage(),
                    "Print Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private class AccountsReceivablePrintable implements Printable {
        @Override
        public int print(Graphics g, PageFormat pageFormat, int pageIndex) throws PrinterException {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }

            Graphics2D g2d = (Graphics2D) g;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

            int y = 50;
            int x = 50;

            // Title
            g2d.setFont(new Font("Arial", Font.BOLD, 16));
            g2d.drawString("ACCOUNTS RECEIVABLE REPORT", 150, y);
            y += 30;

            // Company and Date
            g2d.setFont(new Font("Arial", Font.PLAIN, 10));
            g2d.drawString("Company: " + currentCompanyCode, x, y);
            y += 15;

            SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy");
            g2d.drawString("As on Date: " + sdf.format(new Date()), x, y);
            y += 25;

            // Draw line
            g2d.drawLine(x, y, 500, y);
            y += 20;

            // Column headers
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString("S.No", x, y);
            g2d.drawString("Customer Code", x + 50, y);
            g2d.drawString("Customer Name", x + 160, y);
            g2d.drawString("Balance", x + 380, y);
            y += 5;

            // Draw line under headers
            g2d.drawLine(x, y, 500, y);
            y += 15;

            // Data rows
            g2d.setFont(new Font("Monospaced", Font.PLAIN, 9));
            double totalBalance = 0.0;

            for (int i = 0; i < tableModel.getRowCount(); i++) {
                if (y > 750) { // Check page overflow
                    break;
                }

                String sno = tableModel.getValueAt(i, 0).toString();
                String code = tableModel.getValueAt(i, 1).toString();
                String name = tableModel.getValueAt(i, 2).toString();
                String balance = tableModel.getValueAt(i, 3).toString();

                // Truncate name if too long
                if (name.length() > 30) {
                    name = name.substring(0, 27) + "...";
                }

                g2d.drawString(sno, x + 10, y);
                g2d.drawString(code, x + 50, y);
                g2d.drawString(name, x + 160, y);
                g2d.drawString(balance, x + 420 - g2d.getFontMetrics().stringWidth(balance), y);

                totalBalance += Double.parseDouble(balance);
                y += 18;
            }

            // Draw line before total
            y += 5;
            g2d.drawLine(x, y, 500, y);
            y += 20;

            // Total
            g2d.setFont(new Font("Arial", Font.BOLD, 11));
            g2d.drawString("TOTAL RECEIVABLE:", x + 250, y);
            String totalStr = String.format("%.2f", totalBalance);
            g2d.drawString(totalStr, x + 420 - g2d.getFontMetrics().stringWidth(totalStr), y);

            // Footer
            y += 40;
            g2d.setFont(new Font("Arial", Font.ITALIC, 8));
            g2d.drawString("Printed on: " + sdf.format(new Date()) + " | Developed by: ASIF RAZA", x, y);

            return PAGE_EXISTS;
        }
    }
}
