import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class MainFrame extends JFrame {
    private final ReservationClient client;
    private final Utilisateur user;

    private final JPanel statsPanel = new JPanel(new GridLayout(0, 2, 10, 10));

    private final DefaultTableModel resModel = new DefaultTableModel(
            new String[]{"ID", "Salle", "Utilisateur", "Date", "Début", "Fin", "Motif", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable resTable = new JTable(resModel);
    private final JComboBox<Salle> salleCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 9);
    private final JTextField debutField = new JTextField("09:00", 5);
    private final JTextField finField = new JTextField("10:00", 5);
    private final JTextField motifField = new JTextField(14);
    private final JTextField searchField = new JTextField(14);
    private List<Reservation> reservations = new ArrayList<>();

    private final DefaultTableModel salleModel = new DefaultTableModel(
            new String[]{"ID", "Nom", "Type", "Capacité", "Disponible"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable salleTable = new JTable(salleModel);
    private final JTextField sNom = new JTextField(10);
    private final JTextField sType = new JTextField(10);
    private final JTextField sCap = new JTextField(5);
    private final JCheckBox sDispo = new JCheckBox("Disponible", true);
    private List<Salle> salles = new ArrayList<>();

    public MainFrame(ReservationClient client, Utilisateur user) {
        super("Réservation de salles - " + user.nom + " (" + user.role + ")");
        this.client = client;
        this.user = user;
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Tableau de bord", buildDashboard());
        tabs.addTab("Réservations", buildReservations());
        if (user.isAdmin()) {
            tabs.addTab("Salles (admin)", buildSalles());
        }
        setContentPane(tabs);
        setSize(980, 560);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        refreshAll();
    }

    private void refreshAll() {
        loadStats();
        loadSalles();
        loadReservations(null);
    }

    private void info(Response r) {
        JOptionPane.showMessageDialog(this, r.message, r.success ? "Information" : "Erreur",
                r.success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private JPanel buildDashboard() {
        JPanel p = new JPanel(new BorderLayout());
        statsPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JButton refresh = new JButton("Actualiser");
        refresh.addActionListener(e -> loadStats());
        p.add(statsPanel, BorderLayout.CENTER);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(refresh);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    @SuppressWarnings("unchecked")
    private void loadStats() {
        Async.run(this, () -> client.send(new Request("STATS")), res -> {
            statsPanel.removeAll();
            if (res.success) {
                Map<String, Integer> m = (Map<String, Integer>) res.data;
                for (Map.Entry<String, Integer> e : m.entrySet()) {
                    statsPanel.add(new JLabel(e.getKey() + " :"));
                    statsPanel.add(new JLabel(String.valueOf(e.getValue())));
                }
            }
            statsPanel.revalidate();
            statsPanel.repaint();
        });
    }

    private JPanel buildReservations() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Recherche :"));
        top.add(searchField);
        JButton search = new JButton("Rechercher");
        JButton all = new JButton("Tout afficher");
        JButton export = new JButton("Exporter CSV");
        JButton save = new JButton("Sauvegarder (.dat)");
        JButton load = new JButton("Lire (.dat)");
        top.add(search);
        top.add(all);
        top.add(export);
        top.add(save);
        top.add(load);
        p.add(top, BorderLayout.NORTH);

        resTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        p.add(new JScrollPane(resTable), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Salle"));
        form.add(salleCombo);
        form.add(new JLabel("Date"));
        form.add(dateField);
        form.add(new JLabel("Début"));
        form.add(debutField);
        form.add(new JLabel("Fin"));
        form.add(finField);
        form.add(new JLabel("Motif"));
        form.add(motifField);
        JButton add = new JButton("Ajouter");
        JButton mod = new JButton("Modifier");
        JButton cancel = new JButton("Annuler réservation");
        JButton del = new JButton("Supprimer");
        form.add(add);
        form.add(mod);
        form.add(cancel);
        form.add(del);
        p.add(form, BorderLayout.SOUTH);

        resTable.getSelectionModel().addListSelectionListener(e -> {
            int row = resTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < reservations.size()) {
                Reservation r = reservations.get(row);
                for (int i = 0; i < salleCombo.getItemCount(); i++) {
                    if (salleCombo.getItemAt(i).id == r.idSalle) {
                        salleCombo.setSelectedIndex(i);
                    }
                }
                dateField.setText(r.date.toString());
                debutField.setText(r.heureDebut.toString());
                finField.setText(r.heureFin.toString());
                motifField.setText(r.motif);
            }
        });

        search.addActionListener(e -> loadReservations(searchField.getText()));
        all.addActionListener(e -> {
            searchField.setText("");
            loadReservations(null);
        });
        add.addActionListener(e -> saveReservation(true));
        mod.addActionListener(e -> saveReservation(false));
        cancel.addActionListener(e -> simpleAction("CANCEL_RESERVATION"));
        del.addActionListener(e -> simpleAction("DELETE_RESERVATION"));
        export.addActionListener(e -> exportCsv());
        save.addActionListener(e -> saveBinary());
        load.addActionListener(e -> loadBinary());
        return p;
    }

    @SuppressWarnings("unchecked")
    private void loadReservations(String keyword) {
        Request req = keyword == null || keyword.trim().isEmpty()
                ? new Request("LIST_RESERVATIONS") : new Request("SEARCH_RESERVATIONS", keyword);
        Async.run(this, () -> client.send(req), res -> {
            if (res.success) {
                showReservations((List<Reservation>) res.data);
            } else {
                info(res);
            }
        });
    }

    private void showReservations(List<Reservation> list) {
        reservations = list;
        resModel.setRowCount(0);
        for (Reservation r : list) {
            resModel.addRow(new Object[]{r.id, r.nomSalle, r.nomUtilisateur, r.date, r.heureDebut, r.heureFin,
                    r.motif, r.statut});
        }
    }

    private void saveReservation(boolean isNew) {
        Reservation r = new Reservation();
        try {
            Salle s = (Salle) salleCombo.getSelectedItem();
            if (s == null) {
                throw new IllegalArgumentException("Aucune salle sélectionnée.");
            }
            r.idSalle = s.id;
            r.date = LocalDate.parse(dateField.getText().trim());
            r.heureDebut = LocalTime.parse(debutField.getText().trim());
            r.heureFin = LocalTime.parse(finField.getText().trim());
            r.motif = motifField.getText().trim();
            r.idUtilisateur = user.id;
            if (!isNew) {
                int row = resTable.getSelectedRow();
                if (row < 0) {
                    throw new IllegalArgumentException("Sélectionnez une réservation.");
                }
                r.id = reservations.get(row).id;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Saisie invalide (date AAAA-MM-JJ, heure HH:mm) : " + ex.getMessage(),
                    "Erreur", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Request req = new Request(isNew ? "ADD_RESERVATION" : "UPDATE_RESERVATION", r);
        Async.run(this, () -> client.send(req), res -> {
            info(res);
            refreshAll();
        });
    }

    private void simpleAction(String type) {
        int row = resTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une réservation.");
            return;
        }
        int id = reservations.get(row).id;
        Async.run(this, () -> client.send(new Request(type, id)), res -> {
            info(res);
            refreshAll();
        });
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("reservations.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        List<Reservation> snapshot = new ArrayList<>(reservations);
        try {
            FileManager.exportCsv(snapshot, f);
            FileManager.log(user.email, "EXPORT_CSV", "SUCCES - " + f.getName());
            JOptionPane.showMessageDialog(this, "Export CSV terminé : " + f.getAbsolutePath());
        } catch (Exception ex) {
            FileManager.log(user.email, "EXPORT_CSV", "ECHEC - " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveBinary() {
        File f = new File("reservations.dat");
        try {
            FileManager.saveBinary(reservations, f);
            FileManager.log(user.email, "SAUVEGARDE_BINAIRE", "SUCCES - " + f.getName());
            JOptionPane.showMessageDialog(this, "Sauvegardé dans " + f.getAbsolutePath());
        } catch (Exception ex) {
            FileManager.log(user.email, "SAUVEGARDE_BINAIRE", "ECHEC - " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadBinary() {
        File f = new File("reservations.dat");
        try {
            showReservations(FileManager.loadBinary(f));
            FileManager.log(user.email, "LECTURE_BINAIRE", "SUCCES - " + f.getName());
        } catch (Exception ex) {
            FileManager.log(user.email, "LECTURE_BINAIRE", "ECHEC - " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Lecture impossible : " + ex.getMessage(), "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buildSalles() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(new EmptyBorder(8, 8, 8, 8));
        salleTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        p.add(new JScrollPane(salleTable), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Nom"));
        form.add(sNom);
        form.add(new JLabel("Type"));
        form.add(sType);
        form.add(new JLabel("Capacité"));
        form.add(sCap);
        form.add(sDispo);
        JButton add = new JButton("Ajouter");
        JButton mod = new JButton("Modifier");
        JButton del = new JButton("Supprimer");
        form.add(add);
        form.add(mod);
        form.add(del);
        p.add(form, BorderLayout.SOUTH);

        salleTable.getSelectionModel().addListSelectionListener(e -> {
            int row = salleTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < salles.size()) {
                Salle s = salles.get(row);
                sNom.setText(s.nom);
                sType.setText(s.type);
                sCap.setText(String.valueOf(s.capacite));
                sDispo.setSelected(s.disponible);
            }
        });
        add.addActionListener(e -> salleAction("ADD_SALLE"));
        mod.addActionListener(e -> salleAction("UPDATE_SALLE"));
        del.addActionListener(e -> salleAction("DELETE_SALLE"));
        return p;
    }

    private void salleAction(String type) {
        Object data;
        try {
            if ("DELETE_SALLE".equals(type)) {
                int row = salleTable.getSelectedRow();
                if (row < 0) {
                    throw new IllegalArgumentException("Sélectionnez une salle.");
                }
                data = salles.get(row).id;
            } else {
                Salle s = new Salle(0, sNom.getText().trim(), sType.getText().trim(),
                        Integer.parseInt(sCap.getText().trim()), sDispo.isSelected());
                if (s.nom.isEmpty()) {
                    throw new IllegalArgumentException("Nom obligatoire.");
                }
                if ("UPDATE_SALLE".equals(type)) {
                    int row = salleTable.getSelectedRow();
                    if (row < 0) {
                        throw new IllegalArgumentException("Sélectionnez une salle.");
                    }
                    s.id = salles.get(row).id;
                }
                data = s;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Saisie invalide : " + ex.getMessage(), "Erreur",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Object payload = data;
        Async.run(this, () -> client.send(new Request(type, payload)), res -> {
            info(res);
            refreshAll();
        });
    }

    @SuppressWarnings("unchecked")
    private void loadSalles() {
        Async.run(this, () -> client.send(new Request("LIST_SALLES")), res -> {
            if (!res.success) {
                return;
            }
            salles = (List<Salle>) res.data;
            salleModel.setRowCount(0);
            for (Salle s : salles) {
                salleModel.addRow(new Object[]{s.id, s.nom, s.type, s.capacite, s.disponible ? "Oui" : "Non"});
            }
            salleCombo.setModel(new DefaultComboBoxModel<>(salles.toArray(new Salle[0])));
        });
    }
}
