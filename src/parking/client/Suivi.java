package parking.client;

import parking.commun.Donnees.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import static java.awt.BorderLayout.*;
import static parking.client.Style.*;
import static parking.client.Modele.*;

/** Vues tabulaires alimentées par le même instantané RMI que le tableau de bord. */
final class Suivi {
    private static final DateTimeFormatter INSTANT = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private final Modele modele;
    private final Vue.Commandes commandes;
    private final ActionsPlace actions;
    private final JTable reservations = table("Réf.", "Parking", "Place", "Titulaire", "Création", "État");
    private final JTable historique = table("Date", "Site", "Événement", "Place", "Compte", "Réf.", "Détail");
    private final JTable stats = table("Parking", "Total", "Occupées", "Réservées", "Disponibles", "Taux");
    private final JLabel[] chiffres = new JLabel[4];
    private final JLabel alerte = etiquette("");
    private final JLabel seuilActuel = etiquette("");
    private final JSpinner seuil = new JSpinner(new SpinnerNumberModel(80, 1, 100, 1));
    private final JButton valider = principal("Appliquer");
    private boolean actualisation;
    private int dernierSeuil = -1;
    private List<Reservation> dernieresReservations = List.of();
    private List<Evenement> derniersEvenements = List.of();

    Suivi(Modele modele, Vue.Commandes commandes) {
        this.modele = modele;
        this.commandes = commandes;
        actions = new ActionsPlace(modele, commandes);
        reservations.getSelectionModel().addListSelectionListener(e -> {
            if (!actualisation && !e.getValueIsAdjusting()) selection();
        });
        largeurs(reservations, 65, 105, 95, 125, 170, 118);
        largeurs(historique, 158, 67, 134, 62, 83, 46, 268);
        historique.getColumnModel().getColumn(0).setMinWidth(148);
        reservations.getColumnModel().getColumn(4).setMinWidth(148);
        largeurs(stats, 210, 63, 96, 100, 110, 77);
    }

    private static JTable table(String... colonnes) {
        JTable t = new JTable(new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int ligne, int colonne) { return false; }
        }) {
            @Override public Dimension getPreferredScrollableViewportSize() {
                return new Dimension(350, Math.max(getRowHeight(), getRowHeight() * getRowCount()));
            }

            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    g.setColor(GRIS);
                    g.setFont(police(12, false));
                    g.drawString("Aucune donnée à afficher pour le moment.", 8, 25);
                }
            }

            @Override public String getToolTipText(MouseEvent e) {
                int ligne = rowAtPoint(e.getPoint()), colonne = columnAtPoint(e.getPoint());
                return ligne < 0 || colonne < 0 ? null : String.valueOf(getValueAt(ligne, colonne));
            }
        };
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(41);
        t.setFillsViewportHeight(true);
        t.setFont(police(12, false));
        t.setForeground(ENCRE);
        t.setGridColor(LIGNE);
        t.setShowVerticalLines(false);
        t.setSelectionBackground(BLEU_CLAIR);
        t.setSelectionForeground(BLEU_FONCE);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable grille, Object v, boolean selection,
                                                                    boolean focus, int ligne, int col) {
                super.getTableCellRendererComponent(grille, v, selection, focus, ligne, col);
                setBorder(focus ? BorderFactory.createLineBorder(BLEU) : marge(0, 6));
                return this;
            }
        });
        JTableHeader haut = t.getTableHeader();
        haut.setReorderingAllowed(false);
        haut.setPreferredSize(new Dimension(100, 32));
        haut.setDefaultRenderer((table, valeur, choisi, focus, ligne, col) -> {
            JLabel label = texte(valeur.toString().toUpperCase(java.util.Locale.FRANCE), 10, GRIS, true);
            label.setOpaque(true);
            label.setBackground(PALE);
            label.setBorder(marge(0, 6));
            return label;
        });
        return t;
    }

    private static void largeurs(JTable t, int... largeurs) {
        for (int i = 0; i < largeurs.length; i++)
            t.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
    }

    private JPanel section(JTable grille, String titre, JComponent complement) {
        Carte carte = new Carte(new BorderLayout(0, 12), 14, 14) {
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        JPanel entete = panneau(new BorderLayout(), null);
        entete.add(texte(titre, 14, ENCRE, true));
        if (complement != null) entete.add(complement, EAST);
        carte.add(entete, NORTH);
        JScrollPane defilement = defilement(grille, BLANC);
        defilement.setBorder(BorderFactory.createEmptyBorder());
        defilement.setMinimumSize(new Dimension(100, 80));
        carte.add(defilement);
        JPanel page = panneau(new BorderLayout(0, 16), null);
        page.setBorder(marge(18, 18));
        JPanel support = panneau(null, null);
        support.setLayout(new BoxLayout(support, BoxLayout.Y_AXIS));
        support.add(carte);
        grille.getModel().addTableModelListener(e -> carte.revalidate());
        page.add(support);
        return page;
    }

    JPanel reservations() {
        JPanel page = section(reservations, modele.session.admin() ? "Toutes les réservations" : "Mes réservations",
                etiquette("Sélectionnez une réservation pour la gérer."));
        page.add(actions, SOUTH);
        return page;
    }

    JPanel historique() {
        Bouton exporter = principal("Tout exporter en CSV");
        exporter.addActionListener(e -> commandes.exporter());
        return section(historique, "200 derniers événements", exporter);
    }

    JPanel statistiques() {
        JPanel page = section(stats, "Occupation par parking", alerte);
        JPanel bilan = panneau(new GridLayout(1, 4, 14, 0), null);
        String[] titres = {"Places en service", "Disponibles", "Occupées", "Réservées"};
        Color[] couleurs = {ENCRE, VERT_FONCE, CARMIN, BLEU};
        for (int i = 0; i < titres.length; i++) {
            Carte carte = new Carte(new BorderLayout(0, 7), 16, 16);
            chiffres[i] = texte("—", 24, couleurs[i], true);
            carte.add(texte(titres[i], 12, GRIS, true), NORTH);
            carte.add(chiffres[i]);
            bilan.add(carte);
        }
        page.add(bilan, NORTH);
        return page;
    }

    JScrollPane administration() {
        Carte carte = new Carte(new BorderLayout(0, 18), 22, 22);
        carte.add(pile(6, titre("Seuil d’alerte"), seuilActuel), NORTH);
        seuil.setPreferredSize(new Dimension(76, 32));
        seuil.setFont(police(13, true));
        seuil.getAccessibleContext().setAccessibleName("Seuil d’occupation en pourcentage");
        JLabel erreur = texte(" ", 12, CARMIN, false);
        valider.addActionListener(e -> {
            try {
                seuil.commitEdit();
                erreur.setText(" ");
                commandes.seuil((int) seuil.getValue());
            } catch (java.text.ParseException ex) {
                erreur.setText("Choisissez une valeur de 1 à 100.");
            }
        });
        carte.add(ligne(10, seuil, texte("%", 13, GRIS, true), valider, erreur));
        carte.add(etiquette("Le seuil s’applique à tous les parkings. Les réservations seules ne comptent pas comme des véhicules."), SOUTH);
        return page(carte);
    }

    void afficher() {
        Tableau t = modele.tableau;
        if (dernierSeuil != t.seuil()) {
            dernierSeuil = t.seuil();
            seuil.setValue(dernierSeuil);
            seuilActuel.setText("Alerte d’occupation à partir de " + dernierSeuil + " %.");
        }
        chiffres[0].setText("" + modele.actifs().mapToInt(Parking::total).sum());
        chiffres[1].setText("" + modele.actifs().mapToInt(Parking::libres).sum());
        chiffres[2].setText("" + modele.actifs().mapToInt(Parking::occupees).sum());
        chiffres[3].setText("" + modele.actifs().mapToInt(Parking::reservees).sum());
        alerte.setText("Seuil d’alerte : " + t.seuil() + " %   ·   Totaux des sites actifs");
        DefaultTableModel mesures = (DefaultTableModel) stats.getModel();
        mesures.setRowCount(0);
        for (Parking p : t.parkings())
            mesures.addRow(new Object[]{nom(p), p.total(), p.actif() ? p.occupees() : "—",
                    p.actif() ? p.reservees() : "—", p.actif() ? p.libres() : "—",
                    p.actif() ? pourcent(p.taux()) : "Inactif"});
        if (!derniersEvenements.equals(t.evenements())) {
            derniersEvenements = t.evenements();
            DefaultTableModel journal = (DefaultTableModel) historique.getModel();
            journal.setRowCount(0);
            for (Evenement e : derniersEvenements)
                journal.addRow(new Object[]{INSTANT.format(e.date()), identifiant(e.site()), e.type(),
                        e.place() == 0 ? "" : numero(e.place()), e.nom(),
                        e.reference() == 0 ? "" : e.reference(), e.detail()});
        }

        if (!dernieresReservations.equals(t.reservations())) {
            dernieresReservations = t.reservations();
            remplacerReservations(dernieresReservations);
        }
        selection();
    }

    private void remplacerReservations(List<Reservation> toutes) {
        actualisation = true;
        int ligne = reservations.getSelectedRow();
        Object reference = ligne < 0 ? null : reservations.getValueAt(ligne, 0);
        DefaultTableModel lignes = (DefaultTableModel) reservations.getModel();
        lignes.setRowCount(0);
        for (int i = toutes.size() - 1; i >= 0; i--) {
            Reservation r = toutes.get(i);
            lignes.addRow(new Object[]{r.reference(), identifiant(r.site()), numero(r.place()),
                    r.nom(), INSTANT.format(r.creation()), ActionsPlace.statut(r)});
            int index = lignes.getRowCount() - 1;
            if (Long.valueOf(r.reference()).equals(reference)) reservations.setRowSelectionInterval(index, index);
        }
        actualisation = false;
    }

    private void selection() {
        int ligne = reservations.getSelectedRow();
        if (ligne < 0) {
            actions.masquer();
            return;
        }
        List<Reservation> liste = modele.tableau.reservations();
        Reservation r = liste.get(liste.size() - ligne - 1);
        Parking p = modele.tableau.parkings().stream().filter(v -> v.id().equals(r.site())).findFirst().orElse(null);
        actions.afficher(p, r.place(), r);
    }
}
