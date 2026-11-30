package flightreservation.entity;

import java.time.YearMonth;
import java.util.Objects;

/** <<entity>> Promotion — the monthly promotion news. */
public class Promotion {
    private int promotionID;
    private String title;
    private String message;
    private YearMonth month;

    public Promotion(int promotionID, String title, String message, YearMonth month) {
        this.promotionID = promotionID;
        this.title = title;
        this.message = message;
        this.month = month;
    }

    public Promotion(String title, String message, YearMonth month) {
        this(0, title, message, month);
    }

    public final int getPromotionID() {
        return promotionID;
    }

    public void setPromotionID(int promotionID) {
        this.promotionID = promotionID;
    }

    public final String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public final String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public final YearMonth getMonth() {
        return month;
    }

    public void setMonth(YearMonth month) {
        this.month = month;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Promotion p && Objects.equals(month, p.month) && Objects.equals(title, p.title);
    }

    @Override
    public int hashCode() {
        return Objects.hash(month, title);
    }

    @Override
    public String toString() {
        return title + " (" + month + "): " + message;
    }
}
