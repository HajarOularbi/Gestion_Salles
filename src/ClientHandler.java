import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.Map;

public class ClientHandler implements Runnable {
    private static final Object RESERVATION_LOCK = new Object();
    private final Socket socket;
    private Utilisateur current;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        String who = socket.getRemoteSocketAddress().toString();
        System.out.println("Client connecté : " + who + " [" + Thread.currentThread().getName() + "]");
        try (Socket s = socket;
             ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {
            out.flush();
            while (true) {
                Request req = (Request) in.readObject();
                Response res = handle(req);
                out.writeObject(res);
                out.flush();
                out.reset();
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client déconnecté : " + who);
        }
    }

    private String name() {
        return current == null ? "anonyme" : current.email;
    }

    private Response done(String op, Response r) {
        FileManager.log(name(), op, r.success ? "SUCCES" : "ECHEC - " + r.message);
        return r;
    }

    @SuppressWarnings("unchecked")
    private Response handle(Request req) {
        String op = req.type;
        try {
            if ("LOGIN".equals(op)) {
                String[] cred = (String[]) req.data;
                Utilisateur u = DatabaseConnection.authenticate(cred[0], cred[1]);
                if (u == null) {
                    FileManager.log(cred[0], op, "ECHEC - identifiants invalides");
                    return Response.error("Email ou mot de passe incorrect.");
                }
                current = u;
                return done(op, Response.ok("Authentification réussie.", u));
            }
            if (current == null) {
                return done(op, Response.error("Authentification requise."));
            }
            switch (op) {
                case "LIST_SALLES":
                    return done(op, Response.ok("OK", DatabaseConnection.listSalles()));
                case "ADD_SALLE":
                case "UPDATE_SALLE":
                case "DELETE_SALLE":
                    if (!current.isAdmin()) {
                        return done(op, Response.error("Accès réservé à l'administrateur."));
                    }
                    if ("ADD_SALLE".equals(op)) {
                        DatabaseConnection.addSalle((Salle) req.data);
                    } else if ("UPDATE_SALLE".equals(op)) {
                        DatabaseConnection.updateSalle((Salle) req.data);
                    } else {
                        DatabaseConnection.deleteSalle((Integer) req.data);
                    }
                    return done(op, Response.ok("Opération effectuée.", null));
                case "LIST_RESERVATIONS":
                case "SEARCH_RESERVATIONS": {
                    String kw = "SEARCH_RESERVATIONS".equals(op) ? (String) req.data : null;
                    List<Reservation> list = DatabaseConnection.listReservations(current, kw);
                    return done(op, Response.ok("OK", list));
                }
                case "ADD_RESERVATION": {
                    Reservation r = (Reservation) req.data;
                    r.idUtilisateur = current.id;
                    String err;
                    synchronized (RESERVATION_LOCK) {
                        err = DatabaseConnection.addReservation(r);
                    }
                    return done(op, err == null ? Response.ok("Réservation confirmée.", null) : Response.error(err));
                }
                case "UPDATE_RESERVATION": {
                    Reservation r = (Reservation) req.data;
                    if (!canTouch(r.id)) {
                        return done(op, Response.error("Réservation non autorisée."));
                    }
                    String err;
                    synchronized (RESERVATION_LOCK) {
                        err = DatabaseConnection.updateReservation(r);
                    }
                    return done(op, err == null ? Response.ok("Réservation modifiée.", null) : Response.error(err));
                }
                case "CANCEL_RESERVATION": {
                    int id = (Integer) req.data;
                    if (!canTouch(id)) {
                        return done(op, Response.error("Réservation non autorisée."));
                    }
                    DatabaseConnection.cancelReservation(id);
                    return done(op, Response.ok("Réservation annulée.", null));
                }
                case "DELETE_RESERVATION": {
                    int id = (Integer) req.data;
                    if (!canTouch(id)) {
                        return done(op, Response.error("Réservation non autorisée."));
                    }
                    DatabaseConnection.deleteReservation(id);
                    return done(op, Response.ok("Réservation supprimée.", null));
                }
                case "STATS": {
                    Map<String, Integer> m = DatabaseConnection.stats();
                    return done(op, Response.ok("OK", m));
                }
                default:
                    return done(op, Response.error("Opération inconnue : " + op));
            }
        } catch (Exception e) {
            return done(op, Response.error("Erreur serveur : " + e.getMessage()));
        }
    }

    private boolean canTouch(int reservationId) throws Exception {
        if (current.isAdmin()) {
            return true;
        }
        return DatabaseConnection.ownerOfReservation(reservationId) == current.id;
    }
}
