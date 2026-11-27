import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

public class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id;
    public int idUtilisateur;
    public int idSalle;
    public LocalDate date;
    public LocalTime heureDebut;
    public LocalTime heureFin;
    public String motif;
    public String statut;
    public String nomSalle;
    public String nomUtilisateur;

    public Reservation() {
    }

    public Reservation(int id, int idUtilisateur, int idSalle, LocalDate date, LocalTime heureDebut,
                       LocalTime heureFin, String motif, String statut) {
        this.id = id;
        this.idUtilisateur = idUtilisateur;
        this.idSalle = idSalle;
        this.date = date;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
        this.motif = motif;
        this.statut = statut;
    }
}
