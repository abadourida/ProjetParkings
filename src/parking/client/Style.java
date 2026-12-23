package parking.client;

import parking.commun.Donnees.Parking;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import static java.awt.BorderLayout.*;

/** Couleurs, typographie et composants partagés par les vues de ParkSmart. */
final class Style {
    private Style() {}

    static final Color FOND = new Color(0xf3f4f8), BLANC = Color.WHITE, ENCRE = new Color(0x202128),
            GRIS = new Color(0x464b62), LIGNE = new Color(0xd1d4e8), PISTE = new Color(0xe7e6f3),
            PALE = new Color(0xf3f2fe), BLEU = new Color(0x003aaf), BLEU_FONCE = new Color(0x092765),
            BLEU_CLAIR = new Color(0xdbe0ff), VERT = new Color(0x1c7f3f), VERT_FONCE = new Color(0x10572a),
            MENTHE = new Color(0xdbfce6), ORANGE = new Color(0xc14314), OCRE = new Color(0x8c310c),
            SABLE = new Color(0xffecd4), ROUGE = new Color(0xb92020), CARMIN = new Color(0x971111),
            ROSE = new Color(0xffd9d5);
    static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm").withZone(ZoneId.systemDefault());
    private static final String FAMILLE = famille();

    private static String famille() {
        for (String nom : new String[]{"Lato", "Segoe UI", "Helvetica Neue", "SansSerif"})
            if (new Font(nom, Font.PLAIN, 12).getFamily().equalsIgnoreCase(nom)) return nom;
        return Font.SANS_SERIF;
    }

    static Font police(int taille, boolean gras) {
        if (gras && taille >= 16 && FAMILLE.equals("Lato")) return new Font("Lato Semibold", Font.PLAIN, taille);
        return new Font(FAMILLE, gras ? Font.BOLD : Font.PLAIN, taille);
    }

    static JLabel texte(String valeur, int taille, Color couleur, boolean gras) {
        JLabel t = new JLabel(valeur);
        t.setFont(police(taille, gras));
        t.setForeground(couleur);
        return t;
    }

    static JLabel titre(String valeur) { return texte(valeur, 16, ENCRE, true); }
    static JLabel etiquette(String valeur) { return texte(valeur, 11, GRIS, false); }

    static JLabel code(String valeur) {
        JLabel label = texte(valeur, 11, BLEU, false);
        label.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        return label;
    }

    static String pourcent(double taux) {
        return String.format(Locale.FRANCE, taux == Math.rint(taux) ? "%.0f %%" : "%.1f %%", taux);
    }

    static JPanel panneau(LayoutManager disposition, Color fond) {
        JPanel p = new JPanel(disposition);
        p.setOpaque(fond != null);
        p.setBackground(fond);
        return p;
    }

    // Les extrémités de la ligne restent alignées sur le bord du conteneur.
    static JPanel ligne(int distance, Component... elements) {
        JPanel p = panneau(new FlowLayout(FlowLayout.LEFT, distance, 0), null);
        p.setBorder(marge(0, -distance));
        for (Component e : elements) p.add(e);
        return p;
    }

    static JPanel pile(int distance, Component... elements) {
        JPanel p = panneau(null, null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (Component e : elements) {
            if (p.getComponentCount() > 0) p.add(Box.createVerticalStrut(distance));
            if (e instanceof JComponent j) j.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(e);
        }
        return p;
    }

    static Border marge(int y, int x) { return new EmptyBorder(y, x, y, x); }
    static Border separateur(int haut, int bas, int droite) {
        return new MatteBorder(haut, 0, bas, droite, LIGNE);
    }

    static Graphics2D dessin(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    static void arrondi(Graphics2D g, int largeur, int hauteur, int rayon, Color fond, Color contour) {
        int d = rayon * 2;
        g.setColor(fond);
        g.fillRoundRect(0, 0, largeur, hauteur, d, d);
        if (contour != null) {
            g.setColor(contour);
            g.drawRoundRect(0, 0, largeur - 1, hauteur - 1, d, d);
        }
    }

    @SuppressWarnings("serial")
    static class Carte extends JPanel {
        Color contour = LIGNE;
        int rayon = 9;
        Carte(LayoutManager disposition, int y, int x) {
            super(disposition);
            setBorder(marge(y, x));
            setBackground(BLANC);
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D d = dessin(g);
            arrondi(d, getWidth(), getHeight(), rayon, getBackground(), contour);
            d.dispose();
        }
    }

    @SuppressWarnings("serial")
    static class Bouton extends JButton {
        Color contour;
        int rayon = 6;
        Bouton(String titre, Color fond, Color couleur, Color contour) {
            super(titre);
            this.contour = contour;
            setBackground(fond);
            setForeground(couleur);
            setFont(police(11, true));
            setBorder(marge(6, 10));
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D d = dessin(g);
            Color fond = getBackground();
            if (!isEnabled()) fond = PISTE;
            else if (getModel().isPressed()) fond = fond.equals(BLANC) ? BLEU_CLAIR : fond.darker();
            else if (getModel().isRollover() && !fond.equals(BLEU_CLAIR)) fond = fond.equals(BLANC) ? PALE : fond.darker();
            boolean focusClair = isFocusOwner() && BLANC.equals(getForeground());
            arrondi(d, getWidth(), getHeight(), rayon, fond, isFocusOwner() && !focusClair ? BLEU : contour);
            if (focusClair) {
                d.setColor(BLANC);
                d.setStroke(new BasicStroke(2));
                d.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 2 * rayon - 4, 2 * rayon - 4);
            }
            super.paintComponent(d);
            d.dispose();
        }
    }

    static Bouton bouton(String titre) { return new Bouton(titre, BLANC, BLEU, LIGNE); }
    static Bouton principal(String titre) { return new Bouton(titre, BLEU, BLANC, null); }

    static JLabel pastille(String texte, Color fond, Color couleur) {
        JLabel label = new JLabel(texte, Icone.POINT, SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D d = dessin(g);
                arrondi(d, getWidth(), getHeight(), getHeight() / 2, getBackground(), null);
                super.paintComponent(d);
                d.dispose();
            }
        };
        label.setFont(police(11, true));
        label.setForeground(couleur);
        label.setBackground(fond);
        label.setBorder(marge(3, 8));
        label.setIconTextGap(4);
        return label;
    }

    static JLabel logo() {
        JLabel p = new JLabel("P", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D d = dessin(g);
                arrondi(d, getWidth(), getHeight(), 6, BLEU, null);
                super.paintComponent(d);
                d.dispose();
            }
        };
        p.setFont(police(17, true));
        p.setForeground(BLANC);
        p.setPreferredSize(new Dimension(28, 28));
        return p;
    }

    static JPanel marque() {
        return ligne(9, logo(), pile(0, texte("ParkSmart", 13, ENCRE, true),
                texte("Supervision parcs", 11, GRIS, true)));
    }

    static JPanel champ(String nom, JComponent composant) {
        JLabel label = texte(nom, 11, ENCRE, true);
        label.setLabelFor(composant);
        JPanel groupe = panneau(new BorderLayout(0, 5), null);
        groupe.add(label, NORTH);
        groupe.add(composant);
        return groupe;
    }

    static void saisie(JTextField champ) {
        champ.setFont(police(12, false));
        champ.setForeground(ENCRE);
        champ.setCaretColor(BLEU);
        champ.setSelectionColor(BLEU_CLAIR);
        champ.setSelectedTextColor(BLEU_FONCE);
        champ.setBorder(marge(6, 10));
        champ.setOpaque(false);
        contourChamp(champ);
    }

    static void contourChamp(JComponent champ) {
        Border interieur = champ.getBorder();
        champ.setBorder(new CompoundBorder(new AbstractBorder() {
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                Graphics2D d = dessin(g);
                d.setColor(c.isFocusOwner() ? BLEU : LIGNE);
                d.drawRoundRect(x, y, w - 1, h - 1, 10, 10);
                d.dispose();
            }
        }, interieur));
        champ.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { champ.repaint(); }
            @Override public void focusLost(FocusEvent e) { champ.repaint(); }
        });
    }

    static JComboBox<String> choix(int largeur, String... valeurs) {
        JComboBox<String> liste = new JComboBox<>(valeurs);
        liste.setFont(police(11, false));
        liste.setBackground(BLANC);
        liste.setForeground(ENCRE);
        liste.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton bouton = new JButton(Icone.FLECHE);
                bouton.setForeground(GRIS);
                bouton.setContentAreaFilled(false);
                bouton.setBorder(null);
                return bouton;
            }
        });
        liste.setBorder(marge(1, 8));
        contourChamp(liste);
        liste.setPreferredSize(new Dimension(largeur, 30));
        return liste;
    }

    static JScrollPane defilement(JComponent contenu, Color fond) {
        JScrollPane panneau = new JScrollPane(contenu, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        panneau.setBorder(null);
        panneau.setViewportBorder(null);
        panneau.getViewport().setBackground(fond);
        panneau.getVerticalScrollBar().setUnitIncrement(20);
        return panneau;
    }

    /** La largeur suit la fenêtre. Seul le contenu trop haut défile. */
    @SuppressWarnings("serial")
    private static class Corps extends JPanel implements Scrollable {
        Corps(JComponent composant) {
            super(new BorderLayout());
            setBackground(FOND);
            setBorder(marge(18, 18));
            add(composant, NORTH);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int axe, int sens) { return 22; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int axe, int sens) { return r.height - 22; }
    }

    static JScrollPane page(JComponent contenu) { return defilement(new Corps(contenu), FOND); }

    enum Etat {
        DISPONIBLE("Disponible", MENTHE, VERT_FONCE, VERT),
        PRESQUE_PLEIN("Presque plein", SABLE, OCRE, ORANGE),
        COMPLET("Complet", ROSE, CARMIN, ROUGE),
        INACTIF("Inactif", PISTE, GRIS, GRIS);
        final String libelle;
        final Color fond, texte, accent;
        Etat(String libelle, Color fond, Color texte, Color accent) {
            this.libelle = libelle;
            this.fond = fond;
            this.texte = texte;
            this.accent = accent;
        }
        static Etat de(Parking p, int seuil) {
            if (!p.actif()) return INACTIF;
            if (p.libres() == 0) return COMPLET;
            return p.alerte(seuil) ? PRESQUE_PLEIN : DISPONIBLE;
        }
        void afficher(JLabel label) {
            label.setText(libelle);
            label.setBackground(fond);
            label.setForeground(texte);
        }
    }

    @SuppressWarnings("serial")
    static final class Barre extends JComponent {
        private double taux;
        void afficher(double valeur, Color couleur) {
            taux = valeur;
            setForeground(couleur);
            repaint();
        }
        @Override public Dimension getPreferredSize() { return new Dimension(50, 8); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D d = dessin(g);
            d.setColor(PISTE);
            d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            d.setColor(getForeground());
            d.fillRoundRect(0, 0, (int) Math.round(getWidth() * taux / 100), getHeight(), 8, 8);
            d.dispose();
        }
    }
}
