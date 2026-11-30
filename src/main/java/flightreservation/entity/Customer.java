package flightreservation.entity;

import java.util.ArrayList;
import java.util.List;

/**
 * <<entity>> Customer — end user who books flights. Also a PromotionObserver: promotions
 * pushed by the PromotionController land in the customer's promotion inbox.
 */
public class Customer extends User implements PromotionObserver {
    private int customerID;
    private String name;
    private String email;
    private String phone;
    private final List<Reservation> reservations = new ArrayList<>();
    private final List<Promotion> promotions = new ArrayList<>(); // received, not yet shown

    public Customer(int customerID, String username, String passwordHash,
                    String name, String email, String phone) {
        super(username, passwordHash);
        this.customerID = customerID;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }

    /** Observer callback: keep the promotion until the GUI shows it. */
    @Override
    public void update(Promotion promotion) {
        if (promotion != null && !promotions.contains(promotion)) {
            promotions.add(promotion);
        }
    }

    public void addReservation(Reservation r) {
        if (r != null && !reservations.contains(r)) {
            reservations.add(r);
        }
    }

    public void removeReservation(Reservation r) {
        reservations.remove(r);
    }

    /** Returns the received promotions and empties the inbox. */
    public List<Promotion> collectPromotions() {
        List<Promotion> copy = new ArrayList<>(promotions);
        promotions.clear();
        return copy;
    }

    public final int getCustomerID() {
        return customerID;
    }

    public void setCustomerID(int customerID) {
        this.customerID = customerID;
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

    public final String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public final List<Reservation> getReservations() {
        return reservations;
    }

    @Override
    public String toString() {
        return name + " (" + getUsername() + ")";
    }
}
