import java.sql.*;

/**
 * Utility to add unique constraint to opening_cash_balance table
 * Run this if you have an existing opening_cash_balance table without the constraint
 */
public class FixOpeningBalanceConstraint {
    public static void main(String[] args) {
        String jdbcUrl = "jdbc:oracle:thin:@localhost:1521:ORCL";
        String username = "c##fms_owner";
        String password = "fms123";

        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            System.out.println("Connected to database successfully!");

            // Check if constraint already exists
            System.out.println("\nChecking for existing constraint...");
            String checkSql = "SELECT constraint_name FROM user_constraints " +
                            "WHERE table_name = 'OPENING_CASH_BALANCE' " +
                            "AND constraint_type = 'U'";

            Statement stmt = connection.createStatement();
            ResultSet rs = stmt.executeQuery(checkSql);

            boolean hasConstraint = false;
            while (rs.next()) {
                String constraintName = rs.getString("constraint_name");
                System.out.println("Found existing unique constraint: " + constraintName);
                hasConstraint = true;
            }
            rs.close();

            if (hasConstraint) {
                System.out.println("\nUnique constraint already exists. No action needed.");
            } else {
                System.out.println("\nNo unique constraint found. Adding constraint...");

                // Add unique constraint
                String alterSql = "ALTER TABLE opening_cash_balance " +
                                "ADD CONSTRAINT uk_opening_balance UNIQUE (balance_date, comp_code)";

                try {
                    stmt.execute(alterSql);
                    System.out.println("SUCCESS: Unique constraint added successfully!");
                    System.out.println("The constraint prevents duplicate opening balances for the same date and company.");
                } catch (SQLException e) {
                    if (e.getErrorCode() == 1) {
                        System.out.println("\nWARNING: Cannot add constraint - duplicate data exists!");
                        System.out.println("You have multiple opening balances for the same date and company.");
                        System.out.println("\nFinding duplicates...");

                        String findDuplicates = "SELECT balance_date, comp_code, COUNT(*) as cnt " +
                                              "FROM opening_cash_balance " +
                                              "GROUP BY balance_date, comp_code " +
                                              "HAVING COUNT(*) > 1";

                        ResultSet dupRs = stmt.executeQuery(findDuplicates);
                        System.out.println("\nDuplicate entries found:");
                        System.out.println("Date\t\tCompany\tCount");
                        System.out.println("----------------------------------------");
                        while (dupRs.next()) {
                            System.out.println(dupRs.getDate("balance_date") + "\t" +
                                             dupRs.getString("comp_code") + "\t" +
                                             dupRs.getInt("cnt"));
                        }
                        dupRs.close();

                        System.out.println("\nPlease remove duplicate entries before adding the constraint.");
                        System.out.println("You can delete duplicates using the Opening Cash Balance form.");
                    } else {
                        throw e;
                    }
                }
            }

            stmt.close();

        } catch (SQLException ex) {
            System.out.println("Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
