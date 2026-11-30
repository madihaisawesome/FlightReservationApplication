package flightreservation.boundary;

import flightreservation.control.FlightController;
import flightreservation.entity.Customer;
import flightreservation.entity.Flight;
import flightreservation.entity.Promotion;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * <<boundary>> SearchFlightGUI — search by origin, destination, date and airline; view seats,
 * times and price. When opened for a customer it also lets them book the selected flight.
 */
public class SearchFlightGUI extends JFrame {
    private final FlightController flightController;
    private final Customer customer; // null when only browsing the schedule (flight agent)

    private final JTextField originField = new JTextField(12);
    private final JTextField destinationField = new JTextField(12);
    private final JTextField dateField = new JTextField(10);
    private final JTextField airlineField = new JTextField(12);
    private final DefaultTableModel tableModel = GuiUtil.readOnlyModel(
            "Flight #", "Airline", "Origin", "Destination", "Date", "Depart", "Arrive", "Available", "Price", "Status");
    private final JTable resultsTable = new JTable(tableModel);
    private final JTextArea detailsArea = new JTextArea(5, 40);

    /** Schedule browsing only. */
    public SearchFlightGUI() {
        this(new FlightController(), null);
    }

    /** Search and book as the given customer. */
    public SearchFlightGUI(Customer customer) {
        this(new FlightController(), customer);
    }

    public SearchFlightGUI(FlightController flightController, Customer customer) {
        super(customer == null ? "View Flight Schedule" : "Search / Book Flights");
        this.flightController = flightController;
        this.customer = customer;

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(950, 580);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Flight flight = selectedFlight();
                if (flight != null) {
                    displayFlightDetails(flight);
                }
            }
        });
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);

        add(displaySearchForm(), BorderLayout.NORTH);
        add(new JScrollPane(resultsTable), BorderLayout.CENTER);
        add(new JScrollPane(detailsArea), BorderLayout.SOUTH);

        runSearch(false);
    }

    /** Builds and returns the search criteria panel. */
    public JPanel displaySearchForm() {
        JPanel searchPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        searchPanel.add(new JLabel("Origin:"), gbc);
        gbc.gridx = 1;
        searchPanel.add(originField, gbc);
        gbc.gridx = 2;
        searchPanel.add(new JLabel("Destination:"), gbc);
        gbc.gridx = 3;
        searchPanel.add(destinationField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        searchPanel.add(new JLabel("Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1;
        searchPanel.add(dateField, gbc);
        gbc.gridx = 2;
        searchPanel.add(new JLabel("Airline:"), gbc);
        gbc.gridx = 3;
        searchPanel.add(airlineField, gbc);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton searchBtn = new JButton("Search");
        JButton viewAllBtn = new JButton("View All");
        JButton detailsBtn = new JButton("View Details");
        buttonRow.add(searchBtn);
        buttonRow.add(viewAllBtn);
        buttonRow.add(detailsBtn);
        if (customer != null) {
            JButton bookBtn = new JButton("Book Selected Flight");
            bookBtn.addActionListener(e -> bookSelected());
            buttonRow.add(bookBtn);
        }
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 4;
        searchPanel.add(buttonRow, gbc);

        searchBtn.addActionListener(e -> runSearch(true));
        viewAllBtn.addActionListener(e -> {
            originField.setText("");
            destinationField.setText("");
            dateField.setText("");
            airlineField.setText("");
            runSearch(false);
        });
        detailsBtn.addActionListener(e -> {
            Flight flight = selectedFlight();
            if (flight == null) {
                GuiUtil.info(this, "Select a flight first.");
            } else {
                displayFlightDetails(flight);
            }
        });
        return searchPanel;
    }

    private void runSearch(boolean announceEmpty) {
        try {
            List<Flight> flights = flightController.searchFlights(originField.getText(),
                    destinationField.getText(), dateField.getText(), airlineField.getText());
            displayResults(flights);
            if (announceEmpty && flights.isEmpty()) {
                GuiUtil.info(this, "No flights matched your search.");
            }
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
        }
    }

    private Flight selectedFlight() {
        int row = resultsTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return flightController.getFlightDetails(String.valueOf(tableModel.getValueAt(row, 0)));
    }

    private void bookSelected() {
        Flight flight = selectedFlight();
        if (flight == null) {
            GuiUtil.info(this, "Select a flight to book first.");
            return;
        }
        BookingGUI booking = new BookingGUI(flight, customer);
        booking.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                runSearch(false); // seat counts changed
            }
        });
        booking.setVisible(true);
    }

    public void displayResults(List<Flight> flights) {
        tableModel.setRowCount(0);
        if (flights == null) {
            return;
        }
        for (Flight f : flights) {
            tableModel.addRow(new Object[]{
                    f.getFlightNumber(), f.getAirline(), f.getOrigin(), f.getDestination(),
                    f.getDepartureDate().toString(), f.getDepartureTime().toString(),
                    f.getArrivalTime().toString(), f.getAvailableSeats(),
                    String.format("$%.2f", f.getPrice()), f.getStatus()
            });
        }
    }

    public void displayFlightDetails(Flight flight) {
        detailsArea.setText(
                "Flight " + flight.getFlightNumber() + " (" + flight.getAirline() + ")\n"
                        + flight.getOrigin() + " -> " + flight.getDestination() + "\n"
                        + "Date: " + flight.getDepartureDate()
                        + "  Depart: " + flight.getDepartureTime()
                        + "  Arrive: " + flight.getArrivalTime() + "\n"
                        + "Available seats: " + flight.getAvailableSeats() + " / " + flight.getCapacity()
                        + "  Price: $" + String.format("%.2f", flight.getPrice()) + "\n"
                        + "Status: " + flight.getStatus());
    }

    public void displayPromotion(Promotion p) {
        if (p == null) {
            return;
        }
        JOptionPane.showMessageDialog(this, p.getMessage(), p.getTitle(), JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SearchFlightGUI().setVisible(true));
    }
}
