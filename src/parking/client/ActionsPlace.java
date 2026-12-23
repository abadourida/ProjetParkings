package parking.client;

import parking.commun.Donnees.*;
import parking.commun.Donnees.Action;
import javax.swing.*;
import java.awt.*;
import static java.awt.BorderLayout.*;
import static parking.client.Style.*;
import static parking.client.Modele.*;
import static parking.commun.Donnees.Statut.*;

/** Les actions utilisent la référence affichée, même si le serveur évolue entre deux relevés. */
@SuppressWarnings("serial")
final class ActionsPlace extends Carte {
    private final Modele modele;
    private final Vue.Commandes commandes;
    private final JLabel titre = texte("", 13, ENCRE, true);
    private final JLabel detail = etiquette("");
    private final JPanel boutons = ligne(7);
    private Selection courante;
    private record Selection(String site, int place, boolean actif, char code, Reservation reservation) {}

    ActionsPlace(Modele modele, Vue.Commandes commandes) {
        super(new BorderLayout(12, 0), 12, 16);
        this.modele = modele;
        this.commandes = commandes;
        add(pile(3, titre, detail));
        add(boutons, EAST);
        setVisible(false);
    }

    void masquer() {
        courante = null;
        setVisible(false);
    }

    void afficher(Parking p, int place, Reservation r) {
        if (p == null || place <= 0 || place > p.total()) {
            masquer();
            return;
        }
        char code = p.places().charAt(place - 1);
        Selection selection = new Selection(p.id(), place, p.actif(), code, r);
        if (selection.equals(courante)) return;
        courante = selection;
        String libelle = "Place " + numero(place) + "  ·  " + identifiant(p.id());
        titre.setText(libelle);
        detail.setText(r == null ? etatPlace(code)
                : "Réservation n° " + r.reference() + "  ·  " + r.nom() + "  ·  " + statut(r));
        boutons.removeAll();
        if (r == null && p.actif() && code == 'L')
            ajouter("Réserver", Action.RESERVER, selection);
        if (r != null && r.statut() == ACTIVE) {
            ajouter("Annuler", Action.ANNULER, selection);
            if (p.actif()) ajouter("Confirmer l’entrée", Action.OCCUPER, selection);
        }
        if (p.actif() && ((r != null && r.statut() == EN_COURS)
                || (r == null && modele.session.admin() && code == 'X')))
            ajouter("Libérer", Action.LIBERER, selection);
        if (!p.actif() && r != null && r.ouverte()) detail.setText(detail.getText() + "  ·  Agent inactif");
        setVisible(true);
        revalidate();
        repaint();
    }

    private void ajouter(String nom, Action action, Selection selection) {
        Bouton bouton = action == Action.ANNULER ? new Bouton(nom, BLANC, CARMIN, ROUGE) : principal(nom);
        bouton.setBorder(marge(9, 14));
        bouton.addActionListener(e -> {
            for (Component enfant : boutons.getComponents()) enfant.setEnabled(false);
            courante = null;
            long ref = selection.reservation == null ? 0 : selection.reservation.reference();
            commandes.agir(action, selection.site, selection.place, ref);
        });
        boutons.add(bouton);
    }

    static String statut(Reservation r) {
        return switch (r.statut()) {
            case ACTIVE -> "Réservée";
            case EN_COURS -> "En cours";
            case ANNULEE -> "Annulée";
            case TERMINEE -> "Terminée";
        };
    }

    static String etatPlace(char code) {
        return switch (code) {
            case 'L' -> "Libre";
            case 'R' -> "Réservée";
            case 'C' -> "Occupée sur réservation";
            default -> "Occupée";
        };
    }
}
