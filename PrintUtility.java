import javax.swing.*;
import java.awt.*;
import java.awt.print.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class PrintUtility implements Printable {
    private String content;
    private String title;
    private boolean isThermal;
    
    public PrintUtility(String content, String title, boolean isThermal) {
        this.content = content;
        this.title = title;
        this.isThermal = isThermal;
    }
    
    public static void printContent(String content, String title, boolean isThermal) {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName(title);
            
            PrintUtility printable = new PrintUtility(content, title, isThermal);
            job.setPrintable(printable);
            
            if (job.printDialog()) {
                job.print();
                JOptionPane.showMessageDialog(null, "✅ Document sent to printer successfully!");
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(null, "❌ Print failed: " + ex.getMessage());
        }
    }
    
    public static String generateInvoiceHTML(String invNumber, String invDate, String customerName, 
                                           String customerCode, String[][] items, double subTotal, 
                                           double discount, double tax, double total) {
        
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html>");
        html.append("<head>");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; margin: 20px; }");
        html.append(".header { text-align: center; border-bottom: 2px solid #333; padding-bottom: 10px; margin-bottom: 20px; }");
        html.append(".company { font-size: 18px; font-weight: bold; }");
        html.append(".invoice-info { margin: 10px 0; }");
        html.append(".customer-info { margin: 10px 0; }");
        html.append("table { width: 100%; border-collapse: collapse; margin: 10px 0; }");
        html.append("th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }");
        html.append("th { background-color: #f2f2f2; }");
        html.append(".totals { margin-top: 20px; }");
        html.append(".total-row { font-weight: bold; }");
        html.append(".footer { margin-top: 30px; text-align: center; font-size: 12px; }");
        html.append("</style>");
        html.append("</head>");
        html.append("<body>");
        
        // Header
        html.append("<div class='header'>");
        html.append("<div class='company'>MY BUSINESS PVT LTD</div>");
        html.append("<div>123 Business Street, City - 123456</div>");
        html.append("<div>GSTIN: 07AABCU9603R1ZM | Phone: 9876543210</div>");
        html.append("</div>");
        
        // Invoice Info
        html.append("<div class='invoice-info'>");
        html.append("<strong>TAX INVOICE</strong><br>");
        html.append("Invoice No: ").append(invNumber).append("<br>");
        html.append("Date: ").append(invDate);
        html.append("</div>");
        
        // Customer Info
        html.append("<div class='customer-info'>");
        html.append("<strong>Customer:</strong> ").append(customerName).append(" (").append(customerCode).append(")");
        html.append("</div>");
        
        // Items Table
        html.append("<table>");
        html.append("<tr>");
        html.append("<th>#</th>");
        html.append("<th>Product Description</th>");
        html.append("<th>Qty</th>");
        html.append("<th>Price</th>");
        html.append("<th>Amount</th>");
        html.append("</tr>");
        
        for (int i = 0; i < items.length; i++) {
            html.append("<tr>");
            html.append("<td>").append(i + 1).append("</td>");
            html.append("<td>").append(items[i][0]).append("</td>");
            html.append("<td>").append(items[i][1]).append("</td>");
            html.append("<td>").append(items[i][2]).append("</td>");
            html.append("<td>").append(items[i][3]).append("</td>");
            html.append("</tr>");
        }
        
        html.append("</table>");
        
        // Totals
        html.append("<div class='totals'>");
        html.append("<table style='width: 300px; float: right;'>");
        html.append("<tr><td>Sub Total:</td><td>").append(String.format("%.2f", subTotal)).append("</td></tr>");
        html.append("<tr><td>Discount:</td><td>").append(String.format("%.2f", discount)).append("</td></tr>");
        html.append("<tr><td>Tax:</td><td>").append(String.format("%.2f", tax)).append("</td></tr>");
        html.append("<tr class='total-row'><td>Total Amount:</td><td>").append(String.format("%.2f", total)).append("</td></tr>");
        html.append("</table>");
        html.append("</div>");
        
        // Footer
        html.append("<div style='clear: both;'></div>");
        html.append("<div class='footer'>");
        html.append("Thank you for your business!<br>");
        html.append("Terms: Payment due within 30 days<br>");
        html.append("Generated on: ").append(new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()));
        html.append("</div>");
        
        html.append("</body>");
        html.append("</html>");
        
        return html.toString();
    }
    
    public static String generateReceiptHTML(String receiptNumber, String receiptDate, String customerName,
                                           String customerCode, double amount, String paymentMode, 
                                           String description) {
        
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html>");
        html.append("<head>");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; margin: 15px; }");
        html.append(".header { text-align: center; border-bottom: 2px solid #333; padding-bottom: 10px; margin-bottom: 15px; }");
        html.append(".company { font-size: 16px; font-weight: bold; }");
        html.append(".receipt-info { margin: 10px 0; }");
        html.append(".customer-info { margin: 10px 0; }");
        html.append(".amount { font-size: 18px; font-weight: bold; text-align: center; margin: 20px 0; }");
        html.append(".details { margin: 10px 0; }");
        html.append(".footer { margin-top: 30px; text-align: center; font-size: 12px; }");
        html.append(".signature { margin-top: 50px; border-top: 1px solid #333; padding-top: 10px; }");
        html.append("</style>");
        html.append("</head>");
        html.append("<body>");
        
        // Header
        html.append("<div class='header'>");
        html.append("<div class='company'>MY BUSINESS PVT LTD</div>");
        html.append("<div>123 Business Street, City - 123456</div>");
        html.append("</div>");
        
        // Receipt Info
        html.append("<div class='receipt-info'>");
        html.append("<strong>PAYMENT RECEIPT</strong><br>");
        html.append("Receipt No: ").append(receiptNumber).append("<br>");
        html.append("Date: ").append(receiptDate);
        html.append("</div>");
        
        // Customer Info
        html.append("<div class='customer-info'>");
        html.append("<strong>Received from:</strong> ").append(customerName).append(" (").append(customerCode).append(")");
        html.append("</div>");
        
        // Amount
        html.append("<div class='amount'>");
        html.append("Amount: ₹ ").append(String.format("%.2f", amount));
        html.append("</div>");
        
        // Payment Details
        html.append("<div class='details'>");
        html.append("<strong>Payment Details:</strong><br>");
        html.append("Mode: ").append(paymentMode).append("<br>");
        html.append("Description: ").append(description).append("<br>");
        html.append("Date: ").append(receiptDate);
        html.append("</div>");
        
        // Signature
        html.append("<div class='signature'>");
        html.append("Authorized Signature<br><br>");
        html.append("_________________________");
        html.append("</div>");
        
        // Footer
        html.append("<div class='footer'>");
        html.append("This is a computer generated receipt<br>");
        html.append("Generated on: ").append(new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()));
        html.append("</div>");
        
        html.append("</body>");
        html.append("</html>");
        
        return html.toString();
    }
    
    @Override
    public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        
        Graphics2D g2d = (Graphics2D) graphics;
        g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
        
        // Set font based on printer type
        Font font = isThermal ? new Font("Monospaced", Font.PLAIN, 8) : new Font("Arial", Font.PLAIN, 10);
        g2d.setFont(font);
        
        String[] lines = content.split("\n");
        int y = 15;
        
        for (String line : lines) {
            g2d.drawString(line, 10, y);
            y += 15;
        }
        
        return PAGE_EXISTS;
    }
}