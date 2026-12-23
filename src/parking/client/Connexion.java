package parking.client;

import javax.swing.*;
import java.awt.*;
import java.util.function.BiConsumer;
import static parking.client.Style.*;

@SuppressWarnings("serial")
final class Connexion extends JPanel {
    final JTextField nom = new JTextField();
    final JPasswordField mot = new JPasswordField();
    final JButton ouvrir = principal("Se connecter");
    final JLabel erreur = texte(" ", 12, CARMIN, false);

    Connexion(BiConsumer<String, String> connecter) {
        super(new GridBagLayout());
        setBackground(FOND);
        Carte carte = new Carte(new BorderLayout(0, 26), 32, 34);
        carte.add(marque(), BorderLayout.NORTH);
        saisie(nom);
        saisie(mot);
        nom.setPreferredSize(new Dimension(306, 36));
        mot.setPreferredSize(new Dimension(306, 36));
        ouvrir.setFont(police(13, true));
        ouvrir.setPreferredSize(new Dimension(306, 37));
        JPanel bas = panneau(new BorderLayout(0, 8), null);
        bas.add(erreur, BorderLayout.NORTH);
        bas.add(ouvrir);
        carte.add(pile(16, titre("Connexion"), champ("Identifiant", nom),
                champ("Mot de passe", mot), bas));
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
