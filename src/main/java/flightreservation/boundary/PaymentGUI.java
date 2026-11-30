package flightreservation.boundary;

import flightreservation.control.PaymentController;
import flightreservation.entity.CreditCardPayment;
import flightreservation.entity.DebitCardPayment;
import flightreservation.entity.Payment;
import flightreservation.entity.PaymentStrategy;
import flightreservation.entity.Reservation;

import javax.swing.*;
import java.awt.*;

/** <<boundary>> PaymentGUI — payment form (credit or debit card), confirmation and error display. */
public class PaymentGUI extends JFrame {
    private static final String CREDIT = "Credit Card";
    private static final String DEBIT = "Debit Card";

    private final PaymentController paymentController;
    private final Reservation reservation;
    private final Runnable onSuccess;

    private final JComboBox<String> methodComboBox = new JComboBox<>(new String[]{CREDIT, DEBIT});
    private final JTextField amountField = new JTextField(10);
    private final JTextField cardNumberField = new JTextField(16);
    private final JTextField holderField = new JTextField(16);
    private final JTextField expiryField = new JTextField(6);
    private final JTextField cvvField = new JTextField(4);
    private final JTextField bankField = new JTextField(16);
    private final JLabel holderLabel = new JLabel("Card Holder:");
    private final JLabel expiryLabel = new JLabel("Expiry (MM/YY):");
    private final JLabel cvvLabel = new JLabel("CVV:");
    private final JLabel bankLabel = new JLabel("Bank Name:");

    public PaymentGUI(Reservation reservation) {
        this(reservation, new PaymentController(), null);
    }

    /** onSuccess (may be null) runs after a successful payment, e.g. to refresh a list. */
    public PaymentGUI(Reservation reservation, Runnable onSuccess) {
        this(reservation, new PaymentController(), onSuccess);
    }

    public PaymentGUI(Reservation reservation, PaymentController paymentController, Runnable onSuccess) {
        super("Payment - Reservation #" + reservation.getReservationID());
        this.reservation = reservation;
        this.paymentController = paymentController;
        this.onSuccess = onSuccess;

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(420, 380);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buildForm(reservation.getTotalPrice()), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton payBtn = new JButton("Pay Now");
        JButton cancelBtn = new JButton("Cancel");
        payBtn.addActionListener(e -> processPayment());
        cancelBtn.addActionListener(e -> dispose());
        buttons.add(payBtn);
        buttons.add(cancelBtn);
        add(buttons, BorderLayout.SOUTH);
        methodComboBox.addActionListener(e -> updateMethodFields());
        updateMethodFields();
    }

    /** Builds the payment form for the given amount. */
    public JPanel displayPaymentForm(double amount) {
        return buildForm(amount);
    }

    private JPanel buildForm(double amount) {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        amountField.setText(String.format("%.2f", amount));
        amountField.setEditable(false);
        addRow(form, gbc, 0, new JLabel("Amount ($):"), amountField);
        addRow(form, gbc, 1, new JLabel("Payment Method:"), methodComboBox);
        addRow(form, gbc, 2, new JLabel("Card Number:"), cardNumberField);
        addRow(form, gbc, 3, holderLabel, holderField);
        addRow(form, gbc, 4, expiryLabel, expiryField);
        addRow(form, gbc, 5, cvvLabel, cvvField);
        addRow(form, gbc, 6, bankLabel, bankField);
        return form;
    }

    private static void addRow(JPanel p, GridBagConstraints gbc, int row, JLabel label, JComponent field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        p.add(label, gbc);
        gbc.gridx = 1;
        p.add(field, gbc);
    }

    private void updateMethodFields() {
        boolean credit = CREDIT.equals(methodComboBox.getSelectedItem());
        for (JComponent c : new JComponent[]{holderLabel, holderField, expiryLabel, expiryField, cvvLabel, cvvField}) {
            c.setVisible(credit);
        }
        bankLabel.setVisible(!credit);
        bankField.setVisible(!credit);
        revalidate();
        repaint();
    }

    private void processPayment() {
        String number = cardNumberField.getText().trim();
        if (number.isEmpty()) {
            displayError("Please enter the card number.");
            return;
        }
        PaymentStrategy strategy;
        if (CREDIT.equals(methodComboBox.getSelectedItem())) {
            strategy = new CreditCardPayment(number, holderField.getText().trim(),
                    expiryField.getText().trim(), cvvField.getText().trim());
        } else {
            strategy = new DebitCardPayment(number, bankField.getText().trim());
        }
        try {
            Payment payment = paymentController.processPayment(reservation, strategy);
            if (payment == null) {
                displayError("Payment failed. Check the card number (16 digits), expiry date (MM/YY, not expired)\n"
                        + "and CVV, and make sure the reservation is active and not already paid.");
                return;
            }
            displayConfirmation("Reservation #" + reservation.getReservationID(),
                    paymentController.generateReceipt(payment, reservation.getCustomer()));
            if (onSuccess != null) {
                onSuccess.run();
            }
            dispose();
        } catch (RuntimeException e) {
            displayError("Payment error: " + GuiUtil.reason(e));
        }
    }

    public void displayConfirmation(String bookingRef, String receipt) {
        JTextArea text = new JTextArea("Payment successful for " + bookingRef + "!\n\n" + receipt, 14, 36);
        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(text), "Payment Confirmation",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public void displayError(String message) {
        GuiUtil.error(this, message);
    }
}
