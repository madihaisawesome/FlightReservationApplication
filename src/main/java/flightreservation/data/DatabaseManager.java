package flightreservation.data;

import flightreservation.entity.Customer;
import flightreservation.entity.Flight;
import flightreservation.entity.Payment;
import flightreservation.entity.Promotion;
import flightreservation.entity.Reservation;
import flightreservation.entity.User;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.function.Supplier;

/**
 * <<data>> <<singleton>> DatabaseManager — the single entry point to persistence (MySQL).
 *
 * It owns the connection, creates the schema and seed data on first run, and exposes the
 * operations of the class diagram. Each operation is delegated to a DAO, so SQL lives only in
 * the DAO classes. Operations that must succeed or fail together (a reservation and the seat
 * count of its flight) run in one transaction.
 *
 * Settings come from db.properties (db.host, db.port, db.user, db.password) in the working
 * directory, or from the environment variables DB_HOST, DB_PORT, DB_USER, DB_PASSWORD.
 */
public final class DatabaseManager {

    public static final String DB_NAME = "flight_reservation_db";

    private static DatabaseManager instance;

    private final String host;
    private final String port;
    private final String user;
    private final String password;
    private Connection connection;

    private UserDAO userDAO;
    private CustomerDAO customerDAO;
    private FlightDAO flightDAO;
    private ReservationDAO reservationDAO;
    private PaymentDAO paymentDAO;
    private PromotionDAO promotionDAO;

    private DatabaseManager() {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        } catch (IOException ignored) {
            // optional file
        }
        host = setting(p, "db.host", "DB_HOST", "localhost");
        port = setting(p, "db.port", "DB_PORT", "3306");
        user = setting(p, "db.user", "DB_USER", "root");
        password = setting(p, "db.password", "DB_PASSWORD", "");
    }

    private static String setting(Properties p, String key, String env, String def) {
        String v = System.getenv(env);
        if (v != null && !v.isBlank()) {
            return v;
        }
        return p.getProperty(key, def);
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
            // DAOs call getInstance() themselves, so they are created once instance is set.
            instance.userDAO = new UserDAO();
            instance.customerDAO = new CustomerDAO();
            instance.flightDAO = new FlightDAO();
            instance.reservationDAO = new ReservationDAO();
            instance.paymentDAO = new PaymentDAO();
            instance.promotionDAO = new PromotionDAO();
        }
        return instance;
    }

    // ------------------------------------------------------------------ connection

    private String urlFor(String db) {
        return "jdbc:mysql://" + host + ":" + port + "/" + db
                + "?useSSL=false&allowPublicKeyRetrieval=true";
    }

    /** Returns the shared connection, reconnecting if it was closed or dropped. */
    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = DriverManager.getConnection(urlFor(DB_NAME), user, password);
            }
            return connection;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot connect to the database: " + e.getMessage(), e);
        }
    }

    /** Runs work in one transaction: commit on success, rollback on any failure. */
    public synchronized <T> T inTransaction(Supplier<T> work) {
        Connection c = getConnection();
        try {
            boolean previous = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                T result = work.get();
                c.commit();
                return result;
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(previous);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ users and customers

    /** Raw user row for a username (the control layer builds the User through the UserFactory). */
    public Optional<UserRow> getUser(String username) {
        return userDAO.findByUsername(username);
    }

    public boolean usernameExists(String username) {
        return userDAO.usernameExists(username);
    }

    /** Inserts the customer (and its login account) and sets the generated customer id. */
    public void saveCustomer(Customer c) {
        c.setCustomerID(customerDAO.insert(c));
    }

    public boolean updateCustomer(Customer c) {
        return customerDAO.update(c);
    }

    public boolean deleteCustomer(int customerID) {
        return customerDAO.delete(customerID);
    }

    public Customer getCustomer(int customerID) {
        return customerDAO.findById(customerID).orElse(null);
    }

    public List<Customer> getAllCustomers() {
        return customerDAO.findAll();
    }

    /** All customers, i.e. the recipients of the monthly promotion e-mail. */
    public List<Customer> getCustomerEmails() {
        return customerDAO.findAll();
    }

    // ------------------------------------------------------------------ flights

    public List<Flight> getFlights(String origin, String destination, LocalDate date, String airline) {
        return flightDAO.search(origin, destination, date, airline);
    }

    public List<Flight> getAllFlights() {
        return flightDAO.search(null, null, null, null);
    }

    public Flight getFlight(String flightNumber) {
        return flightDAO.find(flightNumber).orElse(null);
    }

    public void saveFlight(Flight f) {
        flightDAO.insert(f);
    }

    public boolean updateFlight(Flight f) {
        return flightDAO.update(f);
    }

    public boolean deleteFlight(String flightNumber) {
        return flightDAO.delete(flightNumber);
    }

    public int countActiveReservations(String flightNumber) {
        return reservationDAO.countActiveForFlight(flightNumber);
    }

    /** Seat numbers held by active reservations of a flight. */
    public Set<String> getTakenSeats(String flightNumber) {
        return reservationDAO.takenSeats(flightNumber);
    }

    // ------------------------------------------------------------------ reservations and payments

    public Reservation getReservation(int reservationID) {
        return reservationDAO.findById(reservationID).map(this::assemble).orElse(null);
    }

    public List<Reservation> getReservationsByCustomer(int customerID) {
        Customer customer = getCustomer(customerID);
        List<Reservation> list = new ArrayList<>();
        if (customer == null) {
            return list;
        }
        for (ReservationDAO.ReservationRow row : reservationDAO.findByCustomer(customerID)) {
            Flight flight = getFlight(row.flightNumber());
            if (flight != null) {
                Reservation r = build(row, customer, flight);
                customer.addReservation(r);
                list.add(r);
            }
        }
        return list;
    }

    /** Saves a new reservation together with the new booked-seat count of its flight. */
    public void saveReservation(Reservation r) {
        inTransaction(() -> {
            r.setReservationID(reservationDAO.insert(r.getCustomer().getCustomerID(),
                    r.getFlight().getFlightNumber(), r.getNumSeats(), r.getSeatNumbers(),
                    r.getBookingDate(), r.getStatus()));
            flightDAO.update(r.getFlight());
            return null;
        });
    }

    /** Updates a reservation (seats, status, payment) together with its flight's seat count. */
    public void updateReservation(Reservation r) {
        inTransaction(() -> {
            reservationDAO.update(r.getReservationID(), r.getNumSeats(), r.getSeatNumbers(), r.getStatus());
            flightDAO.update(r.getFlight());
            if (r.getPayment() != null) {
                savePayment(r.getPayment(), r.getReservationID());
            }
            return null;
        });
    }

    /** Inserts the payment of a reservation, or updates it when it already has an id. */
    public void savePayment(Payment p, int reservationID) {
        if (p.getPaymentID() == 0) {
            p.setPaymentID(paymentDAO.insert(p, reservationID));
        } else {
            paymentDAO.update(p);
        }
    }

    private Reservation assemble(ReservationDAO.ReservationRow row) {
        Customer customer = getCustomer(row.customerId());
        Flight flight = getFlight(row.flightNumber());
        return (customer == null || flight == null) ? null : build(row, customer, flight);
    }

    private Reservation build(ReservationDAO.ReservationRow row, Customer customer, Flight flight) {
        Reservation r = new Reservation(row.reservationId(), customer, flight, row.numSeats(),
                row.seatNumbers(), row.bookingDate(), row.status());
        paymentDAO.findByReservation(row.reservationId()).ifPresent(r::setPayment);
        return r;
    }

    // ------------------------------------------------------------------ promotions

    public Promotion getPromotion(YearMonth month) {
        return promotionDAO.findByMonth(month).orElse(null);
    }

    /** Saves (or replaces) the promotion of its month and sets its generated id. */
    public void savePromotion(Promotion p) {
        p.setPromotionID(promotionDAO.upsert(p));
    }

    public void recordPromotionDelivery(Customer c, Promotion p) {
        promotionDAO.addDelivery(c.getCustomerID(), p.getPromotionID());
    }

    public List<Promotion> getUnseenPromotions(Customer c) {
        return promotionDAO.findUnseen(c.getCustomerID());
    }

    public void markPromotionSeen(Customer c, Promotion p) {
        promotionDAO.markSeen(c.getCustomerID(), p.getPromotionID());
    }

    // ------------------------------------------------------------------ schema + seed

    /** Creates the database, tables and seed data if they do not exist yet. */
    public void initialize() {
        try (Connection c = DriverManager.getConnection(urlFor(""), user, password);
             Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot connect to MySQL at " + host + ":" + port
                    + " as '" + user + "': " + e.getMessage(), e);
        }
        try (Statement s = getConnection().createStatement()) {
            for (String ddl : SCHEMA) {
                s.executeUpdate(ddl);
            }
            seed(getConnection());
        } catch (SQLException e) {
            throw new DataAccessException("Cannot initialise schema: " + e.getMessage(), e);
        }
    }

    private static final String[] SCHEMA = {
        "CREATE TABLE IF NOT EXISTS users ("
            + "user_id INT AUTO_INCREMENT PRIMARY KEY,"
            + "username VARCHAR(50) NOT NULL UNIQUE,"
            + "password_hash CHAR(64) NOT NULL,"
            + "role ENUM('CUSTOMER','AGENT','ADMIN') NOT NULL,"
            + "full_name VARCHAR(100) NOT NULL,"
            + "email VARCHAR(100),"
            + "phone VARCHAR(30))",
        "CREATE TABLE IF NOT EXISTS customers ("
            + "customer_id INT AUTO_INCREMENT PRIMARY KEY,"
            + "user_id INT NOT NULL UNIQUE,"
            + "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE)",
        "CREATE TABLE IF NOT EXISTS flights ("
            + "flight_number VARCHAR(10) PRIMARY KEY,"
            + "airline VARCHAR(60) NOT NULL,"
            + "origin VARCHAR(60) NOT NULL,"
            + "destination VARCHAR(60) NOT NULL,"
            + "departure_date DATE NOT NULL,"
            + "departure_time TIME NOT NULL,"
            + "arrival_time TIME NOT NULL,"
            + "price DECIMAL(10,2) NOT NULL,"
            + "capacity INT NOT NULL,"
            + "booked_seats INT NOT NULL DEFAULT 0,"
            + "status VARCHAR(20) NOT NULL DEFAULT 'Scheduled')",
        "CREATE TABLE IF NOT EXISTS reservations ("
            + "reservation_id INT AUTO_INCREMENT PRIMARY KEY,"
            + "customer_id INT NOT NULL,"
            + "flight_number VARCHAR(10) NOT NULL,"
            + "num_seats INT NOT NULL,"
            + "seat_numbers VARCHAR(255) NOT NULL,"
            + "booking_date DATE NOT NULL,"
            + "status VARCHAR(15) NOT NULL,"
            + "FOREIGN KEY (customer_id) REFERENCES customers(customer_id) ON DELETE CASCADE,"
            + "FOREIGN KEY (flight_number) REFERENCES flights(flight_number))",
        "CREATE TABLE IF NOT EXISTS payments ("
            + "payment_id INT AUTO_INCREMENT PRIMARY KEY,"
            + "reservation_id INT NOT NULL,"
            + "amount DECIMAL(10,2) NOT NULL,"
            + "method VARCHAR(30) NOT NULL,"
            + "card_last4 CHAR(4),"
            + "status VARCHAR(15) NOT NULL,"
            + "payment_date DATE NOT NULL,"
            + "FOREIGN KEY (reservation_id) REFERENCES reservations(reservation_id) ON DELETE CASCADE)",
        "CREATE TABLE IF NOT EXISTS promotions ("
            + "promo_id INT AUTO_INCREMENT PRIMARY KEY,"
            + "promo_month CHAR(7) NOT NULL UNIQUE,"
            + "title VARCHAR(120) NOT NULL,"
            + "message TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS promotion_deliveries ("
            + "customer_id INT NOT NULL,"
            + "promo_id INT NOT NULL,"
            + "seen BOOLEAN NOT NULL DEFAULT FALSE,"
            + "PRIMARY KEY (customer_id, promo_id),"
            + "FOREIGN KEY (customer_id) REFERENCES customers(customer_id) ON DELETE CASCADE,"
            + "FOREIGN KEY (promo_id) REFERENCES promotions(promo_id) ON DELETE CASCADE)"
    };

    private void seed(Connection c) throws SQLException {
        if (isEmpty(c, "users")) {
            insertUser(c, "admin", "admin123", "ADMIN", "System Administrator", "admin@flights.local", null, false);
            insertUser(c, "agent", "agent123", "AGENT", "Flight Agent", "agent@flights.local", null, false);
            insertUser(c, "demo", "demo123", "CUSTOMER", "Demo Customer", "demo@flights.local",
                    "403-555-0100", true);
        }
        if (isEmpty(c, "flights")) {
            seedFlights(c);
        }
    }

    private boolean isEmpty(Connection c, String table) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1) == 0;
        }
    }

    private void insertUser(Connection c, String username, String pw, String role, String name,
                            String email, String phone, boolean customer) throws SQLException {
        int userId = userDAO.insert(c, username, User.hash(pw), role, name, email, phone);
        if (customer) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO customers (user_id) VALUES (?)")) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        }
    }

    private void seedFlights(Connection c) throws SQLException {
        // number, airline, origin, destination, day offset, hour, minute, duration minutes, price, capacity, status
        Object[][] data = {
            {"AC101", "Air Canada", "Calgary", "Toronto", 3, 8, 0, 225, 329.00, 40, "OpenForBooking"},
            {"AC102", "Air Canada", "Toronto", "Calgary", 4, 17, 30, 270, 339.00, 40, "OpenForBooking"},
            {"WS201", "WestJet", "Calgary", "Vancouver", 2, 9, 15, 90, 149.00, 30, "OpenForBooking"},
            {"WS202", "WestJet", "Vancouver", "Calgary", 2, 18, 45, 95, 155.00, 30, "OpenForBooking"},
            {"WS305", "WestJet", "Calgary", "Edmonton", 1, 7, 30, 55, 99.00, 20, "OpenForBooking"},
            {"WS306", "WestJet", "Edmonton", "Calgary", 1, 20, 0, 55, 99.00, 20, "OpenForBooking"},
            {"PD410", "Porter", "Toronto", "Montreal", 5, 10, 0, 75, 179.00, 20, "OpenForBooking"},
            {"PD411", "Porter", "Montreal", "Toronto", 5, 15, 0, 80, 185.00, 20, "OpenForBooking"},
            {"FL520", "Flair", "Edmonton", "Vancouver", 6, 6, 45, 105, 119.00, 30, "OpenForBooking"},
            {"AC650", "Air Canada", "Vancouver", "Toronto", 7, 11, 20, 280, 389.00, 40, "OpenForBooking"},
            {"AC651", "Air Canada", "Toronto", "Vancouver", 9, 13, 10, 320, 399.00, 40, "Scheduled"},
            {"PD720", "Porter", "Ottawa", "Calgary", 10, 12, 0, 285, 349.00, 30, "Scheduled"}
        };
        for (Object[] f : data) {
            LocalTime dep = LocalTime.of((int) f[5], (int) f[6]);
            Flight flight = new Flight((String) f[0], (String) f[1], (String) f[2], (String) f[3],
                    LocalDate.now().plusDays((int) f[4]), dep, dep.plusMinutes((int) f[7]),
                    (double) f[8], (int) f[9], 0, (String) f[10]);
            flightDAO.insert(flight);
        }
    }
}
