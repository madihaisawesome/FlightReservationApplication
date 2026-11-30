package flightreservation.entity;

/** <<interface>> PaymentStrategy — Strategy pattern: each payment method decides how it pays. */

public interface PaymentStrategy {
    public boolean pay(double amount);
}
