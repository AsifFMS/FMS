import java.sql.*;

public class PermissionManager {
    private Connection connection;
    
    public PermissionManager(Connection conn) {
        this.connection = conn;
    }
    
    public boolean hasPermission(String username, String permissionCode) {
        if (connection == null) {
            System.out.println("⚠️  No database connection - denying permission for safety");
            return false;
        }

        try {
            // First check if user is ADMIN - ADMINs have access to everything
            String userTypeSql = "SELECT user_type FROM users WHERE username = ?";
            PreparedStatement userTypeStmt = connection.prepareStatement(userTypeSql);
            userTypeStmt.setString(1, username);
            ResultSet userTypeRs = userTypeStmt.executeQuery();

            if (userTypeRs.next()) {
                String userType = userTypeRs.getString("user_type");
                userTypeRs.close();
                userTypeStmt.close();

                // If ADMIN, grant all permissions
                if ("ADMIN".equals(userType)) {
                    return true;
                }
            } else {
                // User not found
                userTypeRs.close();
                userTypeStmt.close();
                System.out.println("❌ User not found: " + username);
                return false;
            }

            // For non-ADMIN users, check specific permission in USER_PERMISSIONS table
            String sql = "SELECT COUNT(*) FROM user_permissions WHERE username = ? AND permission_code = ? AND granted = 'Y'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, permissionCode);

            ResultSet rs = stmt.executeQuery();
            rs.next();
            int count = rs.getInt(1);

            rs.close();
            stmt.close();

            boolean hasPermission = count > 0;

            // Only log denials to reduce console spam
            if (!hasPermission) {
                System.out.println("❌ Permission DENIED: " + username + " -> " + permissionCode);
            }

            return hasPermission;

        } catch (SQLException e) {
            System.err.println("❌ Database error in PermissionManager: " + e.getMessage());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Error Code: " + e.getErrorCode());

            // For safety, return false if there's an error
            return false;
        }
    }
}