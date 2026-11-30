package flightreservation.data;

import flightreservation.entity.Promotion;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Data access for promotions and their per-customer deliveries. */
public class PromotionDAO {

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static Promotion map(ResultSet rs) throws SQLException {
        return new Promotion(rs.getInt("promo_id"), rs.getString("title"), rs.getString("message"),
                YearMonth.parse(rs.getString("promo_month")));
    }

    public Optional<Promotion> findByMonth(YearMonth month) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM promotions WHERE promo_month=?")) {
            ps.setString(1, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load promotion: " + e.getMessage(), e);
        }
    }

    /** Inserts or replaces the promotion of a month (promo_month is UNIQUE); returns its id. */
    public int upsert(Promotion p) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO promotions (promo_month, title, message) VALUES (?,?,?) "
                        + "ON DUPLICATE KEY UPDATE title=VALUES(title), message=VALUES(message)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getMonth().toString());
            ps.setString(2, p.getTitle());
            ps.setString(3, p.getMessage());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save promotion: " + e.getMessage(), e);
        }
        return findByMonth(p.getMonth()).map(Promotion::getPromotionID).orElse(0);
    }

    /** Records that a promotion was delivered to a customer (unseen); duplicates are ignored. */
    public void addDelivery(int customerId, int promotionId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT IGNORE INTO promotion_deliveries (customer_id, promo_id, seen) VALUES (?,?,FALSE)")) {
            ps.setInt(1, customerId);
            ps.setInt(2, promotionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot record promotion delivery: " + e.getMessage(), e);
        }
    }

    public List<Promotion> findUnseen(int customerId) {
        List<Promotion> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT p.* FROM promotions p JOIN promotion_deliveries d ON d.promo_id = p.promo_id "
                        + "WHERE d.customer_id=? AND d.seen=FALSE ORDER BY p.promo_month")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load promotions: " + e.getMessage(), e);
        }
        return list;
    }

    public void markSeen(int customerId, int promotionId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE promotion_deliveries SET seen=TRUE WHERE customer_id=? AND promo_id=?")) {
            ps.setInt(1, customerId);
            ps.setInt(2, promotionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update promotion: " + e.getMessage(), e);
        }
    }
}
