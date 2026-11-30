package flightreservation.control;

import flightreservation.data.DatabaseManager;
import flightreservation.data.UserRow;
import flightreservation.entity.Customer;
import flightreservation.entity.User;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** <<control>> LoginController — authentication and customer self-registration. */
public class LoginController {
    private final DatabaseManager db;
    private final UserFactory userFactory;
    private User currentUser;

    public LoginController() {
        this.db = DatabaseManager.getInstance();
        this.userFactory = new UserFactory();
    }

    /**
     * Returns the authenticated user, or null when the username, password or role do not match.
     * The role is the one chosen on the role-selection screen.
     */
    public User login(String username, String password, String role) {
        if (username == null || password == null) {
            return null;
        }
        Optional<UserRow> row = db.getUser(username.trim());
        if (row.isEmpty()) {
            return null;
        }
        UserRow u = row.get();
        if (!u.role().equals(UserFactory.normalizeRole(role))) {
            return null;
        }
        Map<String, String> data = new HashMap<>();
        // Customers are identified by their customer id, staff by their user id.
        data.put("id", String.valueOf(u.customerId() > 0 ? u.customerId() : u.userId()));
        data.put("username", u.username());
        data.put("passwordHash", u.passwordHash());
        data.put("name", u.fullName());
        data.put("email", u.email());
        data.put("phone", u.phone());
        User user = userFactory.createUser(u.role(), data);
        if (!user.checkPassword(password)) {
            return null;
        }
        currentUser = user;
        return user;
    }

    /**
     * Registers a new customer. details: username, password, name, email, phone (phone optional).
     * @throws IllegalArgumentException when a field is missing or the username is taken
     */
    public Customer registerCustomer(Map<String, String> details) {
        String username = value(details, "username");
        String password = value(details, "password");
        String name = value(details, "name");
        String email = value(details, "email");
        if (username.isEmpty() || password.isEmpty() || name.isEmpty() || email.isEmpty()) {
            throw new IllegalArgumentException("Username, password, name and email are required.");
        }
        if (!email.contains("@")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (db.usernameExists(username)) {
            throw new IllegalArgumentException("Username already exists.");
        }
        Map<String, String> data = new HashMap<>();
        data.put("username", username);
        data.put("passwordHash", User.hash(password));
        data.put("name", name);
        data.put("email", email);
        data.put("phone", value(details, "phone"));
        Customer customer = (Customer) userFactory.createUser(UserFactory.CUSTOMER, data);
        db.saveCustomer(customer);
        return customer;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    private static String value(Map<String, String> m, String key) {
        String v = m.get(key);
        return v == null ? "" : v.trim();
    }
}
