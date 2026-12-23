package parking.client;

import parking.commun.Donnees.Parking;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import static java.awt.BorderLayout.*;
import static parking.client.Style.*;
import static parking.client.Modele.*;

@SuppressWarnings("serial")
final class PlanParking extends JPanel {
    private final Modele modele;
    private final JLabel id = code("");
    private final JLabel titre = texte("", 16, ENCRE, true);
    private final JLabel etat = pastille("", MENTHE, VERT_FONCE);
    private final JLabel lieu = etiquette("");
    private final JPanel legende = panneau(new GridBagLayout(), null);
    private final JLabel nomPlan = texte("", 13, ENCRE, true);
    private final JLabel instruction = etiquette("Cliquez sur une place pour consulter son état.");
    private final JLabel horsLigne = texte("Réservations suspendues jusqu’au retour de l’agent.", 12, GRIS, true);
    private final JPanel grille = panneau(new GridLayout(0, 6, 9, 9), null);
    private final ActionsPlace actions;
    private final JScrollPane defilement;
    private String siteAffiche;

    PlanParking(Modele modele, Vue.Commandes commandes) {
        super(new BorderLayout());
        setOpaque(false);
        this.modele = modele;
        actions = new ActionsPlace(modele, commandes);
        JPanel contenu = panneau(new BorderLayout(0, 17), null);

        Carte resume = new Carte(new BorderLayout(8, 0), 14, 15);
        resume.setPreferredSize(new Dimension(100, 67));
        JPanel infos = panneau(new BorderLayout(0, 3), null);
        Box identification = Box.createHorizontalBox();
        identification.add(id);
        identification.add(Box.createHorizontalStrut(9));
        titre.setMinimumSize(new Dimension(0, 20));
        identification.add(titre);
        identification.add(Box.createHorizontalStrut(9));
        identification.add(etat);
        infos.add(identification, NORTH);
        infos.add(lieu);
        resume.add(infos);
        legende.add(ligne(11, pastille("Libre", MENTHE, VERT_FONCE),
                pastille("Occupée", ROSE, CARMIN), pastille("Réservée", BLEU_CLAIR, BLEU_FONCE)));
        resume.add(legende, EAST);
        contenu.add(resume, NORTH);

        Carte zone = new Carte(new BorderLayout(0, 13), 18, 18);
        JPanel haut = panneau(new BorderLayout(6, 0), null);
        haut.add(nomPlan);
        haut.add(instruction, EAST);
        zone.add(haut, NORTH);
        zone.add(grille);
        zone.add(horsLigne, SOUTH);
        contenu.add(zone);
        defilement = page(contenu);
        add(defilement);
        JPanel pied = panneau(new BorderLayout(), null);
        pied.setBorder(BorderFactory.createEmptyBorder(0, 18, 18, 18));
        pied.add(actions);
        add(pied, SOUTH);
    }

    void afficher() {
        Parking p = modele.selection();
        if (p == null) return;
        id.setText(identifiant(p.id()));
        titre.setText(nom(p));
        titre.setToolTipText(titre.getText());
        Etat.de(p, modele.tableau.seuil()).afficher(etat);
        String dernier = p.dernierMessage() == null ? "En attente du premier relevé"
                : "Dernier relevé à " + HEURE.format(p.dernierMessage());
        String position = localisation(p);
        lieu.setText(position.equals(p.lieu()) ? dernier : position + "  ·  " + dernier);
        lieu.setToolTipText(lieu.getText());
        nomPlan.setText(p.actif() ? "Plan des places (Zone A — " + p.total()
                + (p.total() == 1 ? " emplacement)" : " emplacements)") : "Parking inactif");
        instruction.setVisible(p.actif());
        legende.setVisible(p.actif());
        horsLigne.setVisible(!p.actif());
        grille.setVisible(p.actif());
        if (!p.id().equals(siteAffiche) || p.total() != grille.getComponentCount()) {
            siteAffiche = p.id();
            grille.removeAll();
            for (int i = 1; i <= p.total(); i++) grille.add(new Place(i));
            defilement.getVerticalScrollBar().setValue(0);
        }
        if (!p.actif() || modele.place > p.total()) modele.place = 0;
        if (p.actif()) {
            for (int i = 0; i < p.total(); i++)
                ((Place) grille.getComponent(i)).actualiser(p.places().charAt(i), modele.place == i + 1);
        }
        actions.afficher(p, modele.place, modele.reservation());
        revalidate();
        repaint();
    }

    private final class Place extends JButton {
        private final int numero;
        private char code;
        private boolean selection;
        private Color bord;
        private String statut;
        private Icone icone;

        Place(int n) {
            super(Modele.numero(n));
            numero = n;
            setPreferredSize(new Dimension(75, 50));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setContentAreaFilled(false);
            setOpaque(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) {
                    scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight()));
                }
            });
            addActionListener(e -> {
                modele.place = modele.place == numero ? 0 : numero;
                afficher();
            });
        }

        void actualiser(char valeur, boolean choisie) {
            if (valeur == code && selection == choisie) return;
            code = valeur;
            selection = choisie;
            boolean libre = code == 'L', reservee = code == 'R';
            setBackground(libre ? MENTHE : reservee ? BLEU_CLAIR : ROSE);
            setForeground(libre ? VERT_FONCE : reservee ? BLEU_FONCE : CARMIN);
            bord = libre ? new Color(0x40ad69) : reservee ? BLEU : new Color(0xe34646);
            icone = libre ? Icone.LIBRE : reservee ? Icone.MARQUE : Icone.VOITURE;
            statut = libre ? "Libre" : reservee ? "Réservée" : "Occupée";
            String indication = "Place " + getText() + " · " + ActionsPlace.etatPlace(code);
            setToolTipText(indication);
            getAccessibleContext().setAccessibleName(indication + (selection ? " sélectionnée" : ""));
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D d = dessin(g);
            int w = getWidth(), h = getHeight();
            boolean focus = isFocusOwner() || selection;
            arrondi(d, w, h, 6, getBackground(), focus ? BLEU : bord);
            if (focus || getModel().isRollover()) {
                d.setColor(focus ? BLEU : bord);
                d.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
                if (selection) d.drawRoundRect(2, 2, w - 5, h - 5, 9, 9);
            }
            d.setColor(getForeground());
            d.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            d.drawString(getText(), 10, 20);
            icone.paintIcon(this, d, w - 22, 9);
            d.setFont(police(11, true));
            d.drawString(statut, 10, h - 12);
            d.dispose();
        }
    }
}
