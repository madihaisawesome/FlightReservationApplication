package flightreservation.control;

import flightreservation.data.DatabaseManager;
import flightreservation.entity.Customer;
import flightreservation.entity.Promotion;
import flightreservation.entity.PromotionObserver;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * <<control>> PromotionController — the Subject of the Observer pattern.
 * Customers (PromotionObserver) attach themselves and are notified of the monthly promotion,
 * which is sent on the first day of each month. Every delivery is also stored per customer,
 * so a customer who logs in later still receives it exactly once.
 */
public class PromotionController {
    private final List<PromotionObserver> observers = new ArrayList<>();
    private final DatabaseManager db;

    public PromotionController() {
        this.db = DatabaseManager.getInstance();
    }

    public void attach(PromotionObserver o) {
        if (o != null && !observers.contains(o)) {
            observers.add(o);
        }
    }

    public void detach(PromotionObserver o) {
        observers.remove(o);
    }

    public void notifyObservers(Promotion p) {
        for (PromotionObserver o : new ArrayList<>(observers)) {
            o.update(p);
        }
    }

    public boolean isFirstDayOfMonth() {
        return LocalDate.now().getDayOfMonth() == 1;
    }

    /** Sends this month's promotion if today is the first day of the month. */
    public void sendMonthlyPromotion() {
        if (isFirstDayOfMonth()) {
            send(currentPromotion());
        }
    }

    /** Administrator action: set this month's promotion text and send it to every customer now. */
    public void sendMonthlyPromotion(String title, String message) {
        if (title == null || title.isBlank() || message == null || message.isBlank()) {
            throw new IllegalArgumentException("A promotion needs a title and a message.");
        }
        send(new Promotion(title.trim(), message.trim(), YearMonth.now()));
    }

    /**
     * Pushes every promotion the customer has not seen yet into the customer (Customer.update)
     * and marks it as seen. Called after login.
     */
    public void deliverPending(Customer customer) {
        for (Promotion p : db.getUnseenPromotions(customer)) {
            customer.update(p);
            db.markPromotionSeen(customer, p);
        }
    }

    private Promotion currentPromotion() {
        Promotion p = db.getPromotion(YearMonth.now());
        if (p == null) {
            p = new Promotion("Monthly Flight Deals",
                    "New month, new deals! Book a flight this month and travel for less.", YearMonth.now());
        }
        return p;
    }

    private void send(Promotion p) {
        db.savePromotion(p);
        for (Customer c : db.getCustomerEmails()) {
            db.recordPromotionDelivery(c, p); // simulated e-mail: stored for the customer's next login
        }
        notifyObservers(p); // customers who are logged in right now
    }
}
