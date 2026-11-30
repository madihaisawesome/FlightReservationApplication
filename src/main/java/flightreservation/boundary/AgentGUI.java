package flightreservation.boundary;

import flightreservation.control.ReservationController;
import flightreservation.control.UserController;
import flightreservation.entity.Customer;
import flightreservation.entity.FlightAgent;
import flightreservation.entity.Reservation;
import flightreservation.entity.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * <<boundary>> AgentGUI — flight agent: manage customer profiles, modify/cancel their
 * reservations and view the flight schedule.
 */
public class AgentGUI extends JFrame {
    private final UserController userController = new UserController();
    private final ReservationController reservationController = new ReservationController();

    private final DefaultTableModel customerModel = GuiUtil.readOnlyModel("ID", "Username", "Name", "Email", "Phone");
    private final JTable customerTable = new JTable(customerModel);
    private List<Customer> customers = new ArrayList<>();

    private final DefaultTableModel reservationModel = GuiUtil.readOnlyModel(
            "ID", "Flight", "Route", "Date", "Seats", "Seat Numbers", "Total", "Status", "Payment");
    private final JTable reservationTable = new JTable(reservationModel);
    private List<Reservation> reservations = new ArrayList<>();
    private JDialog reservationDialog;
    private Customer reservationOwner;

    public AgentGUI(FlightAgent agent) {
        super("Flight Agent Dashboard - " + agent.getName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 500);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        customerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reservationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JLabel("  Customer Profiles"), BorderLayout.NORTH);
        add(new JScrollPane(customerTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton("Add Customer");
        JButton editBtn = new JButton("Edit Customer");
        JButton removeBtn = new JButton("Remove Customer");
        JButton reservationsBtn = new JButton("Manage Reservations");
        JButton scheduleBtn = new JButton("View Flight Schedule");
        JButton refreshBtn = new JButton("Refresh");
        JButton logoutBtn = new JButton("Logout");
        addBtn.addActionListener(e -> showCustomerForm(null));
        editBtn.addActionListener(e -> {
            Customer c = selectedCustomer();
            if (c != null) {
                showCustomerForm(c);
            }
        });
        removeBtn.addActionListener(e -> removeSelectedCustomer());
        reservationsBtn.addActionListener(e -> {
            Customer c = selectedCustomer();
            if (c != null) {
                reservationOwner = c;
                displayReservations(loadReservations());
            }
        });
        scheduleBtn.addActionListener(e -> new SearchFlightGUI().setVisible(true));
        refreshBtn.addActionListener(e -> displayCustomers(userController.getAllCustomers()));
        logoutBtn.addActionListener(e -> {
            new MainGUI().setVisible(true);
            dispose();
        });
        for (JButton b : new JButton[]{addBtn, editBtn, removeBtn, reservationsBtn, scheduleBtn, refreshBtn, logoutBtn}) {
            buttons.add(b);
        }
        add(buttons, BorderLayout.SOUTH);

        try {
            displayCustomers(userController.getAllCustomers());
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
        }
    }

    public void displayCustomers(List<Customer> list) {
        customers = list;
        customerModel.setRowCount(0);
        for (Customer c : list) {
            customerModel.addRow(new Object[]{c.getCustomerID(), c.getUsername(), c.getName(), c.getEmail(), c.getPhone()});
        }
    }

    private Customer selectedCustomer() {
        int row = customerTable.getSelectedRow();
        if (row < 0) {
            GuiUtil.info(this, "Select a customer first.");
            return null;
        }
        return customers.get(row);
    }

    /** Add (customer == null) or edit a customer profile. */
    public void showCustomerForm(Customer customer) {
        boolean isNew = customer == null;
        JTextField username = new JTextField(isNew ? "" : customer.getUsername(), 16);
        JPasswordField password = new JPasswordField(16);
        JTextField name = new JTextField(isNew ? "" : customer.getName(), 16);
        JTextField email = new JTextField(isNew ? "" : customer.getEmail(), 16);
        JTextField phone = new JTextField(isNew || customer.getPhone() == null ? "" : customer.getPhone(), 16);

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Username:"));
        form.add(username);
        form.add(new JLabel(isNew ? "Password:" : "New password (blank = keep):"));
        form.add(password);
        form.add(new JLabel("Full name:"));
        form.add(name);
        form.add(new JLabel("Email:"));
        form.add(email);
        form.add(new JLabel("Phone:"));
        form.add(phone);

        int ok = JOptionPane.showConfirmDialog(this, form, isNew ? "Add Customer" : "Edit Customer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        String plain = new String(password.getPassword());
        try {
            if (isNew) {
                userController.addCustomer(new Customer(0, username.getText().trim(), User.hash(plain),
                        name.getText().trim(), email.getText().trim(), phone.getText().trim()));
            } else {
                if (plain.isEmpty() && customer.getPassword() == null) {
                    throw new IllegalArgumentException("A password is required.");
                }
                customer.setUsername(username.getText().trim());
                customer.setName(name.getText().trim());
                customer.setEmail(email.getText().trim());
                customer.setPhone(phone.getText().trim());
                if (!plain.isEmpty()) {
                    customer.setPassword(User.hash(plain));
                }
                userController.updateCustomer(customer);
            }
            displayCustomers(userController.getAllCustomers());
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
        }
    }

    private void removeSelectedCustomer() {
        Customer c = selectedCustomer();
        if (c == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Remove customer " + c.getName() + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            userController.removeCustomer(c.getCustomerID());
            displayCustomers(userController.getAllCustomers());
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
        }
    }

    private List<Reservation> loadReservations() {
        try {
            return reservationController.getCustomerReservations(reservationOwner.getCustomerID());
        } catch (RuntimeException e) {
            GuiUtil.error(this, GuiUtil.reason(e));
            return new ArrayList<>();
        }
    }

    /** Shows the reservations of the selected customer, with modify and cancel actions. */
    public void displayReservations(List<Reservation> list) {
        reservations = list;
        reservationModel.setRowCount(0);
        for (Reservation r : list) {
            reservationModel.addRow(new Object[]{
                    r.getReservationID(), r.getFlight().getFlightNumber(),
                    r.getFlight().getOrigin() + " -> " + r.getFlight().getDestination(),
                    r.getFlight().getDepartureDate(), r.getNumSeats(), String.join(", ", r.getSeatNumbers()),
                    String.format("$%.2f", r.getTotalPrice()), r.getStatus(),
                    r.getPayment() == null ? "Unpaid" : r.getPayment().getStatus()});
        }
        if (reservationDialog == null) {
            reservationDialog = new JDialog(this, "Reservations", false);
            reservationDialog.setSize(900, 380);
            reservationDialog.setLocationRelativeTo(this);
            reservationDialog.setLayout(new BorderLayout(8, 8));
            reservationDialog.add(new JScrollPane(reservationTable), BorderLayout.CENTER);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton modifyBtn = new JButton("Modify Seats");
            JButton cancelBtn = new JButton("Cancel Reservation");
            modifyBtn.addActionListener(e -> {
                int row = reservationTable.getSelectedRow();
                if (row < 0) {
                    GuiUtil.info(reservationDialog, "Select a reservation first.");
                } else {
                    showModifyReservationForm(reservations.get(row));
                }
            });
            cancelBtn.addActionListener(e -> cancelSelectedReservation());
            buttons.add(modifyBtn);
            buttons.add(cancelBtn);
            reservationDialog.add(buttons, BorderLayout.SOUTH);
        }
        reservationDialog.setTitle("Reservations of " + reservationOwner.getName());
        reservationDialog.setVisible(true);
    }

    public void showModifyReservationForm(Reservation r) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(r.getNumSeats(), 1, 20, 1));
        int ok = JOptionPane.showConfirmDialog(reservationDialog, spinner,
                "New number of seats for reservation #" + r.getReservationID(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            reservationController.modifyReservation(r.getReservationID(), (Integer) spinner.getValue());
            GuiUtil.info(reservationDialog, "Reservation updated.");
        } catch (RuntimeException e) {
            GuiUtil.error(reservationDialog, GuiUtil.reason(e));
        }
        displayReservations(loadReservations());
    }

    private void cancelSelectedReservation() {
        int row = reservationTable.getSelectedRow();
        if (row < 0) {
            GuiUtil.info(reservationDialog, "Select a reservation first.");
            return;
        }
        Reservation r = reservations.get(row);
        int ok = JOptionPane.showConfirmDialog(reservationDialog,
                "Cancel reservation #" + r.getReservationID() + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            reservationController.cancelReservation(r.getReservationID());
        } catch (RuntimeException e) {
            GuiUtil.error(reservationDialog, GuiUtil.reason(e));
        }
        displayReservations(loadReservations());
    }
}
