import java.sql.*;

public class SetupSupplierPaymentSchema {

    public static void main(String[] args) {
        String url = "jdbc:oracle:thin:@localhost:1521:XE";
        String username = "C##FMS_OWNER";
        String password = "user";

        Connection conn = null;

        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            System.out.println("Connecting to database...");
            conn = DriverManager.getConnection(url, username, password);
            conn.setAutoCommit(false);
            System.out.println("✓ Connected successfully!\n");

            Statement stmt = conn.createStatement();

            // 1. Create supplier_payments table
            System.out.println("STEP 1: Creating supplier_payments table...");
            try {
                String createTable = "CREATE TABLE supplier_payments (" +
                    "payment_id NUMBER PRIMARY KEY, " +
                    "payment_date DATE NOT NULL, " +
                    "supplier_code VARCHAR2(20) NOT NULL, " +
                    "comp_code VARCHAR2(10) NOT NULL, " +
                    "invoice_no VARCHAR2(50), " +
                    "payment_amount NUMBER(15,2) NOT NULL, " +
                    "payment_mode VARCHAR2(20) DEFAULT 'CASH', " +
                    "remarks VARCHAR2(500), " +
                    "created_by VARCHAR2(50), " +
                    "created_date DATE DEFAULT SYSDATE, " +
                    "CONSTRAINT chk_payment_amount CHECK (payment_amount > 0)" +
                    ")";
                stmt.executeUpdate(createTable);
                System.out.println("  ✓ Created supplier_payments table");
            } catch (SQLException e) {
                if (e.getErrorCode() == 955) {
                    System.out.println("  ⚠ supplier_payments table already exists");
                } else {
                    throw e;
                }
            }

            // 2. Create sequence
            System.out.println("\nSTEP 2: Creating sequence...");
            try {
                stmt.executeUpdate("CREATE SEQUENCE seq_supplier_payments START WITH 1 INCREMENT BY 1");
                System.out.println("  ✓ Created seq_supplier_payments");
            } catch (SQLException e) {
                if (e.getErrorCode() == 955) {
                    System.out.println("  ⚠ seq_supplier_payments already exists");
                } else {
                    throw e;
                }
            }

            // 3. Create indexes
            System.out.println("\nSTEP 3: Creating indexes...");
            try {
                stmt.executeUpdate("CREATE INDEX idx_sp_supplier ON supplier_payments(supplier_code, comp_code)");
                System.out.println("  ✓ Created idx_sp_supplier");
            } catch (SQLException e) {
                if (e.getErrorCode() == 955) {
                    System.out.println("  ⚠ idx_sp_supplier already exists");
                }
            }
            try {
                stmt.executeUpdate("CREATE INDEX idx_sp_date ON supplier_payments(payment_date)");
                System.out.println("  ✓ Created idx_sp_date");
            } catch (SQLException e) {
                if (e.getErrorCode() == 955) {
                    System.out.println("  ⚠ idx_sp_date already exists");
                }
            }
            try {
                stmt.executeUpdate("CREATE INDEX idx_sp_company ON supplier_payments(comp_code)");
                System.out.println("  ✓ Created idx_sp_company");
            } catch (SQLException e) {
                if (e.getErrorCode() == 955) {
                    System.out.println("  ⚠ idx_sp_company already exists");
                }
            }

            // 4. Check/Create cash_balance table
            System.out.println("\nSTEP 4: Checking cash_balance table...");
            try {
                String createCashBalance = "CREATE TABLE cash_balance (" +
                    "trans_id NUMBER PRIMARY KEY, " +
                    "trans_date DATE NOT NULL, " +
                    "trans_type VARCHAR2(50) NOT NULL, " +
                    "description VARCHAR2(500), " +
                    "debit_amount NUMBER(15,2) DEFAULT 0, " +
                    "credit_amount NUMBER(15,2) DEFAULT 0, " +
                    "comp_code VARCHAR2(10) NOT NULL, " +
                    "created_by VARCHAR2(50), " +
                    "created_date DATE DEFAULT SYSDATE, " +
                    "CONSTRAINT chk_cb_amounts CHECK (debit_amount >= 0 AND credit_amount >= 0)" +
                    ")";
                stmt.executeUpdate(createCashBalance);
                System.out.println("  ✓ Created cash_balance table");

                stmt.executeUpdate("CREATE SEQUENCE seq_cash_balance START WITH 1 INCREMENT BY 1");
                System.out.println("  ✓ Created seq_cash_balance");
            } catch (SQLException e) {
                if (e.getErrorCode() == 955) {
                    System.out.println("  ⚠ cash_balance table already exists");
                } else {
                    throw e;
                }
            }

            // 5. Add outstanding_balance to suppliers if missing
            System.out.println("\nSTEP 5: Updating suppliers table...");
            try {
                stmt.executeUpdate("ALTER TABLE suppliers ADD outstanding_balance NUMBER(15,2) DEFAULT 0");
                System.out.println("  ✓ Added outstanding_balance column to suppliers");
            } catch (SQLException e) {
                if (e.getErrorCode() == 1430) {
                    System.out.println("  ⚠ outstanding_balance column already exists");
                } else {
                    throw e;
                }
            }

            // 6. Verify setup
            System.out.println("\nSTEP 6: Verifying setup...");
            ResultSet rs = stmt.executeQuery(
                "SELECT table_name FROM user_tables WHERE table_name IN ('SUPPLIER_PAYMENTS', 'CASH_BALANCE')"
            );
            int tableCount = 0;
            while (rs.next()) {
                System.out.println("  ✓ Found table: " + rs.getString("table_name"));
                tableCount++;
            }
            rs.close();

            if (tableCount == 2) {
                System.out.println("\n✓ All tables verified!");
            }

            conn.commit();
            stmt.close();

            System.out.println("\n========================================");
            System.out.println("SCHEMA SETUP COMPLETED SUCCESSFULLY!");
            System.out.println("========================================");
            System.out.println("\nYou can now use:");
            System.out.println("  - Supplier Payment Form (Transactions > Supplier Payment)");
            System.out.println("  - Supplier Ledger (Reports > Supplier Ledger)");

        } catch (ClassNotFoundException e) {
            System.err.println("✗ Oracle JDBC Driver not found!");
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
}
