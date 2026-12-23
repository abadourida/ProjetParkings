package parking.client;

import parking.commun.Donnees.*;
import javax.swing.*;
import java.awt.*;
import java.time.Instant;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import static java.awt.BorderLayout.*;
import static parking.client.Style.*;
import static parking.client.Modele.*;

@SuppressWarnings("serial")
final class TableauDeBord extends JPanel {
    private final Consumer<String> ouvrir;
    private final JPanel grille = panneau(new GridLayout(0, 2, 17, 17), null);
    private final List<Fiche> fiches = new ArrayList<>();
    private final Carte alerte = new Carte(new BorderLayout(11, 0), 10, 15);
    private final JLabel sujet = texte("", 12, OCRE, true);
    private final JLabel explication = texte("", 11, OCRE, false);
    private final JButton inspecter = new Bouton("", ORANGE, BLANC, null);
    private final JLabel message = etiquette("Chargement des parkings…");
    private String cible;

    TableauDeBord(Consumer<String> ouvrir) {
        super(new BorderLayout(0, 17));
        setOpaque(false);
        this.ouvrir = ouvrir;
        alerte.setBackground(SABLE);
        alerte.contour = new Color(0xe87c42);
        alerte.setPreferredSize(new Dimension(100, 56));
        JLabel icone = new JLabel(Icone.ALERTE);
        icone.setForeground(OCRE);
        alerte.add(icone, BorderLayout.WEST);
        JPanel texte = panneau(new GridLayout(2, 1), null);
        texte.add(sujet);
        texte.add(explication);
        alerte.add(texte);
        inspecter.addActionListener(e -> ouvrir.accept(cible));
        JPanel action = panneau(new GridBagLayout(), null);
        action.add(inspecter);
        alerte.add(action, BorderLayout.EAST);
        alerte.setVisible(false);
        add(alerte, BorderLayout.NORTH);
        add(grille, CENTER);
        add(message, BorderLayout.SOUTH);
    }

    void afficher(Tableau tableau) {
        List<Parking> sites = tableau.parkings();
        // Garder les boutons (et le focus clavier) entre deux relevés successifs.
        if (sites.size() != fiches.size()) {
            grille.removeAll();
            fiches.clear();
            for (Parking p : sites) {
                Fiche fiche = new Fiche();
                fiches.add(fiche);
                grille.add(fiche);
            }
        }
        for (int i = 0; i < sites.size(); i++) fiches.get(i).afficher(sites.get(i), tableau.seuil());
        message.setText("Aucun parking configuré.");
        message.setVisible(sites.isEmpty());
        afficherAlerte(tableau);
        revalidate();
        repaint();
    }

    private void afficherAlerte(Tableau t) {
        List<Parking> satures = t.parkings().stream().filter(p -> p.alerte(t.seuil()))
                .sorted(Comparator.comparingInt(Parking::libres)).toList();
        List<Parking> absents = t.parkings().stream().filter(p -> !p.actif()).toList();
        Optional<Evenement> anomalie = t.evenements().stream().filter(e -> e.type().equals("ANOMALIE")
                && e.date().isAfter(Instant.now().minusSeconds(20))).findFirst();
        if (satures.isEmpty() && absents.isEmpty() && anomalie.isEmpty()) {
            alerte.setVisible(false);
            return;
        }
        if (anomalie.isPresent()) {
            Evenement e = anomalie.get();
            cible = e.site();
            sujet.setText("Anomalie signalée par le parking " + identifiant(cible));
            explication.setText(e.detail() + " à " + HEURE.format(e.date()) + ".");
        } else if (!satures.isEmpty()) {
            Parking premier = satures.get(0);
            cible = premier.id();
            int n = satures.size();
            sujet.setText("Alerte de saturation : " + (n > 1 ? n + " parcs nécessitent" : "1 parc nécessite")
                    + " une attention immédiate");
            String detail = "Le parking " + description(premier, t.seuil());
            if (n == 2) detail += " et le parking " + description(satures.get(1), t.seuil());
            if (n > 2) detail += ". " + (n - 1) + " autres parcs sont en alerte";
            explication.setText(detail + ".");
        } else {
            cible = absents.get(0).id();
            sujet.setText(absents.size() == 1 ? "Un parking est inactif" : absents.size() + " parkings sont inactifs");
            explication.setText("Les réservations sont suspendues sur les sites sans communication.");
        }
        explication.setToolTipText(explication.getText());
        inspecter.setText("Inspecter " + identifiant(cible));
        alerte.setVisible(true);
    }

    private static String description(Parking p, int seuil) {
        String id = identifiant(p.id());
        if (p.libres() == 0) return id + " est complet";
        return id + " atteint " + pourcent(p.taux()) + " d’occupation (seuil de " + seuil + " %)";
    }

    private final class Fiche extends Bouton {
        private final JLabel id = code("");
        private final JLabel nomSite = texte("", 17, ENCRE, true);
        private final JLabel lieu = etiquette("");
        private final JLabel etat = pastille("", MENTHE, VERT_FONCE);
        private final JLabel total = texte("", 16, ENCRE, false);
        private final JLabel occupees = texte("", 16, ENCRE, false);
        private final JLabel libres = texte("", 16, VERT, true);
        private final JLabel legende = etiquette("");
        private final JLabel taux = texte("", 11, ENCRE, true);
        private final Barre barre = new Barre();
        private String site;

        Fiche() {
            super("", BLANC, ENCRE, LIGNE);
            rayon = 9;
            setPreferredSize(new Dimension(340, 195));
            setLayout(new BorderLayout(0, 13));
            setBorder(marge(17, 18));
            addActionListener(e -> ouvrir.accept(site));

            JPanel haut = panneau(new BorderLayout(6, 0), null);
            haut.add(id);
            haut.add(etat, BorderLayout.EAST);
            JPanel infos = panneau(new BorderLayout(0, 1), null);
            infos.add(haut, BorderLayout.NORTH);
            infos.add(nomSite);
            infos.add(lieu, BorderLayout.SOUTH);
            lieu.setIcon(Icone.LIEU);
            add(infos, BorderLayout.NORTH);

            Carte chiffres = new Carte(new GridLayout(1, 3, 5, 0), 7, 10);
            chiffres.contour = null;
            chiffres.rayon = 6;
            chiffres.setBackground(PALE);
            chiffres.add(valeur("Total", total));
            chiffres.add(valeur("Occupées", occupees));
            chiffres.add(valeur("Disponibles", libres));
            add(chiffres);

            JPanel bas = panneau(new BorderLayout(0, 7), null);
            JPanel mesure = panneau(new BorderLayout(), null);
            mesure.add(legende);
            mesure.add(taux, BorderLayout.EAST);
            bas.add(mesure, BorderLayout.NORTH);
            bas.add(barre);
            add(bas, BorderLayout.SOUTH);
        }

        private JPanel valeur(String nom, JLabel nombre) {
            JPanel colonne = panneau(new BorderLayout(), null);
            colonne.add(texte(nom, 11, GRIS, true), BorderLayout.NORTH);
            colonne.add(nombre);
            return colonne;
        }

        void afficher(Parking p, int seuil) {
            site = p.id();
            Etat statut = Etat.de(p, seuil);
            statut.afficher(etat);
            id.setText(identifiant(site));
            nomSite.setText(nom(p));
            String localite = localisation(p);
            if (localite.equals(p.lieu())) {
                lieu.setIcon(Icone.HORLOGE);
                lieu.setText(p.dernierMessage() == null ? "En attente du premier relevé"
                        : "Dernier relevé à " + HEURE.format(p.dernierMessage()));
            } else {
                lieu.setIcon(Icone.LIEU);
                lieu.setText(localite);
            }
            total.setText(Integer.toString(p.total()));
            occupees.setText(p.actif() ? Integer.toString(p.occupees()) : "—");
            libres.setText(p.actif() ? Integer.toString(p.libres()) : "—");
            libres.setForeground(statut.accent);
            legende.setText(p.actif() ? "Taux d’occupation" : "Agent indisponible");
            taux.setText(p.actif() ? pourcent(p.taux()) : "—");
            barre.afficher(p.actif() ? p.taux() : 0, statut.accent);
            String resume = nom(p) + " · " + statut.libelle + (p.actif()
                    ? " · " + p.libres() + " libres, " + p.reservees() + " réservées" : "");
            getAccessibleContext().setAccessibleName("Voir le détail de " + resume);
            setToolTipText(resume);
        }
    }
}
