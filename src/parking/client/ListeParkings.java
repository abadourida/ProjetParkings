package parking.client;

import parking.commun.Donnees.Parking;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;
import static java.awt.BorderLayout.*;
import static parking.client.Modele.*;
import static parking.client.Style.*;

/** Recherche et liste. Le filtre et sa sélection survivent à l'ouverture d'une fiche. */
@SuppressWarnings("serial")
final class ListeParkings extends JPanel {
    private final Modele modele;
    private final Consumer<String> ouvrir;
    private final JLabel nombre = etiquette("");
    private final JTextField recherche = new JTextField() {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D d = dessin(g);
            Icone.FILTRE.paintIcon(this, d, 10, (getHeight() - 14) / 2);
            if (getText().isEmpty() && !isFocusOwner()) {
                d.setColor(GRIS);
                d.setFont(police(11, false));
                d.drawString("ID, nom ou adresse…", 31, getHeight() / 2 + 4);
            }
            d.dispose();
        }
    };
    private final JComboBox<String> filtre = choix(166, "Tous les statuts", "Places libres", "Complet", "Inactif",
            "Presque plein", "Disponible");
    private final Carte lignes = new Carte(new GridBagLayout(), 1, 1);
    private List<String> ids = List.of();
    private final java.util.List<Ligne> resultats = new java.util.ArrayList<>();

    ListeParkings(Modele modele, Consumer<String> ouvrir) {
        super(new BorderLayout(0, 17));
        setOpaque(false);
        this.modele = modele;
        this.ouvrir = ouvrir;

        Carte outils = new Carte(new BorderLayout(12, 0), 11, 12);
        recherche.setPreferredSize(new Dimension(236, 30));
        recherche.getAccessibleContext().setAccessibleName("Rechercher un parking");
        saisie(recherche);
        recherche.setBorder(new javax.swing.border.CompoundBorder(recherche.getBorder(), marge(0, 21)));
        outils.add(ligne(12, champ("Rechercher", recherche), champ("Disponibilité", filtre)), WEST);
        JPanel compteur = panneau(new BorderLayout(), null);
        compteur.add(nombre, SOUTH);
        outils.add(compteur, EAST);
        add(outils, NORTH);
        add(lignes, CENTER);
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { afficher(); }
            @Override public void removeUpdate(DocumentEvent e) { afficher(); }
            @Override public void changedUpdate(DocumentEvent e) { afficher(); }
        });
        filtre.addActionListener(e -> afficher());
    }

    void afficher() {
        List<Parking> sites = modele.filtrer(recherche.getText(), filtre.getSelectedIndex());
        nombre.setText(sites.size() == 1 ? "1 parking affiché" : sites.size() + " parkings affichés");
        List<String> courants = sites.stream().map(Parking::id).toList();
        if (!courants.equals(ids) || lignes.getComponentCount() == 0) {
            ids = courants;
            resultats.clear();
            lignes.removeAll();
            Ligne entete = new Ligne(true);
            inserer(entete);
            if (sites.isEmpty()) {
                JLabel vide = etiquette("Aucun parking trouvé. Essayez un autre nom ou un autre statut.");
                vide.setHorizontalAlignment(SwingConstants.CENTER);
                vide.setBorder(marge(24, 10));
                inserer(vide);
            }
            for (Parking site : sites) {
                Ligne ligne = new Ligne(false);
                ligne.voir.addActionListener(e -> ouvrir.accept(site.id()));
                resultats.add(ligne);
                inserer(ligne);
            }
        }
        for (int i = 0; i < sites.size(); i++) resultats.get(i).afficher(sites.get(i));
        revalidate();
        repaint();
    }

    private void inserer(JComponent element) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        lignes.add(element, c);
    }

    /** Deux lignes au plus pour les noms et adresses dans une petite fenêtre. */
    private static JLabel libelle(boolean nom) {
        JLabel label = new JLabel() {
            @Override protected void paintComponent(Graphics g) {
                String texte = getText();
                FontMetrics mesures = g.getFontMetrics();
                int coupure = texte.length();
                while (coupure > 0 && mesures.stringWidth(texte.substring(0, coupure)) > getWidth())
                    coupure = texte.lastIndexOf(' ', coupure - 1);
                if (coupure <= 0 || coupure == texte.length()) {
                    super.paintComponent(g);
                    return;
                }
                int y = getHeight() / 2 - mesures.getDescent();
                g.setColor(getForeground());
                g.drawString(texte.substring(0, coupure), 0, y);
                String fin = BasicGraphicsUtils.getClippedString(this, mesures, texte.substring(coupure + 1), getWidth());
                g.drawString(fin, 0, y + mesures.getHeight());
            }
        };
        label.setFont(police(11, nom));
        label.setForeground(nom ? ENCRE : GRIS);
        return label;
    }

    /** Les deux colonnes de texte se partagent l'espace supplémentaire de la fenêtre. */
    private final class Ligne extends JPanel {
        private final JLabel id = code(""), titre = libelle(true), lieu = libelle(false),
                total = etiquette(""), occupees = etiquette(""), libres = texte("", 11, VERT, true);
        private final JLabel etat = pastille("", MENTHE, VERT_FONCE);
        private final Bouton voir = bouton("Voir détail");
        private final boolean entete;

        Ligne(boolean entete) {
            super(new GridBagLayout());
            this.entete = entete;
            setOpaque(false);
            setBorder(entete ? marge(0, 6) : new javax.swing.border.CompoundBorder(separateur(1, 0, 0), marge(0, 6)));
            setPreferredSize(new Dimension(100, entete ? 30 : 43));
            voir.setBorder(marge(5, 9));
            colonne("ID", id, 50, 0, SwingConstants.LEFT);
            colonne("Nom du parking", titre, 88, 0.95, SwingConstants.LEFT);
            colonne("Localisation", lieu, 94, 1.15, SwingConstants.LEFT);
            colonne("Total", total, 53, 0, SwingConstants.RIGHT);
            colonne("Occupées", occupees, 76, 0, SwingConstants.RIGHT);
            colonne("Disponibles", libres, 88, 0, SwingConstants.RIGHT);
            colonne("Statut", etat, 114, 0, SwingConstants.LEFT);
            colonne("Action", voir, 88, 0, SwingConstants.RIGHT);
        }

        private void colonne(String titre, JComponent valeur, int largeur, double poids, int alignement) {
            JComponent cellule = entete ? texte(titre.toUpperCase(java.util.Locale.FRANCE), 10, GRIS, true) : valeur;
            JPanel enveloppe = panneau(new GridBagLayout(), null);
            enveloppe.setPreferredSize(new Dimension(largeur, 28));
            enveloppe.setMinimumSize(new Dimension(largeur, 28));
            GridBagConstraints interieur = new GridBagConstraints();
            interieur.insets = new Insets(0, 6, 0, 6);
            interieur.anchor = alignement == SwingConstants.LEFT ? GridBagConstraints.WEST : GridBagConstraints.EAST;
            interieur.weightx = 1;
            if (poids > 0) {
                interieur.fill = GridBagConstraints.BOTH;
                interieur.weighty = 1;
            }
            enveloppe.add(cellule, interieur);
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = 0;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = poids;
            add(enveloppe, c);
        }

        @Override protected void paintComponent(Graphics g) {
            if (entete) {
                Graphics2D d = dessin(g);
                arrondi(d, getWidth(), getHeight() + 10, 8, PALE, null);
                d.dispose();
            }
        }

        void afficher(Parking p) {
            Etat statut = Etat.de(p, modele.tableau.seuil());
            id.setText(identifiant(p.id()));
            titre.setText(nom(p));
            lieu.setText(localisation(p));
            for (JLabel element : new JLabel[]{id, titre, lieu}) element.setToolTipText(element.getText());
            total.setText("" + p.total());
            occupees.setText(p.actif() ? "" + p.occupees() : "—");
            libres.setText(p.actif() ? "" + p.libres() : "—");
            libres.setForeground(statut.accent);
            statut.afficher(etat);
            voir.getAccessibleContext().setAccessibleName("Voir le détail de " + nom(p));
        }
    }
}
