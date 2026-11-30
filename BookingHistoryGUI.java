import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class BookingHistoryGUI extends JFrame {
    private final DefaultTableModel tableModel;

    public BookingHistoryGUI(List<Reservation> history) {
        super("Booking History");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        String[] columns = {"Reservation ID", "Flight #", "Seats", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(tableModel);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        add(new JScrollPane(historyTable), BorderLayout.CENTER);

        displayReservations(history);
    }

    public void displayReservations(List<Reservation> history) {
        tableModel.setRowCount(0);
        if (history == null) {
            return;
        }
        for (Reservation r : history) {
            tableModel.addRow(new Object[]{
                    r.getReservationID(),
                    r.getFlight().getFlightNumber(),
                    r.getNumSeats(),
                    r.getStatus()
            });
        }
    }
}