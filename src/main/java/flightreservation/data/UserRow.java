package flightreservation.data;

/**
 * Raw users-table row (customerId is 0 for staff). The control layer turns it into a
 * User subclass through the UserFactory.
 */
public record UserRow(int userId, String username, String passwordHash, String role,
                      String fullName, String email, String phone, int customerId) {
}
