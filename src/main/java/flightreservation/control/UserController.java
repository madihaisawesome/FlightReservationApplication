package flightreservation.control;

import flightreservation.data.DatabaseManager;
import flightreservation.data.UserRow;
import flightreservation.entity.Customer;
import flightreservation.entity.Reservation;

import java.util.List;
import java.util.Optional;

/** <<control>> UserController — customer profile management used by flight agents. */
public class UserController {
    private final DatabaseManager db;

    public UserController() {
        this.db = DatabaseManager.getInstance();
    }

    /**
     * Adds a new customer; the customer's password must already be hashed (User.hash).
     * @throws IllegalArgumentException on missing data or a duplicate username
     */
    public void addCustomer(Customer c) {
        validate(c);
        if (db.usernameExists(c.getUsername())) {
            throw new IllegalArgumentException("Username already exists.");
        }
        db.saveCustomer(c);
    }

    public void updateCustomer(Customer c) {
        validate(c);
        Optional<UserRow> existing = db.getUser(c.getUsername());
        if (existing.isPresent() && existing.get().customerId() != c.getCustomerID()) {
            throw new IllegalArgumentException("Username already exists.");
        }
        if (!db.updateCustomer(c)) {
            throw new IllegalStateException("Customer no longer exists.");
        }
    }

    /**
     * Removes a customer and their cancelled-reservation history.
     * @throws IllegalStateException when the customer still has active reservations
     */
    public void removeCustomer(int customerID) {
        for (Reservation r : db.getReservationsByCustomer(customerID)) {
            if (!r.isCancelled()) {
                throw new IllegalStateException(
                        "Customer has active reservations. Cancel them before removing the customer.");
            }
        }
        db.deleteCustomer(customerID);
    }

    public Customer getCustomer(int customerID) {
        return db.getCustomer(customerID);
    }

    public List<Customer> getAllCustomers() {
        return db.getAllCustomers();
    }

    private static void validate(Customer c) {
        if (c == null || isBlank(c.getUsername()) || isBlank(c.getPassword())
                || isBlank(c.getName()) || isBlank(c.getEmail())) {
            throw new IllegalArgumentException("Username, password, name and email are required.");
        }
        if (!c.getEmail().contains("@")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
