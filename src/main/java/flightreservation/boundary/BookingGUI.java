package flightreservation.boundary;

import flightreservation.control.ReservationController;
import flightreservation.entity.Customer;
import flightreservation.entity.Flight;
import flightreservation.entity.Reservation;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** <<boundary>> BookingGUI — flight summary, passenger details, seat selection and booking summary. */
public class BookingGUI extends JFrame {
    private final ReservationController reservationController;
    private final Flight selectedFlight;
    private final Customer customer;

    private final JSpinner seatsSpinner;
    private final JLabel chosenSeatsLabel = new JLabel("Seats will be assigned automatically");
    private List<String> chosenSeats = new ArrayList<>();

    public BookingGUI(Flight flight, Customer customer) {
        this(flight, customer, new ReservationController());
    }

    public BookingGUI(Flight flight, Customer customer, ReservationController reservationController) {
        super("Book Flight " + flight.getFlightNumber());
        this.selectedFlight = flight;
        this.customer = customer;
        this.reservationController = reservationController;
        int maxSeats = Math.max(1, Math.min(4, flight.getAvailableSeats()));
        this.seatsSpinner = new JSpinner(new SpinnerNumberModel(1, 1, maxSeats, 1));

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(480, 470);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(displayFlightSummary(flight));
        form.add(enterPassengerDetails());
        add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton bookBtn = new JButton("Confirm Booking");
        JButton cancelBtn = new JButton("Cancel");
        bookBtn.addActionListener(e -> processBooking());
        cancelBtn.addActionListener(e -> dispose());
        buttons.add(bookBtn);
        buttons.add(cancelBtn);
        add(buttons, BorderLayout.SOUTH);
    }

    /** Panel summarising the flight being booked. */
    public JPanel displayFlightSummary(Flight flight) {
        JPanel p = new JPanel(new GridLayout(0, 1, 2, 2));
        p.setBorder(BorderFactory.createTitledBorder("Flight"));
        p.add(new JLabel(flight.getFlightNumber() + " (" + flight.getAirline() + ")  "
                + flight.getOrigin() + " -> " + flight.getDestination()));
        p.add(new JLabel("Date: " + flight.getDepartureDate() + "   Depart: " + flight.getDepartureTime()
                + "   Arrive: " + flight.getArrivalTime()));
        p.add(new JLabel("Price per seat: $" + String.format("%.2f", flight.getPrice())
                + "   Available seats: " + flight.getAvailableSeats()));
        return p;
    }

    /** Panel with the passenger (the logged-in customer) and the number of seats. */
    public JPanel enterPassengerDetails() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Passenger"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        addRow(p, gbc, 0, "Name:", readOnly(customer.getName()));
        addRow(p, gbc, 1, "Email:", readOnly(customer.getEmail()));
        addRow(p, gbc, 2, "Phone:", readOnly(customer.getPhone()));
        addRow(p, gbc, 3, "Number of seats:", seatsSpinner);
        seatsSpinner.addChangeListener(e -> setChosenSeats(new ArrayList<>()));

        JButton chooseBtn = new JButton("Choose Seats...");
        chooseBtn.addActionListener(e -> selectSeats(selectedFlight));
        gbc.gridx = 0;
        gbc.gridy = 4;
        p.add(chooseBtn, gbc);
        gbc.gridx = 1;
        p.add(chosenSeatsLabel, gbc);
        return p;
    }

    private static JTextField readOnly(String text) {
        JTextField f = new JTextField(text == null ? "" : text, 18);
        f.setEditable(false);
        return f;
    }

    private static void addRow(JPanel p, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        p.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        p.add(field, gbc);
    }

    /** Lets the customer pick exactly the chosen number of seats from the free ones. */
    public void selectSeats(Flight flight) {
        int wanted = (Integer) seatsSpinner.getValue();
        List<String> free;
        try {
            free = reservationController.getAvailableSeatNumbers(flight);
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
            return;
        }
        JList<String> list = new JList<>(free.toArray(new String[0]));
        list.setVisibleRowCount(10);
        list.setLayoutOrientation(JList.VERTICAL_WRAP);
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.add(new JLabel("Select " + wanted + " seat(s) (Ctrl+click for several):"), BorderLayout.NORTH);
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(this, panel, "Seat Selection",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        List<String> picked = list.getSelectedValuesList();
        if (picked.size() != wanted) {
            GuiUtil.error(this, "Please select exactly " + wanted + " seat(s).");
            return;
        }
        setChosenSeats(new ArrayList<>(picked));
    }

    private void setChosenSeats(List<String> seats) {
        chosenSeats = seats;
        chosenSeatsLabel.setText(seats.isEmpty() ? "Seats will be assigned automatically"
                : "Seats: " + String.join(", ", seats));
    }

    private void processBooking() {
        int numSeats = (Integer) seatsSpinner.getValue();
        try {
            Reservation reservation = chosenSeats.isEmpty()
                    ? reservationController.createReservation(customer, selectedFlight, numSeats)
                    : reservationController.createReservation(customer, selectedFlight, numSeats, chosenSeats);
            displayBookingSummary(reservation);
        } catch (RuntimeException e) {
            GuiUtil.error(this, "Booking failed: " + GuiUtil.reason(e));
        }
    }

    /** Shows the booking confirmation and offers to pay straight away. */
    public void displayBookingSummary(Reservation r) {
        String[] options = {"Pay Now", "Pay Later"};
        int choice = JOptionPane.showOptionDialog(this,
                reservationController.generateConfirmation(r)
                        + "\nYour reservation is PENDING until it is paid.",
                "Booking Created", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, options, options[0]);
        dispose();
        if (choice == 0) {
            new PaymentGUI(r).setVisible(true);
        }
    }
}
