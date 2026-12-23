package parking.client;

import parking.commun.*;
import parking.commun.Donnees.*;
import parking.commun.Donnees.Action;
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.nio.file.Files;
import java.rmi.registry.LocateRegistry;
import java.util.concurrent.*;
import static javax.swing.SwingUtilities.invokeLater;

/** Contrôleur MVC. Les appels distants et les écritures ne bloquent jamais le thread Swing. */
public final class Client implements Vue.Commandes {
    private final Configuration config;
    private final JFrame fenetre = new JFrame("Parc  •  Gestion intelligente des parkings");
    private final ExecutorService reseau = Executors.newSingleThreadExecutor();
    private final Timer minuterie;
    private ServiceParking service;
    private Session session;
    private Vue vue;
    private boolean enCours;

    private Client(Configuration config) {
        this.config = config;
        fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenetre.setMinimumSize(new Dimension(960, 660));
        Dimension ecran = Toolkit.getDefaultToolkit().getScreenSize();
        fenetre.setSize(Math.min(ecran.width, 1180), Math.min(ecran.height - 50, 800));
        fenetre.setLocationRelativeTo(null);
        minuterie = new Timer(config.interfaceMs, e -> actualiser());
        accueil();
        fenetre.setVisible(true);
    }

    private void accueil() {
        minuterie.stop();
        vue = null;
        session = null;
        enCours = false;
        Connexion formulaire = new Connexion(this::connecter);
        fenetre.setContentPane(formulaire);
        fenetre.revalidate();
        fenetre.repaint();
        formulaire.nom.requestFocusInWindow();
    }

    private ServiceParking chercher() throws Exception {
        return (ServiceParking) LocateRegistry.getRegistry(config.hote, config.registre)
                .lookup(ServiceParking.NOM);
    }

    private void connecter(String nom, String mot) {
        Connexion formulaire = (Connexion) fenetre.getContentPane();
        reseau.execute(() -> {
            try {
                service = chercher();
                Session resultat = service.connecter(nom, mot);
                invokeLater(() -> {
                    session = resultat;
                    vue = new Vue(new Modele(session), this);
                    fenetre.setContentPane(vue);
                    fenetre.revalidate();
                    fenetre.repaint();
                    actualiser();
                    minuterie.start();
                });
            } catch (Exception e) {
                invokeLater(() -> {
                    formulaire.erreur.setText(e instanceof Refus ? e.getMessage() : "Serveur inaccessible.");
                    formulaire.ouvrir.setEnabled(true);
                });
            }
        });
    }

    private void actualiser() {
        if (enCours || session == null) return;
        enCours = true;
        Session courante = session;
        reseau.execute(() -> {
            try {
                if (service == null) service = chercher();
                Tableau tableau = service.consulter(courante.jeton());
                invokeLater(() -> {
                    if (session != courante) return;
                    enCours = false;
                    vue.afficher(tableau);
                });
            } catch (Refus refus) {
                invokeLater(() -> {
                    if (session == courante) {
                        accueil();
                        JOptionPane.showMessageDialog(fenetre, refus.getMessage());
                    }
                });
            } catch (Exception e) {
                service = null;
                invokeLater(() -> {
                    if (session == courante) {
                        enCours = false;
                        vue.indisponible();
                    }
                });
            }
        });
    }

    @FunctionalInterface private interface Operation {
        void executer(ServiceParking serveur, String jeton) throws Exception;
    }

    private void envoyer(Operation operation) {
        Session courante = session;
        reseau.execute(() -> {
            try {
                if (service == null) service = chercher();
                operation.executer(service, courante.jeton());
            } catch (Exception e) {
                invokeLater(() -> {
                    if (session == courante) JOptionPane.showMessageDialog(fenetre, e instanceof Refus
                            ? e.getMessage() : "Opération non confirmée. Vérifiez l’historique et la connexion.");
                });
            }
            invokeLater(this::actualiser);
        });
    }

    @Override public void agir(Action action, String site, int place, long ref) {
        envoyer((serveur, jeton) -> serveur.agir(jeton, action, site, place, ref));
    }

    @Override public void seuil(int valeur) {
        envoyer((serveur, jeton) -> serveur.reglerSeuil(jeton, valeur));
    }

    @Override public void exporter() {
        JFileChooser choix = new JFileChooser();
        choix.setSelectedFile(new File("historique.csv"));
        if (choix.showSaveDialog(fenetre) != JFileChooser.APPROVE_OPTION) return;
        var chemin = choix.getSelectedFile().toPath();
        if (Files.exists(chemin) && JOptionPane.showConfirmDialog(fenetre, "Remplacer ce fichier ?",
                "Export CSV", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        envoyer((serveur, jeton) -> {
            ExportCsv.ecrire(chemin, serveur.historique(jeton));
            invokeLater(() -> JOptionPane.showMessageDialog(fenetre, "Historique exporté vers " + chemin));
        });
    }

    @Override public void quitter() {
        String jeton = session.jeton();
        accueil();
        reseau.execute(() -> {
            try {
                if (service != null) service.deconnecter(jeton);
            } catch (IOException e) {
                System.err.println("Déconnexion locale • serveur inaccessible");
            }
        });
    }

    public static void main(String[] args) throws IOException {
        Configuration config = new Configuration();
        if (GraphicsEnvironment.isHeadless()) throw new IllegalStateException("Session graphique requise.");
        invokeLater(() -> new Client(config));
    }
}
