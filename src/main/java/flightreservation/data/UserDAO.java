package flightreservation.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/** Data access for the users table (login lookups and account creation). */
public class UserDAO {

    private static final String SELECT =
            "SELECT u.user_id, u.username, u.password_hash, u.role, u.full_name, u.email, u.phone, "
                    + "COALESCE(c.customer_id, 0) AS customer_id "
                    + "FROM users u LEFT JOIN customers c ON c.user_id = u.user_id ";

    private final DatabaseManager db = DatabaseManager.getInstance();

    public Optional<UserRow> findByUsername(String username) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(SELECT + "WHERE u.username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UserRow(rs.getInt("user_id"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getString("role"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("phone"), rs.getInt("customer_id")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load user: " + e.getMessage(), e);
        }
    }

    public boolean usernameExists(String username) {
        return findByUsername(username).isPresent();
    }

    /** Inserts a users row and returns its generated id. */
    public int insert(Connection c, String username, String passwordHash, String role,
                      String fullName, String email, String phone) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users (username, password_hash, role, full_name, email, phone) VALUES (?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, role);
            ps.setString(4, fullName);
            ps.setString(5, email);
            ps.setString(6, phone);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }
}
