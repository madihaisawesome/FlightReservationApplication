package flightreservation.boundary;

import flightreservation.control.LoginController;
import flightreservation.entity.Customer;
import flightreservation.entity.FlightAgent;
import flightreservation.entity.SystemAdmin;
import flightreservation.entity.User;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/** <<boundary>> LoginGUI — login for a chosen role, plus self-registration for customers. */
public class LoginGUI extends JFrame {
    private final LoginController loginController;
    private final String role;

    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JTextField nameField = new JTextField(15);
    private final JTextField emailField = new JTextField(15);
    private final JTextField phoneField = new JTextField(15);
    private final JLabel nameLabel = new JLabel("Full Name:");
    private final JLabel emailLabel = new JLabel("Email:");
    private final JLabel phoneLabel = new JLabel("Phone:");
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton submitBtn = new JButton("Login");
    private final JButton toggleBtn = new JButton("Switch to Register");
    private boolean registerMode = false;

    public LoginGUI(String role) {
        this(role, new LoginController());
    }

    public LoginGUI(String role, LoginController loginController) {
        super(role + " Login");
        this.role = role;
        this.loginController = loginController;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 400);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        addRow(formPanel, gbc, 0, new JLabel("Username:"), usernameField);
        addRow(formPanel, gbc, 1, new JLabel("Password:"), passwordField);
        addRow(formPanel, gbc, 2, nameLabel, nameField);
        addRow(formPanel, gbc, 3, emailLabel, emailField);
        addRow(formPanel, gbc, 4, phoneLabel, phoneField);

        errorLabel.setForeground(Color.RED);
        gbc.gridy = 5;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        formPanel.add(errorLabel, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton backBtn = new JButton("Back");
        backBtn.addActionListener(e -> {
            new MainGUI().setVisible(true);
            dispose();
        });
        submitBtn.addActionListener(e -> handleSubmit());
        toggleBtn.addActionListener(e -> {
            if (registerMode) {
                displayLoginForm(role);
            } else {
                displayRegisterForm();
            }
        });
        buttonPanel.add(backBtn);
        if (isCustomerRole()) { // only customers may register themselves
            buttonPanel.add(toggleBtn);
        }
        buttonPanel.add(submitBtn);

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(submitBtn);
        displayLoginForm(role);
    }

    private static void addRow(JPanel p, GridBagConstraints gbc, int row, JLabel label, JComponent field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        p.add(label, gbc);
        gbc.gridx = 1;
        p.add(field, gbc);
    }

    private boolean isCustomerRole() {
        return "Customer".equalsIgnoreCase(role);
    }

    public void displayLoginForm(String role) {
        registerMode = false;
        setRegisterFieldsVisible(false);
        setTitle(role + " Login");
        submitBtn.setText("Login");
        toggleBtn.setText("Switch to Register");
        showError(" ");
    }

    public void displayRegisterForm() {
        registerMode = true;
        setRegisterFieldsVisible(true);
        setTitle("Customer Registration");
        submitBtn.setText("Register");
        toggleBtn.setText("Switch to Login");
        showError(" ");
    }

    public void showError(String message) {
        errorLabel.setText(message);
    }

    private void setRegisterFieldsVisible(boolean visible) {
        for (JComponent c : new JComponent[]{nameLabel, nameField, emailLabel, emailField, phoneLabel, phoneField}) {
            c.setVisible(visible);
        }
        revalidate();
        repaint();
    }

    private void handleSubmit() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            showError("Username and password required.");
            return;
        }
        try {
            if (registerMode) {
                Map<String, String> details = new HashMap<>();
                details.put("username", username);
                details.put("password", password);
                details.put("name", nameField.getText());
                details.put("email", emailField.getText());
                details.put("phone", phoneField.getText());
                loginController.registerCustomer(details);
                JOptionPane.showMessageDialog(this, "Registration successful. You can now log in.");
                displayLoginForm(role);
            } else {
                User user = loginController.login(username, password, role);
                if (user == null) {
                    showError("Invalid credentials for this role.");
                } else {
                    routeUser(user);
                }
            }
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (RuntimeException e) {
            showError("System error: " + GuiUtil.reason(e));
        }
    }

    private void routeUser(User user) {
        dispose();
        if (user instanceof Customer customer) {
            new CustomerGUI(customer).setVisible(true);
        } else if (user instanceof FlightAgent agent) {
            new AgentGUI(agent).setVisible(true);
        } else if (user instanceof SystemAdmin admin) {
            new AdminGUI(admin).setVisible(true);
        }
    }
}
