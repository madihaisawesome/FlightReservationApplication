package flightreservation.data;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Data access for the reservations table. Returns raw rows; DatabaseManager assembles the
 * Reservation entity (customer, flight, payment) from them.
 */
public class ReservationDAO {

    /** Raw reservations-table row. */
    public record ReservationRow(int reservationId, int customerId, String flightNumber, int numSeats,
                                 List<String> seatNumbers, LocalDate bookingDate, String status) {
    }

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static ReservationRow map(ResultSet rs) throws SQLException {
        return new ReservationRow(rs.getInt("reservation_id"), rs.getInt("customer_id"),
                rs.getString("flight_number"), rs.getInt("num_seats"), split(rs.getString("seat_numbers")),
                rs.getObject("booking_date", LocalDate.class), rs.getString("status"));
    }

    private static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(csv.split(",")));
    }

    public int insert(int customerId, String flightNumber, int numSeats, List<String> seats,
                      LocalDate bookingDate, String status) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO reservations (customer_id, flight_number, num_seats, seat_numbers, booking_date, status) "
                        + "VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setString(2, flightNumber);
            ps.setInt(3, numSeats);
            ps.setString(4, String.join(",", seats));
            ps.setObject(5, bookingDate);
            ps.setString(6, status);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save reservation: " + e.getMessage(), e);
        }
    }

    public boolean update(int reservationId, int numSeats, List<String> seats, String status) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE reservations SET num_seats=?, seat_numbers=?, status=? WHERE reservation_id=?")) {
            ps.setInt(1, numSeats);
            ps.setString(2, String.join(",", seats));
            ps.setString(3, status);
            ps.setInt(4, reservationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update reservation: " + e.getMessage(), e);
        }
    }

    public Optional<ReservationRow> findById(int id) {
        List<ReservationRow> rows = query("SELECT * FROM reservations WHERE reservation_id=?", id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public List<ReservationRow> findByCustomer(int customerId) {
        return query("SELECT * FROM reservations WHERE customer_id=? ORDER BY booking_date DESC, reservation_id DESC",
                customerId);
    }

    private List<ReservationRow> query(String sql, Object... params) {
        List<ReservationRow> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load reservations: " + e.getMessage(), e);
        }
        return list;
    }

    /** Seats currently held by active (non-cancelled) reservations on a flight. */
    public Set<String> takenSeats(String flightNumber) {
        Set<String> taken = new HashSet<>();
        for (ReservationRow r : query(
                "SELECT * FROM reservations WHERE flight_number=? AND status<>'CANCELLED'", flightNumber)) {
            taken.addAll(r.seatNumbers());
        }
        return taken;
    }

    public int countActiveForFlight(String flightNumber) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM reservations WHERE flight_number=? AND status<>'CANCELLED'")) {
            ps.setString(1, flightNumber);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e.getMessage(), e);
        }
    }
}
