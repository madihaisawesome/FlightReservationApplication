package flightreservation.boundary;

import flightreservation.control.FlightController;
import flightreservation.control.PromotionController;
import flightreservation.entity.Flight;
import flightreservation.entity.SystemAdmin;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * <<boundary>> AdminGUI — system administrator: add, update, remove and open/cancel flights,
 * and send the monthly promotion news.
 */
public class AdminGUI extends JFrame {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("H:mm");

    private final FlightController flightController;
    private final PromotionController promotionController = new PromotionController();
    private final DefaultTableModel tableModel = GuiUtil.readOnlyModel(
            "Flight #", "Airline", "Origin", "Destination", "Date", "Depart", "Arrive",
            "Capacity", "Booked", "Avail", "Price", "Status");
    private final JTable flightTable = new JTable(tableModel);
    private List<Flight> shown = new ArrayList<>();

    public AdminGUI(SystemAdmin admin) {
        this(admin, new FlightController());
    }

    public AdminGUI(SystemAdmin admin, FlightController flightController) {
        super("Administrator - Flight Management (" + admin.getName() + ")");
        this.flightController = flightController;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 520);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));
        flightTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(flightTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton("Add Flight");
        JButton updateBtn = new JButton("Update Flight");
        JButton removeBtn = new JButton("Remove Flight");
        JButton openBtn = new JButton("Open for Booking");
        JButton cancelBtn = new JButton("Cancel Flight");
        JButton airlineBtn = new JButton("Filter by Airline");
        JButton refreshBtn = new JButton("Refresh");
        JButton promoBtn = new JButton("Send Promotion");
        JButton logoutBtn = new JButton("Logout");

        addBtn.addActionListener(e -> showAddFlightForm());
        updateBtn.addActionListener(e -> {
            Flight f = selectedFlight();
            if (f != null) {
                showUpdateFlightForm(f);
            }
        });
        removeBtn.addActionListener(e -> {
            Flight f = selectedFlight();
            if (f != null) {
                confirmRemoveFlight(f);
            }
        });
        openBtn.addActionListener(e -> openSelectedForBooking());
        cancelBtn.addActionListener(e -> cancelSelectedFlight());
        airlineBtn.addActionListener(e -> {
            String airline = JOptionPane.showInputDialog(this, "Airline (blank = all):");
            if (airline != null) {
                run(() -> displayFlights(flightController.viewAllFlightsByAirline(airline)));
            }
        });
        refreshBtn.addActionListener(e -> reload());
        promoBtn.addActionListener(e -> sendPromotion());
        logoutBtn.addActionListener(e -> {
            new MainGUI().setVisible(true);
            dispose();
        });
        for (JButton b : new JButton[]{addBtn, updateBtn, removeBtn, openBtn, cancelBtn, airlineBtn,
                refreshBtn, promoBtn, logoutBtn}) {
            buttons.add(b);
        }
        add(buttons, BorderLayout.SOUTH);
        reload();
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
        }
    }

    private void reload() {
        run(() -> displayFlights(flightController.getAllFlights()));
    }

    public void displayFlights(List<Flight> flights) {
        shown = flights;
        tableModel.setRowCount(0);
        for (Flight f : flights) {
            tableModel.addRow(new Object[]{
                    f.getFlightNumber(), f.getAirline(), f.getOrigin(), f.getDestination(),
                    f.getDepartureDate(), f.getDepartureTime().format(TIME_FMT), f.getArrivalTime().format(TIME_FMT),
                    f.getCapacity(), f.getBookedSeats(), f.getAvailableSeats(),
                    String.format("%.2f", f.getPrice()), f.getStatus()});
        }
    }

    private Flight selectedFlight() {
        int row = flightTable.getSelectedRow();
        if (row < 0) {
            GuiUtil.info(this, "Select a flight in the table first.");
            return null;
        }
        return shown.get(row);
    }

    public void showAddFlightForm() {
        Flight flight = flightForm(null);
        if (flight != null) {
            run(() -> {
                flightController.addFlight(flight);
                GuiUtil.info(this, "Flight added. Use \"Open for Booking\" to make it bookable.");
                reload();
            });
        }
    }

    public void showUpdateFlightForm(Flight flight) {
        Flight edited = flightForm(flight);
        if (edited != null) {
            run(() -> {
                if (flightController.updateFlight(edited)) {
                    GuiUtil.info(this, "Flight " + edited.getFlightNumber() + " updated.");
                } else {
                    GuiUtil.error(this, "The flight no longer exists. Refresh the list.");
                }
                reload();
            });
        }
    }

    public void confirmRemoveFlight(Flight flight) {
        int ok = JOptionPane.showConfirmDialog(this, "Remove flight " + flight.getFlightNumber() + "?",
                "Confirm Remove", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            run(() -> {
                if (flightController.removeFlight(flight.getFlightNumber())) {
                    GuiUtil.info(this, "Flight removed.");
                }
                reload();
            });
        }
    }

    private void openSelectedForBooking() {
        Flight f = selectedFlight();
        if (f == null) {
            return;
        }
        run(() -> {
            if (!"Scheduled".equals(f.getStatus())) {
                GuiUtil.info(this, "Only a Scheduled flight can be opened for booking (status: " + f.getStatus() + ").");
                return;
            }
            f.openForBooking();
            flightController.updateFlight(f);
            reload();
        });
    }

    private void cancelSelectedFlight() {
        Flight f = selectedFlight();
        if (f == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Cancel flight " + f.getFlightNumber()
                + "? It can no longer be booked.", "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            run(() -> {
                flightController.cancelFlight(f.getFlightNumber());
                reload();
            });
        }
    }

    private void sendPromotion() {
        JTextField title = new JTextField(24);
        JTextArea message = new JTextArea(4, 24);
        JPanel form = new JPanel(new BorderLayout(4, 4));
        form.add(new JLabel("Title:"), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(4, 4));
        body.add(title, BorderLayout.NORTH);
        body.add(new JScrollPane(message), BorderLayout.CENTER);
        form.add(body, BorderLayout.CENTER);
        int ok = JOptionPane.showConfirmDialog(this, form, "Send This Month's Promotion to All Customers",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            run(() -> {
                promotionController.sendMonthlyPromotion(title.getText(), message.getText());
                GuiUtil.info(this, "Promotion sent. Customers will see it when they log in.");
            });
        }
    }

    /**
     * Shows the flight form. flight == null adds a new flight; otherwise the given flight is edited
     * (its flight number, booked seats and status are kept). Returns null when cancelled or invalid.
     */
    private Flight flightForm(Flight flight) {
        boolean isNew = flight == null;
        JTextField number = new JTextField(isNew ? "" : flight.getFlightNumber(), 12);
        number.setEditable(isNew);
        JTextField airline = new JTextField(isNew ? "" : flight.getAirline(), 12);
        JTextField origin = new JTextField(isNew ? "" : flight.getOrigin(), 12);
        JTextField destination = new JTextField(isNew ? "" : flight.getDestination(), 12);
        JTextField date = new JTextField(isNew ? "" : flight.getDepartureDate().toString(), 12);
        JTextField depart = new JTextField(isNew ? "" : flight.getDepartureTime().format(TIME_FMT), 12);
        JTextField arrive = new JTextField(isNew ? "" : flight.getArrivalTime().format(TIME_FMT), 12);
        JTextField capacity = new JTextField(isNew ? "" : String.valueOf(flight.getCapacity()), 12);
        JTextField price = new JTextField(isNew ? "" : String.format("%.2f", flight.getPrice()), 12);

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        String[] labels = {"Flight #:", "Airline:", "Origin:", "Destination:", "Date (YYYY-MM-DD):",
                "Depart (H:MM):", "Arrive (H:MM):", "Capacity:", "Price:"};
        JTextField[] fields = {number, airline, origin, destination, date, depart, arrive, capacity, price};
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]));
            form.add(fields[i]);
        }
        int ok = JOptionPane.showConfirmDialog(this, form, isNew ? "Add Flight" : "Update Flight",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return null;
        }
        try {
            Flight result = new Flight(number.getText().trim(), airline.getText().trim(), origin.getText().trim(),
                    destination.getText().trim(), LocalDate.parse(date.getText().trim()),
                    parseTime(depart.getText()), parseTime(arrive.getText()),
                    Double.parseDouble(price.getText().trim().replace("$", "")),
                    Integer.parseInt(capacity.getText().trim()));
            if (!isNew) {
                result.setBookedSeats(flight.getBookedSeats());
                result.setStatus(flight.getStatus());
            }
            return result;
        } catch (DateTimeParseException | NumberFormatException ex) {
            GuiUtil.error(this, "Check the date (YYYY-MM-DD), times (H:MM), capacity and price.");
            return null;
        }
    }

    private static LocalTime parseTime(String text) {
        String value = text.trim();
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException ignored) {
            return LocalTime.parse(value, TIME_FMT);
        }
    }
}
