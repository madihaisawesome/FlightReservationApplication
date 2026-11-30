package flightreservation.entity;

/** <<entity>> FlightAgent — employee who manages customers and reservations. */
public class FlightAgent extends User {
    private int agentID;
    private String name;
    private String email;

    public FlightAgent(int agentID, String username, String passwordHash, String name, String email) {
        super(username, passwordHash);
        this.agentID = agentID;
        this.name = name;
        this.email = email;
    }

    @Override
    public String getRole() {
        return "AGENT";
    }

    public final int getAgentID() {
        return agentID;
    }

    public void setAgentID(int agentID) {
        this.agentID = agentID;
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
