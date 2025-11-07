import java.sql.*;

/**
 * Diagnostic utility to check customers table structure and fix common issues
 */
public class CheckCustomerTable {
    public static void main(String[] args) {
        String jdbcUrl = "jdbc:oracle:thin:@localhost:1521:ORCL";
        String username = "c##fms_owner";
        String password = "fms123";

        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            System.out.println("✓ Connected to database successfully!\n");

            // Check if CUSTOMERS table exists
            System.out.println("==============================================");
            System.out.println("1. Checking CUSTOMERS table...");
            System.out.println("==============================================");

            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet tables = metaData.getTables(null, username.toUpperCase(), "CUSTOMERS", null);

            if (tables.next()) {
                System.out.println("✓ CUSTOMERS table exists\n");

                // Show table structure
                System.out.println("Table Columns:");
                System.out.println("----------------------------------------------");
                ResultSet columns = metaData.getColumns(null, username.toUpperCase(), "CUSTOMERS", null);

                while (columns.next()) {
                    String columnName = columns.getString("COLUMN_NAME");
                    String dataType = columns.getString("TYPE_NAME");
                    int columnSize = columns.getInt("COLUMN_SIZE");
                    String nullable = columns.getString("IS_NULLABLE");

                    System.out.printf("  %-25s %-15s Size: %-5d Nullable: %s\n",
                            columnName, dataType, columnSize, nullable);
                }
                columns.close();

                // Check for outstanding_balance column
                System.out.println("\n----------------------------------------------");
                ResultSet outstandingCol = metaData.getColumns(null, username.toUpperCase(), "CUSTOMERS", "OUTSTANDING_BALANCE");
                if (outstandingCol.next()) {
                    System.out.println("✓ OUTSTANDING_BALANCE column exists");
                } else {
                    System.out.println("⚠ OUTSTANDING_BALANCE column is MISSING!");
                    System.out.println("  This column should exist. Adding it now...");

                    try {
                        Statement stmt = connection.createStatement();
                        stmt.execute("ALTER TABLE customers ADD outstanding_balance NUMBER(15,2) DEFAULT 0");
                        System.out.println("✓ OUTSTANDING_BALANCE column added successfully!");
                        stmt.close();
                    } catch (SQLException e) {
                        System.out.println("✗ Failed to add column: " + e.getMessage());
                    }
                }
                outstandingCol.close();

            } else {
                System.out.println("✗ CUSTOMERS table does NOT exist!");
                System.out.println("\nThe table needs to be created. Would you like to:");
                System.out.println("  1. Run the main application which will create the table");
                System.out.println("  2. Restore from a backup");
            }
            tables.close();

            // Check if seq_customers sequence exists
            System.out.println("\n==============================================");
            System.out.println("2. Checking SEQ_CUSTOMERS sequence...");
            System.out.println("==============================================");

            String checkSeqSql = "SELECT sequence_name FROM user_sequences WHERE sequence_name = 'SEQ_CUSTOMERS'";
            Statement stmt = connection.createStatement();
            ResultSet seqRs = stmt.executeQuery(checkSeqSql);

            if (seqRs.next()) {
                System.out.println("✓ SEQ_CUSTOMERS sequence exists\n");

                // Show sequence details
                String seqDetailsSql = "SELECT last_number, increment_by, min_value, max_value " +
                                      "FROM user_sequences WHERE sequence_name = 'SEQ_CUSTOMERS'";
                ResultSet seqDetails = stmt.executeQuery(seqDetailsSql);
                if (seqDetails.next()) {
                    System.out.println("Sequence Details:");
                    System.out.println("  Last Number: " + seqDetails.getLong("last_number"));
                    System.out.println("  Increment By: " + seqDetails.getInt("increment_by"));
                    System.out.println("  Min Value: " + seqDetails.getLong("min_value"));
                    System.out.println("  Max Value: " + seqDetails.getLong("max_value"));
                }
                seqDetails.close();

            } else {
                System.out.println("✗ SEQ_CUSTOMERS sequence does NOT exist!");
                System.out.println("  Creating sequence now...");

                try {
                    stmt.execute("CREATE SEQUENCE seq_customers START WITH 1 INCREMENT BY 1");
                    System.out.println("✓ SEQ_CUSTOMERS sequence created successfully!");
                } catch (SQLException e) {
                    System.out.println("✗ Failed to create sequence: " + e.getMessage());
                }
            }
            seqRs.close();

            // Check data count
            System.out.println("\n==============================================");
            System.out.println("3. Checking customer data...");
            System.out.println("==============================================");

            try {
                String countSql = "SELECT COUNT(*) as cnt FROM customers";
                ResultSet countRs = stmt.executeQuery(countSql);
                if (countRs.next()) {
                    int count = countRs.getInt("cnt");
                    System.out.println("Total customers in database: " + count);

                    if (count > 0) {
                        System.out.println("\nSample customers:");
                        String sampleSql = "SELECT cust_code, cust_name, comp_code, is_active " +
                                         "FROM customers WHERE ROWNUM <= 5 ORDER BY cust_code";
                        ResultSet sampleRs = stmt.executeQuery(sampleSql);

                        System.out.println("----------------------------------------------");
                        System.out.printf("%-15s %-30s %-10s %-8s\n", "Code", "Name", "Company", "Active");
                        System.out.println("----------------------------------------------");

                        while (sampleRs.next()) {
                            System.out.printf("%-15s %-30s %-10s %-8s\n",
                                    sampleRs.getString("cust_code"),
                                    sampleRs.getString("cust_name"),
                                    sampleRs.getString("comp_code"),
                                    sampleRs.getString("is_active"));
                        }
                        sampleRs.close();
                    }
                }
                countRs.close();
            } catch (SQLException e) {
                System.out.println("✗ Error reading customer data: " + e.getMessage());
            }

            stmt.close();

            System.out.println("\n==============================================");
            System.out.println("DIAGNOSTIC COMPLETE");
            System.out.println("==============================================");

        } catch (SQLException ex) {
            System.out.println("✗ Database connection error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
