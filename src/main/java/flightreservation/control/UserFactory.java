package flightreservation.control;

import flightreservation.entity.Customer;
import flightreservation.entity.FlightAgent;
import flightreservation.entity.SystemAdmin;
import flightreservation.entity.User;

import java.util.Map;

/**
 * <<control>> UserFactory — Factory pattern: the only place that decides which User subclass
 * to create for a role.
 *
 * Recognised data keys: id, username, passwordHash, name, email, phone.
 */
public class UserFactory {

    public static final String CUSTOMER = "CUSTOMER";
    public static final String AGENT = "AGENT";
    public static final String ADMIN = "ADMIN";

    /** Maps GUI role names ("Flight Agent") and DB role names ("AGENT") to the canonical role. */
    public static String normalizeRole(String role) {
        String r = role == null ? "" : role.trim().toUpperCase();
        if (r.equals("CUSTOMER")) {
            return CUSTOMER;
        }
        if (r.equals("AGENT") || r.equals("FLIGHT AGENT")) {
            return AGENT;
        }
        if (r.equals("ADMIN") || r.equals("SYSTEM ADMINISTRATOR") || r.equals("SYSTEM ADMIN")) {
            return ADMIN;
        }
        throw new IllegalArgumentException("Unknown role: " + role);
    }

    public User createUser(String role, Map<String, String> data) {
        int id = parseId(data.get("id"));
        String username = data.get("username");
        String hash = data.get("passwordHash");
        String name = data.get("name");
        String email = data.get("email");
        switch (normalizeRole(role)) {
            case CUSTOMER:
                return new Customer(id, username, hash, name, email, data.get("phone"));
            case AGENT:
                return new FlightAgent(id, username, hash, name, email);
            default:
                return new SystemAdmin(id, username, hash, name, email);
        }
    }

    private static int parseId(String s) {
        try {
            return s == null ? 0 : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
