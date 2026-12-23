package parking.client;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

final class Style {
    static final Color FOND = new Color(0xf2f5fa), NUIT = new Color(0x132646), GRIS = new Color(0x546683),
            LIGNE = new Color(0xdde4ee), BLEU = new Color(0x2754c5), VERT = new Color(0x007660),
            MENTHE = new Color(0xd9f5eb), OR = new Color(0x9b5400), SABLE = new Color(0xffedcb),
            ROUGE = new Color(0xac3240), ROSE = new Color(0xffe7e8), BLANC = Color.WHITE;

    static Font police(int taille, boolean gras) {
        return new Font("SansSerif", gras ? Font.BOLD : Font.PLAIN, taille);
    }

    static JLabel texte(String valeur, int taille, Color couleur, boolean gras) {
        JLabel t = new JLabel(valeur);
        t.setFont(police(taille, gras));
        t.setForeground(couleur);
        return t;
    }

    static JPanel panneau(LayoutManager disposition, Color fond) {
        JPanel p = new JPanel(disposition);
        p.setOpaque(fond != null);
        p.setBackground(fond);
        return p;
    }

    static JPanel ligne(int distance, Component... elements) {
        JPanel p = panneau(new FlowLayout(FlowLayout.LEFT, distance, 0), null);
        for (Component e : elements) p.add(e);
        return p;
    }

    static Border marge(int y, int x) { return new EmptyBorder(y, x, y, x); }

    static Border cadre(int y, int x) {
        return new CompoundBorder(new LineBorder(LIGNE), marge(y, x));
    }

    static JButton bouton(String titre, Color fond, Color couleur) {
        JButton b = new JButton(titre) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D dessin = (Graphics2D) g.create();
                dessin.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = getBackground();
                dessin.setColor(getModel().isRollover() && isEnabled() ? base.darker() : base);
                dessin.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                dessin.dispose();
                super.paintComponent(g);
            }
        };
        b.setBackground(fond);
        b.setForeground(couleur);
        b.setFont(police(13, true));
        b.setBorder(marge(9, 14));
        b.setContentAreaFilled(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JLabel logo() {
        JLabel l = texte("P", 24, NUIT, true);
        l.setOpaque(true);
        l.setBackground(new Color(0x64e0c3));
        l.setHorizontalAlignment(SwingConstants.CENTER);
        l.setPreferredSize(new Dimension(36, 36));
        return l;
    }

    @SuppressWarnings("serial")
    static class Barre extends JComponent {
        final double taux;
        final Color couleur;
        Barre(double taux, Color couleur) {
            this.taux = taux;
            this.couleur = couleur;
            setPreferredSize(new Dimension(50, 6));
        }
        @Override protected void paintComponent(Graphics g) {
            g.setColor(LIGNE);
            g.fillRoundRect(0, 0, getWidth(), 6, 6, 6);
            g.setColor(couleur);
            g.fillRoundRect(0, 0, (int) (getWidth() * taux / 100), 6, 6, 6);
        }
    }
}
