package flightreservation.entity;

/** <<entity>> SystemAdmin — administers flights and system data. */
public class SystemAdmin extends User {
    private int adminID;
    private String name;
    private String email;

    public SystemAdmin(int adminID, String username, String passwordHash, String name, String email) {
        super(username, passwordHash);
        this.adminID = adminID;
        this.name = name;
        this.email = email;
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    public final int getAdminID() {
        return adminID;
    }

    public void setAdminID(int adminID) {
        this.adminID = adminID;
    }

    public final String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public final String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
