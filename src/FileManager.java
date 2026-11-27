import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class FileManager {
    private static final Object LOG_LOCK = new Object();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void log(String utilisateur, String operation, String resultat) {
        String line = LocalDateTime.now().format(FMT) + " | " + utilisateur + " | " + operation + " | " + resultat;
        synchronized (LOG_LOCK) {
            try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream("logs.txt", true), StandardCharsets.UTF_8))) {
                w.write(line);
                w.newLine();
            } catch (IOException e) {
                System.err.println("Erreur écriture logs : " + e.getMessage());
            }
        }
    }

    private static String csv(String s) {
        if (s == null) {
            return "";
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    public static void exportCsv(List<Reservation> list, File file) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            w.write("id;idUtilisateur;utilisateur;idSalle;salle;date;heureDebut;heureFin;motif;statut");
            w.newLine();
            for (Reservation r : list) {
                w.write(r.id + ";" + r.idUtilisateur + ";" + csv(r.nomUtilisateur) + ";" + r.idSalle + ";"
                        + csv(r.nomSalle) + ";" + r.date + ";" + r.heureDebut + ";" + r.heureFin + ";"
                        + csv(r.motif) + ";" + r.statut);
                w.newLine();
            }
        }
    }

    public static void saveBinary(List<Reservation> list, File file) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(new ArrayList<>(list));
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Reservation> loadBinary(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (List<Reservation>) in.readObject();
        }
    }
}
