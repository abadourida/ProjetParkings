package parking.client;

import parking.commun.Donnees.*;
import parking.commun.Donnees.Action;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import static parking.client.Style.*;
import static parking.commun.Donnees.Statut.*;
import static java.awt.BorderLayout.*;

/** Vue Swing. Toutes les méthodes de cette classe sont appelées sur le thread graphique. */
@SuppressWarnings("serial")
final class Vue extends JPanel {
    interface Commandes {
        void agir(Action action, String site, int place, long reference);
        void seuil(int valeur);
        void exporter();
        void quitter();
    }

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private final Modele modele;
    private final Commandes commandes;
    private final JLabel connexion = texte("Connexion…", 13, GRIS, true);
    private final JLabel alerte = texte(" ", 13, OR, true);
    private final JLabel[] chiffres = new JLabel[4];
    private final String[] pages = {"Parkings", "Réservations", "Historique"};
    private final JButton[] onglets = new JButton[pages.length];
    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = panneau(cartes, null);
    private final JButton seuil = bouton("Seuil", BLANC, BLEU);
    private final JTextField recherche = new JTextField();
    private final JComboBox<String> filtre = new JComboBox<>(new String[]{
            "Tous les états", "Disponibles", "Complets", "Hors ligne"});
    private final JList<Parking> liste = new JList<>();
    private final JPanel plan = panneau(new BorderLayout(0, 12), BLANC);
    private final JPanel actions = panneau(new BorderLayout(), BLANC);
    private final JTable historique = table("Date", "Site", "Événement", "Place", "Compte", "Réf.", "Détail");
    private final JTable reservations = table("Réf.", "Site", "Place", "Titulaire", "Création", "État");
    private final JPanel commandesReservation = panneau(new BorderLayout(), BLANC);
    private boolean actualisation;

    Vue(Modele modele, Commandes commandes) {
        super(new BorderLayout());
        this.modele = modele;
        this.commandes = commandes;
        setBackground(FOND);
        add(entete(), NORTH);
        JPanel centre = panneau(new BorderLayout(0, 14), null);
        centre.setBorder(marge(20, 26));
        centre.add(indicateurs(), NORTH);
        contenu.add(parkings(), pages[0]);
        contenu.add(ongletReservations(), pages[1]);
        contenu.add(ongletHistorique(), pages[2]);
        centre.add(contenu);
        add(centre);
        afficherPage(0);
    }

    private JPanel entete() {
        JPanel barre = panneau(new BorderLayout(), NUIT);
        barre.setBorder(marge(14, 22));
        JPanel gauche = ligne(10, logo(), texte("Parc", 21, BLANC, true), Box.createHorizontalStrut(18));
        for (int i = 0; i < pages.length; i++) {
            int index = i;
            onglets[i] = bouton(pages[i], NUIT, BLANC);
            onglets[i].addActionListener(e -> afficherPage(index));
            gauche.add(onglets[i]);
        }
        barre.add(gauche, WEST);
        JButton quitter = bouton("Déconnexion", new Color(0x294163), BLANC);
        quitter.addActionListener(e -> commandes.quitter());
        Session s = modele.session;
        barre.add(ligne(12, texte(s.nom() + (s.admin() ? "  /  Admin" : "  /  Utilisateur"),
                13, BLANC, true), quitter), EAST);
        return barre;
    }

    void afficherPage(int index) {
        for (int i = 0; i < pages.length; i++) onglets[i].setBackground(i == index ? BLEU : NUIT);
        cartes.show(contenu, pages[index]);
    }

    private JPanel indicateurs() {
        JPanel haut = panneau(new BorderLayout(0, 12), null);
        JPanel titre = panneau(new BorderLayout(), null);
        titre.add(texte("Vue d’ensemble", 25, NUIT, true), WEST);
        seuil.setEnabled(modele.session.admin());
        seuil.addActionListener(e -> {
            JSpinner valeur = new JSpinner(new SpinnerNumberModel(modele.tableau.seuil(), 1, 100, 1));
            if (JOptionPane.showConfirmDialog(this, valeur, "Seuil d’occupation (%)",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    valeur.commitEdit();
                    commandes.seuil((int) valeur.getValue());
                } catch (java.text.ParseException ex) {
                    JOptionPane.showMessageDialog(this, "Saisissez un pourcentage de 1 à 100.");
                }
            }
        });
        titre.add(ligne(8, connexion, seuil), EAST);
        haut.add(titre, NORTH);
        JPanel cartes = panneau(new GridLayout(1, 4, 14, 0), null);
        String[] noms = {"Places en service", "Disponibles", "Occupées", "Réservées"};
        Color[] couleurs = {NUIT, VERT, BLEU, OR};
        for (int i = 0; i < 4; i++) {
            JPanel carte = panneau(new BorderLayout(), BLANC);
            carte.setBorder(cadre(14, 16));
            chiffres[i] = texte("–", 27, couleurs[i], true);
            carte.add(chiffres[i], WEST);
            carte.add(texte(noms[i], 13, GRIS, true), EAST);
            cartes.add(carte);
        }
        haut.add(cartes);
        alerte.setOpaque(true);
        alerte.setBorder(marge(9, 14));
        haut.add(alerte, SOUTH);
        return haut;
    }

    private JPanel parkings() {
        JPanel zone = panneau(new BorderLayout(16, 0), null);
        JPanel gauche = panneau(new BorderLayout(0, 12), null);
        gauche.setPreferredSize(new Dimension(368, 100));
        JPanel outils = panneau(new BorderLayout(8, 0), null);
        recherche.setToolTipText("Identifiant ou localisation");
        recherche.setBorder(cadre(10, 10));
        outils.add(recherche);
        outils.add(filtre, EAST);
        JPanel rechercheSite = panneau(new BorderLayout(0, 8), null);
        rechercheSite.add(texte("Rechercher par identifiant ou lieu", 13, GRIS, true), NORTH);
        rechercheSite.add(outils);
        gauche.add(rechercheSite, NORTH);
        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setCellRenderer((l, p, index, selection, focus) -> resume(p, selection));
        liste.setFixedCellHeight(104);
        liste.setBackground(FOND);
        liste.addListSelectionListener(e -> {
            if (actualisation || e.getValueIsAdjusting()) return;
            Parking p = liste.getSelectedValue();
            modele.site = p == null ? null : p.id();
            modele.place = 0;
            afficherPlan();
        });
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { filtrer(); }
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
        });
        filtre.addActionListener(e -> filtrer());
        gauche.add(defilement(liste));
        zone.add(gauche, WEST);
        plan.setBorder(cadre(18, 20));
        zone.add(plan);
        return zone;
    }

    private JPanel resume(Parking p, boolean selection) {
        JPanel carte = panneau(new BorderLayout(0, 8), selection ? new Color(0xe8efff) : BLANC);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 6, 0, selection ? BLEU : FOND), marge(10, 12)));
        Color etat = !p.actif() ? ROUGE : p.alerte(modele.tableau.seuil()) ? OR : VERT;
        String statut = !p.actif() ? "Hors ligne" : p.libres() == 0 ? "Complet" : "En ligne";
        JPanel titre = panneau(new BorderLayout(8, 0), null);
        titre.add(texte(p.id() + "   " + p.lieu(), 14, NUIT, true));
        titre.add(texte("● " + statut, 12, etat, true), EAST);
        carte.add(titre, NORTH);
        String detail = p.actif() ? p.libres() + " libres sur " + p.total()
                + "     •     " + pourcent(p) + " occupées" : "Disponibilité inconnue";
        carte.add(texte(detail, 13, GRIS, false));
        carte.add(new Barre(p.actif() ? p.taux() : 0, etat), SOUTH);
        return carte;
    }

    private static String pourcent(Parking p) { return String.format(java.util.Locale.FRANCE, "%.1f %%", p.taux()); }

    private void filtrer() {
        List<Parking> visibles = modele.filtrer(recherche.getText(), filtre.getSelectedIndex());
        int index = 0;
        for (int i = 0; i < visibles.size(); i++)
            if (visibles.get(i).id().equals(modele.site)) index = i;
        String site = visibles.isEmpty() ? null : visibles.get(index).id();
        if (!java.util.Objects.equals(site, modele.site)) modele.place = 0;
        modele.site = site;
        int debut = liste.getFirstVisibleIndex();
        actualisation = true;
        liste.setListData(visibles.toArray(Parking[]::new));
        if (site != null) liste.setSelectedIndex(index);
        if (debut >= 0 && debut < visibles.size()) liste.ensureIndexIsVisible(debut);
        actualisation = false;
        afficherPlan();
    }

    private final JPanel grille = panneau(new GridLayout(0, 6, 8, 8), BLANC);
    private final JScrollPane places = defilement(grille);
    private String siteAffiche;

    private void afficherPlan() {
        Parking p = modele.selection();
        plan.removeAll();
        if (p == null) {
            plan.add(texte("Aucun parking ne correspond à la recherche.", 15, GRIS, true));
        } else {
            JPanel info = panneau(new BorderLayout(0, 8), null);
            info.add(texte(p.id() + "   /   " + p.lieu(), 19, NUIT, true), NORTH);
            String dernier = p.dernierMessage() == null ? "En attente d’un agent" :
                    "Dernier message à " + HEURE.format(p.dernierMessage());
            info.add(texte(dernier + "     •     " + (p.actif() ? p.libres() + " places libres"
                    : "Hors ligne"), 13, GRIS, false));
            if (p.actif()) info.add(ligne(6, texte("■ Libre", 12, VERT, true),
                    texte("■ Occupée", 12, GRIS, true), texte("■ Réservée", 12, OR, true),
                    texte("■ Sélection", 12, BLEU, true)), SOUTH);
            plan.add(info, NORTH);
            if (p.actif()) {
                dessinerPlaces(p);
                boutons(actions, p, modele.place, modele.reservation());
                plan.add(places);
                plan.add(actions, SOUTH);
            } else {
                plan.add(texte("Réservations suspendues jusqu’au retour de l’agent.", 14, ROUGE, true));
            }
        }
        plan.revalidate();
        plan.repaint();
    }

    private void dessinerPlaces(Parking p) {
        if (!p.id().equals(siteAffiche)) {
            siteAffiche = p.id();
            grille.removeAll();
            for (int i = 1; i <= p.total(); i++) {
                int n = i;
                JButton b = bouton(String.format(java.util.Locale.ROOT, "%02d", n), MENTHE, VERT);
                b.setPreferredSize(new Dimension(52, 42));
                b.addActionListener(e -> {
                    modele.place = n;
                    afficherPlan();
                });
                grille.add(b);
            }
            places.getVerticalScrollBar().setValue(0);
        }
        for (int i = 0; i < p.total(); i++) {
            char etat = p.places().charAt(i);
            JButton b = (JButton) grille.getComponent(i);
            boolean choix = modele.place == i + 1;
            b.setBackground(choix ? BLEU : etat == 'L' ? MENTHE : etat == 'R' ? SABLE : LIGNE);
            b.setForeground(choix ? BLANC : etat == 'L' ? VERT : etat == 'R' ? OR : GRIS);
            b.setToolTipText("Place " + (i + 1) + " • " + libelle(etat));
        }
    }

    private String libelle(char etat) {
        return switch (etat) {
            case 'L' -> "Libre";
            case 'R' -> "Réservée";
            case 'C' -> "Occupée sur réservation";
            default -> "Occupée";
        };
    }

    private void boutons(JPanel zone, Parking p, int n, Reservation r) {
        zone.removeAll();
        zone.setPreferredSize(new Dimension(100, 38));
        if (p == null || n == 0) {
            zone.add(texte(zone == actions ? "Sélectionnez une place sur le plan." :
                    "Sélectionnez une réservation.", 14, GRIS, false));
        } else {
            char code = p.places().charAt(n - 1);
            String etat = zone == actions ? libelle(code) : statut(r);
            zone.add(texte(p.id() + "  /  " + n + "   •   " + etat, 13, NUIT, true));
            JPanel droite = ligne(4);
            if (code == 'L' && r == null && p.actif())
                ajouter(droite, "Réserver", Action.RESERVER, p.id(), n, 0);
            if (r != null && r.statut() == ACTIVE) {
                ajouter(droite, "Annuler", Action.ANNULER, p.id(), n, r.reference());
                if (p.actif()) ajouter(droite, "Confirmer l’entrée", Action.OCCUPER, p.id(), n, r.reference());
            }
            if (p.actif() && (r != null && r.statut() == EN_COURS ||
                    r == null && code == 'X' && modele.session.admin()))
                ajouter(droite, "Libérer", Action.LIBERER, p.id(), n, r == null ? 0 : r.reference());
            zone.add(droite, EAST);
        }
        zone.revalidate();
        zone.repaint();
    }

    private void ajouter(JPanel zone, String nom, Action action, String site, int n, long ref) {
        boolean annuler = action == Action.ANNULER;
        JButton bouton = bouton(nom, annuler ? ROSE : BLEU, annuler ? ROUGE : BLANC);
        bouton.addActionListener(e -> {
            bouton.setEnabled(false);
            commandes.agir(action, site, n, ref);
        });
        zone.add(bouton);
    }

    private static JScrollPane defilement(JComponent composant) {
        JScrollPane panneau = new JScrollPane(composant);
        panneau.setBorder(null);
        panneau.getViewport().setBackground(BLANC);
        panneau.getVerticalScrollBar().setUnitIncrement(20);
        return panneau;
    }

    private static JTable table(String... colonnes) {
        JTable t = new JTable(new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int ligne, int colonne) { return false; }
        });
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(34);
        t.setFont(police(13, false));
        t.setForeground(NUIT);
        t.setGridColor(LIGNE);
        t.setSelectionBackground(new Color(0xdfe9ff));
        t.setSelectionForeground(NUIT);
        t.getTableHeader().setFont(police(13, true));
        t.getTableHeader().setPreferredSize(new Dimension(100, 36));
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    private JPanel ongletReservations() {
        JPanel onglet = panneau(new BorderLayout(0, 12), BLANC);
        onglet.setBorder(cadre(16, 18));
        onglet.add(texte(modele.session.admin() ? "Toutes les réservations" :
                "Mes réservations", 18, NUIT, true), NORTH);
        onglet.add(defilement(reservations));
        onglet.add(commandesReservation, SOUTH);
        reservations.getSelectionModel().addListSelectionListener(e -> {
            if (!actualisation && !e.getValueIsAdjusting()) selectionReservation();
        });
        return onglet;
    }

    private void selectionReservation() {
        int ligne = reservations.getSelectedRow();
        if (ligne < 0) {
            boutons(commandesReservation, null, 0, null);
            return;
        }
        List<Reservation> toutes = modele.tableau.reservations();
        Reservation r = toutes.get(toutes.size() - ligne - 1);
        Parking p = modele.tableau.parkings().stream().filter(v -> v.id().equals(r.site())).findFirst().orElseThrow();
        boutons(commandesReservation, p, r.place(), r);
    }

    private JPanel ongletHistorique() {
        JPanel onglet = panneau(new BorderLayout(0, 12), BLANC);
        onglet.setBorder(cadre(16, 18));
        JPanel haut = panneau(new BorderLayout(), BLANC);
        haut.add(texte("200 derniers événements", 18, NUIT, true));
        JButton exporter = bouton("Tout exporter en CSV", BLEU, BLANC);
        exporter.addActionListener(e -> commandes.exporter());
        haut.add(exporter, EAST);
        onglet.add(haut, NORTH);
        int[] largeurs = {170, 55, 160, 50, 90, 50, 355};
        for (int i = 0; i < largeurs.length; i++)
            historique.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        onglet.add(defilement(historique));
        return onglet;
    }

    private String statut(Reservation r) {
        return switch (r.statut()) {
            case ACTIVE -> "Réservée";
            case EN_COURS -> "En cours";
            case ANNULEE -> "Annulée";
            case TERMINEE -> "Terminée";
        };
    }

    private void tables() {
        actualisation = true;
        DefaultTableModel h = (DefaultTableModel) historique.getModel();
        h.setRowCount(0);
        for (Evenement e : modele.tableau.evenements())
            h.addRow(new Object[]{DATE.format(e.date()), e.site(), e.type(), e.place() == 0 ? "" : e.place(),
                    e.nom(), e.reference() == 0 ? "" : e.reference(), e.detail()});
        int ligne = reservations.getSelectedRow();
        Object reference = ligne < 0 ? null : reservations.getValueAt(ligne, 0);
        DefaultTableModel t = (DefaultTableModel) reservations.getModel();
        t.setRowCount(0);
        List<Reservation> toutes = modele.tableau.reservations();
        for (int i = toutes.size() - 1; i >= 0; i--) {
            Reservation r = toutes.get(i);
            t.addRow(new Object[]{r.reference(), r.site(), r.place(), r.nom(), DATE.format(r.creation()), statut(r)});
            if (Long.valueOf(r.reference()).equals(reference))
                reservations.setRowSelectionInterval(t.getRowCount() - 1, t.getRowCount() - 1);
        }
        actualisation = false;
        selectionReservation();
    }

    void indisponible() {
        connexion.setText("Serveur inaccessible");
        connexion.setForeground(ROUGE);
        alerte.setText("Données figées • tentative de reconnexion automatique");
        alerte.setBackground(ROSE);
        alerte.setForeground(ROUGE);
    }

    void afficher(Tableau valeur) {
        modele.tableau = valeur;
        connexion.setText("●  Actualisé à " + HEURE.format(Instant.now()));
        connexion.setForeground(VERT);
        seuil.setText("Seuil  " + valeur.seuil() + " %");
        chiffres[0].setText("" + modele.actifs().mapToInt(Parking::total).sum());
        chiffres[1].setText("" + modele.actifs().mapToInt(Parking::libres).sum());
        chiffres[2].setText("" + modele.actifs().mapToInt(Parking::occupees).sum());
        chiffres[3].setText("" + modele.actifs().mapToInt(Parking::reservees).sum());
        List<String> messages = new ArrayList<>();
        for (Parking p : valeur.parkings()) {
            if (!p.actif()) messages.add(p.id() + " hors ligne");
            else if (p.libres() == 0) messages.add(p.id() + " complet");
            else if (p.alerte(valeur.seuil())) messages.add(p.id() + " à " + pourcent(p));
        }
        valeur.evenements().stream().filter(e -> e.type().equals("ANOMALIE")
                && e.date().isAfter(Instant.now().minusSeconds(20))).findFirst()
                .ifPresent(e -> messages.add(e.site() + " · anomalie capteur"));
        alerte.setText(messages.isEmpty() ? "Tous les sites sont opérationnels" :
                "Alertes     /     " + String.join("     •     ", messages));
        alerte.setToolTipText(alerte.getText());
        alerte.setBackground(messages.isEmpty() ? MENTHE : SABLE);
        alerte.setForeground(messages.isEmpty() ? VERT : OR);
        filtrer();
        tables();
    }
}
