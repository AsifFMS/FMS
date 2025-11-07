import java.sql.*;

public class FixProductConstraint {

    public static void main(String[] args) {
        // Database connection details
        String url = "jdbc:oracle:thin:@localhost:1521:XE";  // Updated to match your setup
        String username = "C##FMS_OWNER";
        String password = "";

        if (args.length > 0) {
            password = args[0];
        } else {
            // Try reading from console
            java.io.Console console = System.console();
            if (console != null) {
                System.out.print("Enter database password for " + username + ": ");
                char[] passwordChars = console.readPassword();
                password = new String(passwordChars);
            } else {
                System.out.println("Usage: java FixProductConstraint <password>");
                System.out.println("Or run from command prompt (not IDE) for interactive password prompt");
                return;
            }
        }

        Connection conn = null;

        try {
            // Load Oracle JDBC Driver
            Class.forName("oracle.jdbc.driver.OracleDriver");

            // Establish connection
            System.out.println("Connecting to database...");
            conn = DriverManager.getConnection(url, username, password);
            conn.setAutoCommit(false);
            System.out.println("✓ Connected successfully!\n");

            // Step 1: Identify the constraint
            System.out.println("STEP 1: Identifying constraint SYS_C008343...");
            String querySql = "SELECT uc.constraint_name, uc.constraint_type, uc.table_name, " +
                             "LISTAGG(ucc.column_name, ', ') WITHIN GROUP (ORDER BY ucc.position) as columns " +
                             "FROM user_constraints uc " +
                             "JOIN user_cons_columns ucc ON uc.constraint_name = ucc.constraint_name " +
                             "WHERE uc.constraint_name = 'SYS_C008343' " +
                             "GROUP BY uc.constraint_name, uc.constraint_type, uc.table_name";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(querySql);

            if (rs.next()) {
                System.out.println("  Constraint: " + rs.getString("constraint_name"));
                System.out.println("  Type: " + rs.getString("constraint_type"));
                System.out.println("  Table: " + rs.getString("table_name"));
                System.out.println("  Columns: " + rs.getString("columns"));
                System.out.println("✓ Constraint found!\n");
            } else {
                System.out.println("⚠ Constraint SYS_C008343 not found!");
                System.out.println("Let me search for unique constraints on PRODUCTS table...\n");

                String searchSql = "SELECT uc.constraint_name, " +
                                  "LISTAGG(ucc.column_name, ', ') WITHIN GROUP (ORDER BY ucc.position) as columns " +
                                  "FROM user_constraints uc " +
                                  "JOIN user_cons_columns ucc ON uc.constraint_name = ucc.constraint_name " +
                                  "WHERE uc.table_name = 'PRODUCTS' AND uc.constraint_type = 'U' " +
                                  "GROUP BY uc.constraint_name";

                ResultSet searchRs = stmt.executeQuery(searchSql);
                System.out.println("Unique constraints on PRODUCTS table:");
                boolean found = false;
                String targetConstraint = null;
                while (searchRs.next()) {
                    String constraintName = searchRs.getString("constraint_name");
                    String columns = searchRs.getString("columns");
                    System.out.println("  - " + constraintName + " on columns: " + columns);

                    // Check if this is a constraint on prod_code alone
                    if (columns.equals("PROD_CODE")) {
                        targetConstraint = constraintName;
                        found = true;
                    }
                }
                searchRs.close();

                if (!found) {
                    System.out.println("\n✗ No unique constraint on PROD_CODE alone found.");
                    System.out.println("The constraint may have been fixed already or has a different name.");
                    stmt.close();
                    return;
                }

                System.out.println("\n✓ Found constraint on PROD_CODE alone: " + targetConstraint);
                System.out.println("Proceeding to fix this constraint...\n");

                // Update to use the found constraint
                dropAndRecreateConstraint(conn, targetConstraint);
                stmt.close();
                return;
            }
            rs.close();
            stmt.close();

            // Step 2 & 3: Drop and recreate
            dropAndRecreateConstraint(conn, "SYS_C008343");

        } catch (ClassNotFoundException e) {
            System.err.println("✗ Oracle JDBC Driver not found!");
            System.err.println("Make sure ojdbc11.jar is in the classpath");
            e.printStackTrace();
        } catch (SQLException e) {
            System.err.println("✗ Database error: " + e.getMessage());
            e.printStackTrace();
            try {
                if (conn != null) {
                    conn.rollback();
                    System.out.println("\n⚠ Changes rolled back");
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        } finally {
            try {
                if (conn != null && !conn.isClosed()) {
                    conn.close();
                    System.out.println("\n✓ Database connection closed");
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private static void dropAndRecreateConstraint(Connection conn, String constraintName) throws SQLException {
        Statement stmt = conn.createStatement();

        // Step 2: Drop the constraint
        System.out.println("STEP 2: Dropping constraint " + constraintName + "...");
        try {
            String dropSql = "ALTER TABLE products DROP CONSTRAINT " + constraintName;
            stmt.executeUpdate(dropSql);
            System.out.println("✓ Constraint dropped successfully!\n");
        } catch (SQLException e) {
            if (e.getErrorCode() == 2443) { // ORA-02443: Cannot drop constraint - does not exist
                System.out.println("⚠ Constraint does not exist or was already dropped\n");
            } else {
                throw e;
            }
        }

        // Step 3: Add the correct composite unique constraint
        System.out.println("STEP 3: Creating new composite unique constraint...");
        String createSql = "ALTER TABLE products " +
                          "ADD CONSTRAINT uk_products_code_company UNIQUE (prod_code, comp_code)";

        try {
            stmt.executeUpdate(createSql);
            System.out.println("✓ New constraint 'uk_products_code_company' created successfully!\n");
        } catch (SQLException e) {
            if (e.getErrorCode() == 2261) { // ORA-02261: constraint already exists
                System.out.println("⚠ Constraint uk_products_code_company already exists\n");
            } else {
                throw e;
            }
        }

        // Step 4: Verify
        System.out.println("STEP 4: Verifying the fix...");
        String verifySql = "SELECT constraint_name, " +
                          "LISTAGG(column_name, ', ') WITHIN GROUP (ORDER BY position) as columns " +
                          "FROM user_cons_columns " +
                          "WHERE constraint_name = 'UK_PRODUCTS_CODE_COMPANY' " +
                          "GROUP BY constraint_name";

        ResultSet verifyRs = stmt.executeQuery(verifySql);
        if (verifyRs.next()) {
            System.out.println("  Constraint: " + verifyRs.getString("constraint_name"));
            System.out.println("  Columns: " + verifyRs.getString("columns"));
            System.out.println("✓ Verification successful!\n");
        } else {
            System.out.println("⚠ Could not verify new constraint\n");
        }
        verifyRs.close();

        // Commit the changes
        conn.commit();
        System.out.println("✓ All changes committed to database!\n");
        System.out.println("========================================");
        System.out.println("DATABASE FIX COMPLETED SUCCESSFULLY!");
        System.out.println("========================================");
        System.out.println("\nYou can now add products with the same code in different companies.");

        stmt.close();
    }
}
