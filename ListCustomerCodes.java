import java.sql.*;

/**
 * Lists all existing customer codes in the database
 * Run this to see which codes are already taken
 */
public class ListCustomerCodes {
    public static void main(String[] args) {
        String jdbcUrl = "jdbc:oracle:thin:@localhost:1521:ORCL";
        String username = "c##fms_owner";
        String password = "fms123";

        // Allow optional company filter
        String companyFilter = (args.length > 0) ? args[0] : null;

        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            System.out.println("✓ Connected to database\n");

            System.out.println("==============================================");
            System.out.println("EXISTING CUSTOMER CODES");
            System.out.println("==============================================\n");

            String sql = "SELECT cust_code, cust_name, comp_code, is_active, " +
                        "NVL(outstanding_balance, 0) as outstanding " +
                        "FROM customers ";

            if (companyFilter != null) {
                sql += "WHERE comp_code = ? ";
            }

            sql += "ORDER BY cust_code";

            PreparedStatement stmt = connection.prepareStatement(sql);
            if (companyFilter != null) {
                stmt.setString(1, companyFilter);
                System.out.println("Filtering by company: " + companyFilter + "\n");
            }

            ResultSet rs = stmt.executeQuery();

            System.out.println("--------------------------------------------------------------------------------");
            System.out.printf("%-15s %-35s %-10s %-8s %12s\n",
                    "Customer Code", "Customer Name", "Company", "Active", "Outstanding");
            System.out.println("--------------------------------------------------------------------------------");

            int count = 0;
            while (rs.next()) {
                String code = rs.getString("cust_code");
                String name = rs.getString("cust_name");
                String company = rs.getString("comp_code");
                String active = rs.getString("is_active");
                double outstanding = rs.getDouble("outstanding");

                // Truncate long names
                if (name.length() > 35) {
                    name = name.substring(0, 32) + "...";
                }

                System.out.printf("%-15s %-35s %-10s %-8s %12.2f\n",
                        code, name, company, active, outstanding);
                count++;
            }

            System.out.println("--------------------------------------------------------------------------------");
            System.out.println("Total customers: " + count);

            if (count == 0) {
                System.out.println("\nNo customers found in database.");
                System.out.println("You can create a new customer with any code.");
            } else {
                System.out.println("\nTo create a new customer, use a code that's NOT in the list above.");
                System.out.println("To update an existing customer, edit the one from the list.");
            }

            rs.close();
            stmt.close();

            // Suggest next available code
            System.out.println("\n==============================================");
            System.out.println("SUGGESTED NEXT CODES");
            System.out.println("==============================================");

            String lastCodeSql = "SELECT cust_code FROM customers ORDER BY cust_code DESC FETCH FIRST 1 ROWS ONLY";
            Statement lastStmt = connection.createStatement();
            ResultSet lastRs = lastStmt.executeQuery(lastCodeSql);

            if (lastRs.next()) {
                String lastCode = lastRs.getString("cust_code");
                System.out.println("Last used code: " + lastCode);

                // Try to suggest next code if it follows a pattern
                if (lastCode.matches(".*\\d+$")) {
                    // Extract numeric suffix
                    String prefix = lastCode.replaceAll("\\d+$", "");
                    String numPart = lastCode.replaceAll("^\\D+", "");
                    try {
                        int num = Integer.parseInt(numPart);
                        String suggested = prefix + String.format("%0" + numPart.length() + "d", num + 1);
                        System.out.println("Suggested next: " + suggested);
                    } catch (NumberFormatException e) {
                        System.out.println("Could not auto-suggest next code.");
                    }
                } else {
                    System.out.println("Could not auto-suggest next code (non-numeric pattern).");
                }
            } else {
                System.out.println("No customers exist yet. You can use any code!");
                System.out.println("Suggested: CUST001, CUST0001, or C001");
            }

            lastRs.close();
            lastStmt.close();

            System.out.println("==============================================\n");

        } catch (SQLException ex) {
            System.out.println("✗ Error: " + ex.getMessage());
            if (ex.getMessage().contains("ORA-00942")) {
                System.out.println("\nThe CUSTOMERS table doesn't exist yet.");
                System.out.println("Run your FMS application first to create the table.");
            }
        }
    }
}
