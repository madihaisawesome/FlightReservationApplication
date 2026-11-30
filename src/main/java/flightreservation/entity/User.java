package flightreservation.entity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * <<entity>> {abstract} User — common login data for every role.
 * The password is kept as a SHA-256 hash, never in clear text.
 */
public abstract class User {
    private String username;
    private String password; // stored hash

    protected User(String username, String passwordHash) {
        this.username = username;
        this.password = passwordHash;
    }

    /** "CUSTOMER", "AGENT" or "ADMIN". */
    public abstract String getRole();

    public boolean checkPassword(String password) {
        return password != null && hash(password).equals(this.password);
    }

    /** SHA-256 hex hash (64 chars). */
    public static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(plain.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public final String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    /** Returns the stored password hash. */
    public final String getPassword() {
        return password;
    }

    /** Sets the already-hashed password. */
    public void setPassword(String passwordHash) {
        this.password = passwordHash;
    }
}
