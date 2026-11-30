package flightreservation;

import flightreservation.boundary.MainGUI;
import flightreservation.control.PromotionController;
import flightreservation.data.DataAccessException;
import flightreservation.data.DatabaseManager;

import javax.swing.JOptionPane;

/** Application entry point: prepares the database, then opens the role-selection screen. */
public class Main {
    public static void main(String[] args) {
        try {
            DatabaseManager.getInstance().initialize();
            new PromotionController().sendMonthlyPromotion(); // first day of the month only
        } catch (DataAccessException e) {
            JOptionPane.showMessageDialog(null,
                    e.getMessage() + "\n\nCheck that MySQL is running and that db.properties (or the DB_HOST, "
                            + "DB_PORT, DB_USER, DB_PASSWORD environment variables) holds the right settings.",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        MainGUI.main(args);
    }
}
