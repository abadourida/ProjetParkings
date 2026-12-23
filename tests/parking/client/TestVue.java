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
import java.util.List;

public final class TestVue {
    private static void disposer(Container c) {
        c.doLayout();
        for (Component e : c.getComponents()) if (e instanceof Container fils) disposer(fils);
    }

    private static JButton rechercher(Container parent, String texte) {
        for (Component enfant : parent.getComponents()) {
            if (!enfant.isVisible()) continue;
            if (enfant instanceof JButton b && texte.equals(b.getText())) return b;
            if (enfant instanceof Container panneau) {
                JButton bouton = rechercher(panneau, texte);
                if (bouton != null) return bouton;
            }
        }
        return null;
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
                String[] clics = {"03", "Réserver", "Annuler", "Réserver", "Confirmer l’entrée", "Libérer"};
                String attendus = "LRLRCL";
                for (int i = 0; i < clics.length; i++) {
                    JButton bouton = rechercher(vue, clics[i]);
                    if (bouton == null || !bouton.isEnabled()) throw new AssertionError("Bouton absent " + clics[i]);
                    bouton.doClick(0);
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
            Modele m = new Modele(new Session("test", "admin", Role.ADMIN));
            Tableau t = new Tableau(List.of(
                    new Parking("P01", "Casa Voyageurs", "XXLLXLXXLRXLXLLXXLXXLLXL", true, date),
                    new Parking("P02", "Marina de Casablanca", "XXLXXXXXXXLLXXXXXXXX", true, date),
                    new Parking("P03", "Parc de la Ligue arabe", "LXLLXLLXLLLXXLLLLXLLXLLLLLXLXLLL", true, date)),
                    List.of(new Reservation(1, "P01", 10, "sara", date, Statut.ACTIVE)),
                    List.of(new Evenement(date, "P01", "RESERVATION", 10, "sara", 1, "Place réservée"),
                            new Evenement(date, "P02", "ALERTE", 0, "", 0, "Occupation au moins égale à 80 %"),
                            new Evenement(date, "P02", "ENTREE", 1, "", 0, "Capteur")), 80);
            m.site = "P01";
            m.place = 4;
            Vue vue = new Vue(m, new Vue.Commandes() {
                public void agir(Action a, String site, int place, long ref) {}
                public void seuil(int n) {}
                public void exporter() {}
                public void quitter() {}
            });
            vue.addNotify();
            vue.setSize(1150, 760);
            vue.afficher(t);
            if (m.filtrer("marina", 1).size() != 1 || m.filtrer("P03", 3).size() != 0
                    || m.filtrer("p0", 0).size() != 3 || m.selection().libres() != 11)
                throw new AssertionError("Recherche ou compte incorrect");
            for (int i = 0; i < 3; i++) {
                vue.afficherPage(i);
                disposer(vue);
                BufferedImage image = new BufferedImage(vue.getWidth(), vue.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                vue.printAll(g);
                g.dispose();
                if (sortie != null) {
                    try { ImageIO.write(image, "png", sortie.resolve("vue" + i + ".png").toFile()); }
                    catch (java.io.IOException e) { throw new RuntimeException(e); }
                }
            }
            vue.removeNotify();
        });
    }
}
