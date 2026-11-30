package flightreservation.data;

import flightreservation.entity.CreditCardPayment;
import flightreservation.entity.DebitCardPayment;
import flightreservation.entity.Payment;
import flightreservation.entity.PaymentStrategy;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Optional;

/** Data access for the payments table. Only the last 4 card digits are ever stored. */
public class PaymentDAO {

    private static final String MASK = "************";

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static Payment map(ResultSet rs) throws SQLException {
        String last4 = rs.getString("card_last4");
        String masked = MASK + (last4 == null ? "" : last4);
        PaymentStrategy method = "DEBIT_CARD".equals(rs.getString("method"))
                ? new DebitCardPayment(masked, "")
                : new CreditCardPayment(masked, "", "", "");
        return new Payment(rs.getInt("payment_id"), rs.getDouble("amount"),
                rs.getObject("payment_date", LocalDate.class), rs.getString("status"), method);
    }

    private static String methodName(PaymentStrategy m) {
        return m instanceof DebitCardPayment ? "DEBIT_CARD" : "CREDIT_CARD";
    }

    private static String last4(PaymentStrategy m) {
        String number = null;
        if (m instanceof CreditCardPayment c) {
            number = c.getCardNumber();
        } else if (m instanceof DebitCardPayment d) {
            number = d.getCardNumber();
        }
        if (number == null) {
            return null;
        }
        String digits = number.replaceAll("\\D", "");
        return digits.length() >= 4 ? digits.substring(digits.length() - 4) : digits;
    }

    /** Inserts the payment for a reservation and returns the generated payment id. */
    public int insert(Payment p, int reservationId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO payments (reservation_id, amount, method, card_last4, status, payment_date) "
                        + "VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, reservationId);
            ps.setBigDecimal(2, java.math.BigDecimal.valueOf(p.getAmount()));
            ps.setString(3, methodName(p.getMethod()));
            ps.setString(4, last4(p.getMethod()));
            ps.setString(5, p.getStatus());
            ps.setObject(6, p.getDate());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save payment: " + e.getMessage(), e);
        }
    }

    public boolean update(Payment p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE payments SET amount=?, status=? WHERE payment_id=?")) {
            ps.setBigDecimal(1, java.math.BigDecimal.valueOf(p.getAmount()));
            ps.setString(2, p.getStatus());
            ps.setInt(3, p.getPaymentID());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update payment: " + e.getMessage(), e);
        }
    }

    /** The most recent payment of a reservation, if any. */
    public Optional<Payment> findByReservation(int reservationId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM payments WHERE reservation_id=? ORDER BY payment_id DESC LIMIT 1")) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load payment: " + e.getMessage(), e);
        }
    }
}
