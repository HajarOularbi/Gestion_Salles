import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class LoginFrame extends JFrame {
    private final JTextField hostField = new JTextField(System.getProperty("server.host", "localhost"));
    private final JTextField emailField = new JTextField("admin@ensa.ma");
    private final JPasswordField passField = new JPasswordField("admin123");
    private final JButton loginButton = new JButton("Se connecter");

    public LoginFrame() {
        super("Réservation de salles - Authentification");
        JPanel p = new JPanel(new GridLayout(4, 2, 8, 8));
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        p.add(new JLabel("Serveur :"));
        p.add(hostField);
        p.add(new JLabel("Email :"));
        p.add(emailField);
        p.add(new JLabel("Mot de passe :"));
        p.add(passField);
        p.add(new JLabel());
        p.add(loginButton);
        setContentPane(p);
        pack();
        setSize(380, 220);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> login());
    }

    private void login() {
        loginButton.setEnabled(false);
        String host = hostField.getText().trim();
        String email = emailField.getText().trim();
        String pwd = new String(passField.getPassword());
        ReservationClient client = new ReservationClient(host, ReservationServer.PORT);
        Async.run(this, () -> {
            client.connect();
            return client.send(new Request("LOGIN", new String[]{email, pwd}));
        }, res -> {
            loginButton.setEnabled(true);
            if (res.success) {
                new MainFrame(client, (Utilisateur) res.data).setVisible(true);
                dispose();
            } else {
                client.close();
                JOptionPane.showMessageDialog(this, res.message, "Échec", JOptionPane.WARNING_MESSAGE);
            }
        });
    }
}
