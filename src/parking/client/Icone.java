package parking.client;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Pictogrammes vectoriels Swing. Le tracé hérite de la couleur du composant. */
enum Icone implements Icon {
    TABLEAU, PARKING, CALENDRIER, HISTORIQUE, STATS, ADMIN, QUITTER, LIEU, HORLOGE,
    FILTRE, FLECHE, RETOUR, ALERTE, VOITURE, LIBRE, MARQUE, POINT;

    @Override public int getIconWidth() { return this == POINT ? 7 : this == ALERTE ? 18 : 14; }
    @Override public int getIconHeight() { return getIconWidth(); }

    private static void chemin(Graphics2D g, double... points) {
        Path2D trait = new Path2D.Double();
        trait.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) trait.lineTo(points[i], points[i + 1]);
        g.draw(trait);
    }

    @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(getIconWidth() / 16.0, getIconHeight() / 16.0);
        g.setColor(c.getForeground());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (this) {
            case TABLEAU -> {
                g.drawRect(2, 2, 4, 7); g.drawRect(9, 2, 5, 3);
                g.drawRect(2, 12, 4, 2); g.drawRect(9, 8, 5, 6);
            }
            case PARKING -> {
                g.fillRect(4, 1, 3, 14);
                g.setStroke(new BasicStroke(2.7f));
                g.drawRoundRect(6, 2, 6, 6, 6, 6);
            }
            case CALENDRIER -> {
                g.drawRoundRect(2, 3, 12, 11, 2, 2);
                g.drawLine(2, 6, 14, 6); g.drawLine(5, 1, 5, 4); g.drawLine(11, 1, 11, 4);
                chemin(g, 5, 10, 7, 12, 11, 8);
            }
            case HISTORIQUE, HORLOGE -> {
                if (this == HISTORIQUE) {
                    g.drawArc(2, 2, 12, 12, 175, 334);
                    chemin(g, 1, 2, 2, 6, 6, 5);
                } else g.drawOval(2, 2, 12, 12);
                chemin(g, 8, 4, 8, 8, 11, 10);
            }
            case STATS -> {
                g.fillRect(2, 7, 3, 7); g.fillRect(7, 2, 3, 12); g.fillRect(12, 9, 3, 5);
            }
            case ADMIN -> {
                Path2D bouclier = new Path2D.Double();
                bouclier.moveTo(8, 15);
                bouclier.curveTo(2, 12, 2, 9, 2, 3.5);
                bouclier.lineTo(8, 1);
                bouclier.lineTo(14, 3.5);
                bouclier.curveTo(14, 9, 14, 12, 8, 15);
                g.draw(bouclier);
                chemin(g, 5.5, 7.5, 7.5, 9.5, 11, 6);
            }
            case QUITTER -> {
                chemin(g, 7, 2, 2, 2, 2, 14, 7, 14);
                chemin(g, 10, 5, 13, 8, 10, 11); g.drawLine(6, 8, 13, 8);
            }
            case LIEU -> {
                Path2D epingle = new Path2D.Double();
                epingle.moveTo(8, 15);
                epingle.curveTo(-9, -3, 25, -3, 8, 15);
                g.draw(epingle); g.fillOval(6, 4, 4, 4);
            }
            case FILTRE -> {
                g.drawOval(2, 2, 9, 9); g.drawLine(10, 10, 14, 14);
            }
            case FLECHE -> chemin(g, 4, 6, 8, 10, 12, 6);
            case RETOUR -> {
                g.drawLine(3, 8, 14, 8); chemin(g, 7, 3, 2, 8, 7, 13);
            }
            case ALERTE -> {
                chemin(g, 8, 2, 1, 14, 15, 14, 8, 2); g.drawLine(8, 6, 8, 9);
                g.fillOval(7, 10, 2, 2);
            }
            case VOITURE -> {
                chemin(g, 2, 12, 2, 8, 4, 4, 12, 4, 14, 8, 14, 12, 2, 12);
                g.drawLine(2, 8, 14, 8); g.drawLine(3, 13, 3, 14); g.drawLine(13, 13, 13, 14);
                g.drawLine(4, 10, 5, 10); g.drawLine(11, 10, 12, 10);
            }
            case LIBRE -> {
                g.drawOval(1, 1, 14, 14); chemin(g, 5, 8, 7, 10, 11, 6);
            }
            case MARQUE -> chemin(g, 4, 2, 12, 2, 12, 14, 8, 11, 4, 14, 4, 2);
            case POINT -> g.fillOval(1, 1, 14, 14);
        }
        g.dispose();
    }
}
