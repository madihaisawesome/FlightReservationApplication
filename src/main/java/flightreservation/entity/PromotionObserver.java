package flightreservation.entity;

/**
 * <<interface>> PromotionObserver — Observer pattern.
 * Implemented by every class that wants to be told about a new monthly promotion.
 */
public interface PromotionObserver {
    void update(Promotion promotion);
}
