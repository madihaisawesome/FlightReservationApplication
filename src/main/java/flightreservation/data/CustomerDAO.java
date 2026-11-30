package flightreservation.data;

import flightreservation.entity.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Data access for customers (a customers row joined with its users row). */
public class CustomerDAO {

    private static final String SELECT =
            "SELECT c.customer_id, u.username, u.password_hash, u.full_name, u.email, u.phone "
                    + "FROM customers c JOIN users u ON u.user_id = c.user_id ";

    private final DatabaseManager db = DatabaseManager.getInstance();
    private final UserDAO userDAO = new UserDAO();

    private static Customer map(ResultSet rs) throws SQLException {
        return new Customer(rs.getInt("customer_id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("full_name"), rs.getString("email"), rs.getString("phone"));
    }

    /** Creates the user account and the customer row; returns the new customer id. */
    public int insert(Customer c) {
        return db.inTransaction(() -> {
            try {
                Connection con = db.getConnection();
                int userId = userDAO.insert(con, c.getUsername(), c.getPassword(), "CUSTOMER",
                        c.getName(), c.getEmail(), c.getPhone());
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO customers (user_id) VALUES (?)", java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, userId);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) {
                        k.next();
                        return k.getInt(1);
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Cannot add customer: " + e.getMessage(), e);
            }
        });
    }

    public boolean update(Customer c) {
        String sql = "UPDATE users u JOIN customers cu ON cu.user_id = u.user_id "
                + "SET u.username=?, u.password_hash=?, u.full_name=?, u.email=?, u.phone=? "
                + "WHERE cu.customer_id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, c.getUsername());
            ps.setString(2, c.getPassword());
            ps.setString(3, c.getName());
            ps.setString(4, c.getEmail());
            ps.setString(5, c.getPhone());
            ps.setInt(6, c.getCustomerID());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update customer: " + e.getMessage(), e);
        }
    }

    /** Deletes the user account; the customers row (and its cancelled reservations) cascade. */
    public boolean delete(int customerId) {
        String sql = "DELETE u FROM users u JOIN customers c ON c.user_id = u.user_id WHERE c.customer_id=?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setInt(1, customerId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete customer: " + e.getMessage(), e);
        }
    }

    public Optional<Customer> findById(int customerId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(SELECT + "WHERE c.customer_id=?")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load customer: " + e.getMessage(), e);
        }
    }

    public List<Customer> findAll() {
        List<Customer> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(SELECT + "ORDER BY u.full_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load customers: " + e.getMessage(), e);
        }
        return list;
    }
}
