package flightreservation.boundary;

import flightreservation.control.PromotionController;
import flightreservation.control.ReservationController;
import flightreservation.entity.Customer;
import flightreservation.entity.Payment;
import flightreservation.entity.Promotion;
import flightreservation.entity.Reservation;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * <<boundary>> CustomerGUI — customer dashboard: search/book flights, view booking history,
 * pay, modify or cancel reservations, and read the monthly promotion news.
 */
public class CustomerGUI extends JFrame {
    private final Customer customer;
    private final ReservationController reservationController = new ReservationController();
    private final PromotionController promotionController = new PromotionController();

    private final DefaultTableModel tableModel = GuiUtil.readOnlyModel(
            "ID", "Flight", "Route", "Date", "Seats", "Seat Numbers", "Total", "Status", "Payment");
    private final JTable table = new JTable(tableModel);
    private List<Reservation> reservations = new ArrayList<>();
    private JDialog historyDialog;

    public CustomerGUI(Customer customer) {
        super("Customer Dashboard - " + customer.getName());
        this.customer = customer;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 400);
        setLocationRelativeTo(null);
        setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        JLabel welcomeLabel = new JLabel("Welcome, " + customer.getName());
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 16));
        gbc.gridy = 0;
        add(welcomeLabel, gbc);

        JButton searchBtn = new JButton("Search & Book Flights");
        JButton historyBtn = new JButton("My Reservations / Booking History");
        JButton logoutBtn = new JButton("Logout");
        searchBtn.addActionListener(e -> new SearchFlightGUI(customer).setVisible(true));
        historyBtn.addActionListener(e -> showReservations());
        logoutBtn.addActionListener(e -> {
            new MainGUI().setVisible(true);
            dispose();
        });
        gbc.gridy = 1;
        add(searchBtn, gbc);
        gbc.gridy = 2;
        add(historyBtn, gbc);
        gbc.gridy = 3;
        add(logoutBtn, gbc);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        receivePromotions();
    }

    /** Observer pattern: the customer is attached to the PromotionController and shown what arrived. */
    private void receivePromotions() {
        try {
            promotionController.attach(customer);
            promotionController.sendMonthlyPromotion(); // only acts on the first day of the month
            promotionController.deliverPending(customer);
        } catch (RuntimeException e) {
            return; // promotions are optional; never block the dashboard
        }
        SwingUtilities.invokeLater(() -> {
            for (Promotion p : customer.collectPromotions()) {
                JOptionPane.showMessageDialog(this, p.getMessage(), "Promotion: " + p.getTitle(),
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    private void showReservations() {
        if (historyDialog == null) {
            historyDialog = new JDialog(this, "My Reservations", false);
            historyDialog.setSize(900, 400);
            historyDialog.setLocationRelativeTo(this);
            historyDialog.setLayout(new BorderLayout(8, 8));
            historyDialog.add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton payBtn = new JButton("Pay Now");
            JButton modifyBtn = new JButton("Modify Seats");
            JButton cancelBtn = new JButton("Cancel Reservation");
            JButton refreshBtn = new JButton("Refresh");
            payBtn.addActionListener(e -> payForSelected());
            modifyBtn.addActionListener(e -> modifySelected());
            cancelBtn.addActionListener(e -> cancelSelected());
            refreshBtn.addActionListener(e -> loadReservations());
            buttons.add(payBtn);
            buttons.add(modifyBtn);
            buttons.add(cancelBtn);
            buttons.add(refreshBtn);
            historyDialog.add(buttons, BorderLayout.SOUTH);
        }
        loadReservations();
        historyDialog.setVisible(true);
    }

    private void loadReservations() {
        try {
            reservations = reservationController.getCustomerReservations(customer.getCustomerID());
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
            return;
        }
        tableModel.setRowCount(0);
        for (Reservation r : reservations) {
            tableModel.addRow(new Object[]{
                    r.getReservationID(), r.getFlight().getFlightNumber(),
                    r.getFlight().getOrigin() + " -> " + r.getFlight().getDestination(),
                    r.getFlight().getDepartureDate(), r.getNumSeats(), String.join(", ", r.getSeatNumbers()),
                    String.format("$%.2f", r.getTotalPrice()), r.getStatus(),
                    r.getPayment() == null ? "Unpaid" : r.getPayment().getStatus()});
        }
    }

    private Reservation selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            GuiUtil.info(historyDialog, "Select a reservation first.");
            return null;
        }
        return reservations.get(row);
    }

    private void payForSelected() {
        Reservation r = selected();
        if (r == null) {
            return;
        }
        if (r.isCancelled()) {
            GuiUtil.info(historyDialog, "This reservation is cancelled.");
        } else if (r.getPayment() != null && Payment.COMPLETED.equals(r.getPayment().getStatus())) {
            GuiUtil.info(historyDialog, "This reservation is already paid.");
        } else {
            new PaymentGUI(r, this::loadReservations).setVisible(true);
        }
    }

    private void modifySelected() {
        Reservation r = selected();
        if (r == null) {
            return;
        }
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(r.getNumSeats(), 1, 20, 1));
        int ok = JOptionPane.showConfirmDialog(historyDialog, spinner, "New number of seats",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            reservationController.modifyReservation(r.getReservationID(), (Integer) spinner.getValue());
            GuiUtil.info(historyDialog, "Reservation updated.");
        } catch (RuntimeException e) {
            GuiUtil.error(historyDialog, GuiUtil.reason(e));
        }
        loadReservations();
    }

    private void cancelSelected() {
        Reservation r = selected();
        if (r == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(historyDialog,
                "Cancel reservation #" + r.getReservationID() + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (reservationController.cancelReservation(r.getReservationID())) {
                GuiUtil.info(historyDialog, "Reservation cancelled.");
            } else {
                GuiUtil.info(historyDialog, "This reservation was already cancelled.");
            }
        } catch (RuntimeException e) {
            GuiUtil.error(historyDialog, GuiUtil.reason(e));
        }
        loadReservations();
    }
}
