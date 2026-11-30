package flightreservation.data;

import flightreservation.entity.Flight;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Data access for the flights table (keyed by flight number). */
public class FlightDAO {

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static Flight map(ResultSet rs) throws SQLException {
        return new Flight(rs.getString("flight_number"), rs.getString("airline"), rs.getString("origin"),
                rs.getString("destination"), rs.getObject("departure_date", LocalDate.class),
                rs.getObject("departure_time", LocalTime.class), rs.getObject("arrival_time", LocalTime.class),
                rs.getDouble("price"), rs.getInt("capacity"), rs.getInt("booked_seats"), rs.getString("status"));
    }

    /** Blank/null criteria are ignored. */
    public List<Flight> search(String origin, String destination, LocalDate date, String airline) {
        StringBuilder sql = new StringBuilder("SELECT * FROM flights WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (notBlank(origin)) {
            sql.append("AND origin LIKE ? ");
            params.add("%" + origin.trim() + "%");
        }
        if (notBlank(destination)) {
            sql.append("AND destination LIKE ? ");
            params.add("%" + destination.trim() + "%");
        }
        if (date != null) {
            sql.append("AND departure_date = ? ");
            params.add(date);
        }
        if (notBlank(airline)) {
            sql.append("AND airline LIKE ? ");
            params.add("%" + airline.trim() + "%");
        }
        sql.append("ORDER BY departure_date, departure_time");
        List<Flight> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Flight search failed: " + e.getMessage(), e);
        }
        return list;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    public Optional<Flight> find(String flightNumber) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM flights WHERE flight_number=?")) {
            ps.setString(1, flightNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load flight: " + e.getMessage(), e);
        }
    }

    public void insert(Flight f) {
        String sql = "INSERT INTO flights (airline, origin, destination, departure_date, departure_time, "
                + "arrival_time, price, capacity, booked_seats, status, flight_number) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        run(sql, f);
    }

    public boolean update(Flight f) {
        String sql = "UPDATE flights SET airline=?, origin=?, destination=?, departure_date=?, departure_time=?, "
                + "arrival_time=?, price=?, capacity=?, booked_seats=?, status=? WHERE flight_number=?";
        return run(sql, f) > 0;
    }

    private int run(String sql, Flight f) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, f.getAirline());
            ps.setString(2, f.getOrigin());
            ps.setString(3, f.getDestination());
            ps.setObject(4, f.getDepartureDate());
            ps.setObject(5, f.getDepartureTime());
            ps.setObject(6, f.getArrivalTime());
            ps.setBigDecimal(7, java.math.BigDecimal.valueOf(f.getPrice()));
            ps.setInt(8, f.getCapacity());
            ps.setInt(9, f.getBookedSeats());
            ps.setString(10, f.getStatus());
            ps.setString(11, f.getFlightNumber());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save flight " + f.getFlightNumber() + ": " + e.getMessage(), e);
        }
    }

    public boolean delete(String flightNumber) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM flights WHERE flight_number=?")) {
            ps.setString(1, flightNumber);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete flight: " + e.getMessage(), e);
        }
    }
}
