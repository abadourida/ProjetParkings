package parking.client;

import javax.swing.*;
import java.awt.*;
import java.util.function.BiConsumer;
import static parking.client.Style.*;

@SuppressWarnings("serial")
final class Connexion extends JPanel {
    final JTextField nom = new JTextField();
    final JPasswordField mot = new JPasswordField();
    final JButton ouvrir = bouton("Se connecter", BLEU, BLANC);
    final JLabel erreur = texte(" ", 13, ROUGE, false);

    Connexion(BiConsumer<String, String> connecter) {
        super(new GridBagLayout());
        setBackground(NUIT);
        JPanel carte = panneau(new GridLayout(0, 1, 0, 8), BLANC);
        carte.setBorder(marge(30, 36));
        carte.setPreferredSize(new Dimension(430, 420));
        carte.add(ligne(8, logo(), texte("Gestion des parkings", 21, NUIT, true)));
        carte.add(texte("Identifiant", 14, GRIS, true));
        nom.setBorder(cadre(6, 10));
        carte.add(nom);
        carte.add(texte("Mot de passe", 14, GRIS, true));
        mot.setBorder(cadre(6, 10));
        carte.add(mot);
        carte.add(erreur);
        carte.add(ouvrir);
        add(carte);
        ouvrir.addActionListener(e -> {
            ouvrir.setEnabled(false);
            erreur.setText("Connexion en cours…");
            connecter.accept(nom.getText().strip(), new String(mot.getPassword()));
            mot.setText("");
        });
        mot.addActionListener(e -> ouvrir.doClick());
        nom.addActionListener(e -> mot.requestFocusInWindow());
    }
}
