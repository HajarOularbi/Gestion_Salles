import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DatabaseConnection {
    private static final String URL = System.getProperty("db.url",
            "jdbc:mysql://localhost:3306/ReservationDB?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String USER = System.getProperty("db.user", "root");
    private static final String PASS = System.getProperty("db.pass", "");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    static String hash(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) {
                sb.append(String.format("%02x", x));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static Utilisateur authenticate(String email, String motDePasse) throws SQLException {
        String sql = "SELECT id, nom, email, role FROM Utilisateur WHERE email = ? AND motDePasse = ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, hash(motDePasse));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Utilisateur(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4));
                }
            }
        }
        return null;
    }

    public static List<Salle> listSalles() throws SQLException {
        List<Salle> list = new ArrayList<>();
        try (Connection c = getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nom, type, capacite, disponible FROM Salle ORDER BY id")) {
            while (rs.next()) {
                list.add(new Salle(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getBoolean(5)));
            }
        }
        return list;
    }

    public static void addSalle(Salle s) throws SQLException {
        String sql = "INSERT INTO Salle(nom, type, capacite, disponible) VALUES (?,?,?,?)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.nom);
            ps.setString(2, s.type);
            ps.setInt(3, s.capacite);
            ps.setBoolean(4, s.disponible);
            ps.executeUpdate();
        }
    }

    public static void updateSalle(Salle s) throws SQLException {
        String sql = "UPDATE Salle SET nom=?, type=?, capacite=?, disponible=? WHERE id=?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.nom);
            ps.setString(2, s.type);
            ps.setInt(3, s.capacite);
            ps.setBoolean(4, s.disponible);
            ps.setInt(5, s.id);
            ps.executeUpdate();
        }
    }

    public static void deleteSalle(int id) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM Salle WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public static List<Reservation> listReservations(Utilisateur u, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT r.id, r.idUtilisateur, r.idSalle, r.date, r.heureDebut, r.heureFin, r.motif, r.statut, "
                        + "s.nom, u.nom FROM Reservation r JOIN Salle s ON s.id = r.idSalle "
                        + "JOIN Utilisateur u ON u.id = r.idUtilisateur WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!u.isAdmin()) {
            sql.append(" AND r.idUtilisateur = ?");
            params.add(u.id);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (r.motif LIKE ? OR s.nom LIKE ? OR u.nom LIKE ? OR r.statut LIKE ? OR CAST(r.date AS CHAR) LIKE ?)");
            String k = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(k);
            }
        }
        sql.append(" ORDER BY r.date, r.heureDebut");
        List<Reservation> list = new ArrayList<>();
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Reservation r = new Reservation(rs.getInt(1), rs.getInt(2), rs.getInt(3),
                            rs.getDate(4).toLocalDate(), rs.getTime(5).toLocalTime(), rs.getTime(6).toLocalTime(),
                            rs.getString(7), rs.getString(8));
                    r.nomSalle = rs.getString(9);
                    r.nomUtilisateur = rs.getString(10);
                    list.add(r);
                }
            }
        }
        return list;
    }

    private static boolean hasConflict(Connection c, Reservation r, int excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Reservation WHERE idSalle = ? AND date = ? AND statut <> 'ANNULEE' "
                + "AND id <> ? AND heureDebut < ? AND heureFin > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, r.idSalle);
            ps.setDate(2, Date.valueOf(r.date));
            ps.setInt(3, excludeId);
            ps.setTime(4, Time.valueOf(r.heureFin));
            ps.setTime(5, Time.valueOf(r.heureDebut));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private static String lockAndCheck(Connection c, Reservation r, int excludeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT disponible FROM Salle WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, r.idSalle);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "Salle introuvable.";
                }
                if (!rs.getBoolean(1)) {
                    return "Salle indisponible.";
                }
            }
        }
        if (hasConflict(c, r, excludeId)) {
            return "Salle indisponible : créneau déjà réservé.";
        }
        return null;
    }

    public static String addReservation(Reservation r) throws SQLException {
        if (!r.heureDebut.isBefore(r.heureFin)) {
            return "L'heure de début doit précéder l'heure de fin.";
        }
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                String err = lockAndCheck(c, r, 0);
                if (err != null) {
                    c.rollback();
                    return err;
                }
                String sql = "INSERT INTO Reservation(idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut) "
                        + "VALUES (?,?,?,?,?,?,'CONFIRMEE')";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, r.idUtilisateur);
                    ps.setInt(2, r.idSalle);
                    ps.setDate(3, Date.valueOf(r.date));
                    ps.setTime(4, Time.valueOf(r.heureDebut));
                    ps.setTime(5, Time.valueOf(r.heureFin));
                    ps.setString(6, r.motif);
                    ps.executeUpdate();
                }
                c.commit();
                return null;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public static String updateReservation(Reservation r) throws SQLException {
        if (!r.heureDebut.isBefore(r.heureFin)) {
            return "L'heure de début doit précéder l'heure de fin.";
        }
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                String err = lockAndCheck(c, r, r.id);
                if (err != null) {
                    c.rollback();
                    return err;
                }
                String sql = "UPDATE Reservation SET idSalle=?, date=?, heureDebut=?, heureFin=?, motif=?, statut='CONFIRMEE' WHERE id=?";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, r.idSalle);
                    ps.setDate(2, Date.valueOf(r.date));
                    ps.setTime(3, Time.valueOf(r.heureDebut));
                    ps.setTime(4, Time.valueOf(r.heureFin));
                    ps.setString(5, r.motif);
                    ps.setInt(6, r.id);
                    ps.executeUpdate();
                }
                c.commit();
                return null;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public static void cancelReservation(int id) throws SQLException {
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE Reservation SET statut='ANNULEE' WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public static void deleteReservation(int id) throws SQLException {
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Reservation WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public static int ownerOfReservation(int id) throws SQLException {
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT idUtilisateur FROM Reservation WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public static Map<String, Integer> stats() throws SQLException {
        Map<String, Integer> m = new LinkedHashMap<>();
        String[][] queries = {
                {"Réservations (total)", "SELECT COUNT(*) FROM Reservation"},
                {"Réservations confirmées", "SELECT COUNT(*) FROM Reservation WHERE statut='CONFIRMEE'"},
                {"Réservations annulées", "SELECT COUNT(*) FROM Reservation WHERE statut='ANNULEE'"},
                {"Salles (total)", "SELECT COUNT(*) FROM Salle"},
                {"Salles disponibles", "SELECT COUNT(*) FROM Salle WHERE disponible = 1"},
                {"Utilisateurs", "SELECT COUNT(*) FROM Utilisateur"}
        };
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            for (String[] q : queries) {
                try (ResultSet rs = st.executeQuery(q[1])) {
                    rs.next();
                    m.put(q[0], rs.getInt(1));
                }
            }
        }
        return m;
    }
}
