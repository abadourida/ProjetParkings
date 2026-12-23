package parking.client;

import parking.commun.Donnees.*;
import parking.commun.ServiceParking;
import parking.commun.Donnees.Action;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public final class TestVue {
    private static void disposer(Container c) {
        c.doLayout();
        for (Component e : c.getComponents()) if (e instanceof Container fils) disposer(fils);
    }

    private static <T extends Component> Stream<T> visibles(Component c, Class<T> type) {
        if (!c.isVisible()) return Stream.empty();
        if (type.isInstance(c)) return Stream.of(type.cast(c));
        if (c instanceof Container parent)
            return Arrays.stream(parent.getComponents()).flatMap(enfant -> visibles(enfant, type));
        return Stream.empty();
    }

    private static JButton rechercher(Container parent, String texte) {
        return visibles(parent, JButton.class).filter(b -> texte.equals(b.getText())).findFirst().orElse(null);
    }

    private static void cliquer(Container parent, String texte) {
        JButton bouton = rechercher(parent, texte);
        if (bouton == null || !bouton.isEnabled()) throw new AssertionError("Bouton absent " + texte);
        bouton.doClick(0);
    }

    /** Rejoue les clics du titulaire avec le vrai service, sans fenêtre ni transport réseau. */
    public static void parcours(ServiceParking service, Session session) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Modele m = new Modele(session);
            Vue vue = new Vue(m, new Vue.Commandes() {
                public void agir(Action a, String site, int place, long ref) {
                    try { service.agir(session.jeton(), a, site, place, ref); }
                    catch (Exception e) { throw new AssertionError(e); }
                }
                public void seuil(int n) { throw new AssertionError(); }
                public void exporter() { throw new AssertionError(); }
                public void quitter() { throw new AssertionError(); }
            });
            try {
                vue.afficher(service.consulter(session.jeton()));
                if (rechercher(vue, "Administration") != null) throw new AssertionError("Menu administrateur visible");
                cliquer(vue, "Parkings");
                cliquer(vue, "Voir détail");
                String[] clics = {"A-03", "Réserver", "Annuler", "Réserver", "Confirmer l’entrée", "Libérer"};
                String attendus = "LRLRCL";
                for (int i = 0; i < clics.length; i++) {
                    cliquer(vue, clics[i]);
                    vue.afficher(service.consulter(session.jeton()));
                    if (m.selection().places().charAt(2) != attendus.charAt(i))
                        throw new AssertionError("État incorrect après " + clics[i]);
                }
            } catch (Exception e) { throw new AssertionError(e); }
        });
    }

    public static void tester(Path sortie) throws Exception {
        if (sortie != null) Files.createDirectories(sortie);
        SwingUtilities.invokeAndWait(() -> {
            Instant date = Instant.now();
            Tableau t = new Tableau(List.of(
                    new Parking("P01", "Casa Voyageurs", "XXLLXLXXLRXLXLLXXLXXLLXL", true, date),
                    new Parking("P02", "Marina de Casablanca", "XXLXXXXXXXLLXXXXXXXX", true, date),
                    new Parking("P03", "Parc de la Ligue arabe", "LXLLXLLXLLLXXLLLLXLLXLLLLLXLXLLL", true, date)),
                    List.of(new Reservation(1, "P01", 10, "sara", date, Statut.ACTIVE)),
                    List.of(new Evenement(date, "P01", "RESERVATION", 10, "sara", 1, "Place réservée"),
                            new Evenement(date, "P02", "ALERTE", 0, "", 0, "Occupation au moins égale à 80 %"),
                            new Evenement(date, "P02", "ENTREE", 1, "", 0, "Capteur")), 80);
            examiner(t, sortie);
        });
    }

    private static final class CommandesTest implements Vue.Commandes {
        private int seuil;
        private boolean export, quitte;
        public void agir(Action a, String site, int place, long ref) {
            if (a != Action.ANNULER || !site.equals("P01") || place != 10 || ref != 1)
                throw new AssertionError("Réservation incorrecte");
        }
        public void seuil(int n) { seuil = n; }
        public void exporter() { export = true; }
        public void quitter() { quitte = true; }
    }

    private static void examiner(Tableau t, Path sortie) {
        Modele m = new Modele(new Session("test", "admin", Role.ADMIN));
        CommandesTest commandes = new CommandesTest();
        Vue vue = new Vue(m, commandes);
        // Installe les en-têtes des JTable sans fenêtre native ni coordonnées d’écran.
        JPanel racine = new JPanel();
        racine.setVisible(false);
        racine.add(vue);
        racine.addNotify();
        vue.setSize(1058, 759);
        vue.afficher(t);
        if (m.filtrer("marina", 1).size() != 1 || m.filtrer("P03", 3).size() != 0
                || m.filtrer("p0", 0).size() != 3 || m.filtrer("P-02", 4).size() != 1)
            throw new AssertionError("Recherche ou compte incorrect");
        capturer(vue, sortie, "tableau");
        cliquer(vue, "Inspecter P-02");
        if (!m.site.equals("P02")) throw new AssertionError("Mauvais site en alerte");
        cliquer(vue, "Retour");
        cliquer(vue, "Parkings");
        vue.setSize(1059, 753);
        capturer(vue, sortie, "parkings");
        JTextField recherche = visibles(vue, JTextField.class).findFirst().orElseThrow();
        recherche.setText("inconnu");
        if (rechercher(vue, "Voir détail") != null) throw new AssertionError("Résultats de recherche obsolètes");
        recherche.setText("Casa");
        JComboBox<?> filtre = visibles(vue, JComboBox.class).findFirst().orElseThrow();
        filtre.setSelectedItem("Presque plein");
        cliquer(vue, "Voir détail");
        if (!"P02".equals(m.site)) throw new AssertionError("Filtre de disponibilité ignoré");
        cliquer(vue, "Retour");
        if (!"Casa".equals(recherche.getText()) || !"Presque plein".equals(filtre.getSelectedItem()))
            throw new AssertionError("Filtres perdus au retour");
        filtre.setSelectedIndex(0);
        recherche.setText("");
        cliquer(vue, "Voir détail");
        if (m.selection().libres() != 11) throw new AssertionError("Mauvais parking");
        vue.setSize(1058, 751);
        capturer(vue, sortie, "detail");
        vue.setSize(1058, 753);
        cliquer(vue, "A-04");
        vue.afficher(t);
        if (rechercher(vue, "Réserver") == null) throw new AssertionError("Choix perdu après actualisation");
        capturer(vue, sortie, "vue0");
        visibles(vue, JComboBox.class).findFirst().orElseThrow().setSelectedIndex(2);
        if (!"P03".equals(m.site) || m.place != 0 || rechercher(vue, "A-32") == null)
            throw new AssertionError("Plan incorrect après changement de parking");
        cliquer(vue, "Réservations");
        capturer(vue, sortie, "vue1");
        cliquer(vue, "Historique");
        capturer(vue, sortie, "vue2");
        cliquer(vue, "Tout exporter en CSV");
        cliquer(vue, "Statistiques");
        capturer(vue, sortie, "statistiques");
        cliquer(vue, "Administration");
        capturer(vue, sortie, "administration");
        visibles(vue, JSpinner.class).findFirst().orElseThrow().setValue(85);
        vue.afficher(t);
        cliquer(vue, "Appliquer");
        if (commandes.seuil != 85 || !commandes.export) throw new AssertionError("Seuil ou export ignoré");
        casLimites(vue, t);
        cliquer(vue, "Déconnexion");
        if (!commandes.quitte) throw new AssertionError("Déconnexion ignorée");
        racine.removeNotify();
        Connexion login = new Connexion((a,b) -> {});
        login.addNotify();
        login.setSize(1058, 753);
        capturer(login, sortie, "connexion");
        login.removeNotify();
    }

    private static void casLimites(Vue vue, Tableau t) {
        vue.setSize(960, 660);
        Parking p = t.parkings().get(0);
        Parking inactif = new Parking(p.id(), "Gare du centre — Avenue de la Liberté, Casablanca",
                p.places(), false, p.dernierMessage());
        Tableau panne = new Tableau(List.of(inactif), t.reservations(),
                Collections.nCopies(200, t.evenements().get(0)), 80);
        vue.afficher(panne);
        cliquer(vue, "Parkings");
        disposer(vue);
        if (rechercher(vue, "Voir détail").getWidth() == 0)
            throw new AssertionError("Adresse longue, bouton de détail inaccessible");
        cliquer(vue, "Tableau de bord");
        cliquer(vue, "Inspecter P-01");
        if (rechercher(vue, "A-01") != null) throw new AssertionError("Plan actif sans agent");
        cliquer(vue, "Réservations");
        JTable reservations = visibles(vue, JTable.class).findFirst().orElseThrow();
        reservations.setRowSelectionInterval(0, 0);
        if (rechercher(vue, "Confirmer l’entrée") != null) throw new AssertionError("Entrée sans agent");
        cliquer(vue, "Annuler");
        cliquer(vue, "Historique");
        disposer(vue);
        JTable historique = visibles(vue, JTable.class).findFirst().orElseThrow();
        int hauteur = historique.getParent().getHeight();
        if (historique.getRowCount() != 200 || hauteur < 8 * historique.getRowHeight()
                || hauteur >= historique.getHeight()) throw new AssertionError("Historique non défilable");
        vue.indisponible();
        if (visibles(vue, JLabel.class).noneMatch(l -> "Hors connexion".equals(l.getText())))
            throw new AssertionError("Panne du serveur non signalée");
        vue.afficher(t);
        if (visibles(vue, JLabel.class).noneMatch(l -> "Supervision active".equals(l.getText())))
            throw new AssertionError("Retour du serveur non signalé");
    }

    static void capturer(JComponent vue, Path sortie, String nom) {
        disposer(vue);
        BufferedImage image = new BufferedImage(vue.getWidth(), vue.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        vue.printAll(g);
        g.dispose();
        if (sortie != null) {
            try { ImageIO.write(image, "png", sortie.resolve(nom + ".png").toFile()); }
            catch (java.io.IOException e) { throw new RuntimeException(e); }
        }
    }
}
