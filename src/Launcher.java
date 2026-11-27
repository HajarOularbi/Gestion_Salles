import javax.swing.SwingUtilities;

public class Launcher {
    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0].toLowerCase() : "client";
        switch (mode) {
            case "server":
                ReservationServer.main(new String[0]);
                break;
            case "test":
                TestClients.main(args.length > 1 ? new String[]{args[1]} : new String[0]);
                break;
            default:
                SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }
}
