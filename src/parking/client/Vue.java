package parking.client;

import parking.commun.Donnees.*;
import parking.commun.Donnees.Action;
import javax.swing.*;
import java.awt.*;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import static java.awt.BorderLayout.*;
import static parking.client.Style.*;
import static parking.client.Modele.*;
import static parking.client.Vue.Page.*;

/** Navigation du client. Tout le rendu s'exécute sur le thread graphique Swing. */
@SuppressWarnings("serial")
final class Vue extends JPanel {
    interface Commandes {
        void agir(Action action, String site, int place, long reference);
        void seuil(int valeur);
        void exporter();
        void quitter();
    }

    enum Page {
        ACCUEIL("Tableau de bord", Icone.TABLEAU), PARKINGS("Parkings", Icone.PARKING),
        RESERVATIONS("Réservations", Icone.CALENDRIER), HISTORIQUE("Historique", Icone.HISTORIQUE),
        STATISTIQUES("Statistiques", Icone.STATS), ADMINISTRATION("Administration", Icone.ADMIN),
        DETAIL("Détail du parking", null);

        final String titre;
        final Icone icone;
        Page(String titre, Icone icone) { this.titre = titre; this.icone = icone; }
    }

    private final Modele modele;
    private final Commandes commandes;
    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = panneau(cartes, null);
    private final EnumMap<Page, Bouton> onglets = new EnumMap<>(Page.class);
    private final JLabel titre = texte("", 16, ENCRE, true);
    private final JLabel etat = pastille("Connexion…", PISTE, GRIS);
    private final JLabel date = etiquette("");
    private final JLabel panne = texte("Serveur inaccessible. Données figées, reconnexion en cours…", 12, CARMIN, true);
    private final JComboBox<String> selecteur = choix(210);
    private final JPanel outils = panneau(new GridBagLayout(), null);
    private final JPanel supervision = ligne(12, etat, date);
    private final Bouton retour = bouton("Retour");
    private final JPanel navigation = panneau(new BorderLayout(10, 0), null);
    private final JPanel choixSite = ligne(9, etiquette("Parc sélectionné :"), selecteur);
    private final TableauDeBord accueil;
    private final ListeParkings parkings;
    private final PlanParking plan;
    private final Suivi suivi;
    private Page pageActive = ACCUEIL, origine = PARKINGS;
    private boolean miseAJour;
    private List<String> nomsSites = List.of();

    Vue(Modele modele, Commandes commandes) {
        super(new BorderLayout());
        this.modele = modele;
        this.commandes = commandes;
        setBackground(FOND);
        add(barreLaterale(), WEST);
        JPanel droite = panneau(new BorderLayout(), null);
        panne.setOpaque(true);
        panne.setBackground(ROSE);
        panne.setBorder(marge(9, 18));
        panne.setVisible(false);
        JPanel haut = panneau(new BorderLayout(), null);
        haut.add(barreSuperieure());
        haut.add(panne, SOUTH);
        droite.add(haut, NORTH);
        accueil = new TableauDeBord(this::ouvrir);
        parkings = new ListeParkings(modele, this::ouvrir);
        plan = new PlanParking(modele, commandes);
        suivi = new Suivi(modele, commandes);
        contenu.add(page(accueil), ACCUEIL.name());
        contenu.add(page(parkings), PARKINGS.name());
        contenu.add(plan, DETAIL.name());
        contenu.add(suivi.reservations(), RESERVATIONS.name());
        contenu.add(suivi.historique(), HISTORIQUE.name());
        contenu.add(suivi.statistiques(), STATISTIQUES.name());
        if (modele.session.admin()) contenu.add(suivi.administration(), ADMINISTRATION.name());
        droite.add(contenu);
        add(droite);
        afficherPage(ACCUEIL);
    }

    private JPanel barreLaterale() {
        JPanel barre = panneau(new BorderLayout(), BLANC);
        barre.setBorder(separateur(0, 0, 1));
        barre.setPreferredSize(new Dimension(190, 100));
        JPanel liens = panneau(null, null);
        liens.setLayout(new BoxLayout(liens, BoxLayout.Y_AXIS));
        liens.setBorder(marge(0, 12));
        JPanel marque = panneau(new BorderLayout(), null);
        marque.setBorder(marge(13, 5));
        marque.add(marque(), WEST);
        liens.add(marque);
        liens.add(Box.createVerticalStrut(4));
        for (Page page : Page.values()) {
            if (page == DETAIL) continue;
            if (page == ADMINISTRATION) {
                if (!modele.session.admin()) continue;
                JPanel trait = panneau(new BorderLayout(), LIGNE);
                trait.setPreferredSize(new Dimension(160, 1));
                trait.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                liens.add(Box.createVerticalStrut(7));
                liens.add(trait);
                liens.add(Box.createVerticalStrut(8));
            }
            Bouton lien = new Bouton(page.titre, BLANC, GRIS, null);
            lien.setFont(police(12, true));
            lien.setIcon(page.icone);
            lien.setIconTextGap(10);
            lien.setHorizontalAlignment(SwingConstants.LEFT);
            lien.setMaximumSize(new Dimension(Integer.MAX_VALUE, 31));
            lien.setPreferredSize(new Dimension(165, 31));
            lien.addActionListener(e -> afficherPage(page));
            onglets.put(page, lien);
            liens.add(lien);
            liens.add(Box.createVerticalStrut(2));
        }
        for (Component c : liens.getComponents())
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        barre.add(liens, NORTH);

        Session s = modele.session;
        String[] parties = s.nom().split("[._ -]+");
        String initiales = parties.length > 1 && !parties[0].isEmpty()
                ? "" + parties[0].charAt(0) + parties[parties.length - 1].charAt(0)
                : s.nom().substring(0, Math.min(2, s.nom().length()));
        JLabel avatar = pastille(initiales.toUpperCase(Locale.ROOT), BLEU_CLAIR, BLEU_FONCE);
        avatar.setIcon(null);
        avatar.setBorder(null);
        avatar.setPreferredSize(new Dimension(26, 26));
        JPanel profil = panneau(new BorderLayout(9, 0), null);
        profil.add(avatar, WEST);
        JLabel nom = texte(s.nom(), 12, ENCRE, true);
        nom.setToolTipText(s.nom());
        profil.add(pile(0, nom, etiquette(s.admin() ? "Administrateur" : "Utilisateur")));
        profil.setBorder(marge(0, 5));
        Bouton quitter = bouton("Déconnexion");
        quitter.setForeground(GRIS);
        quitter.setIcon(Icone.QUITTER);
        quitter.setIconTextGap(7);
        quitter.setHorizontalAlignment(SwingConstants.LEFT);
        quitter.addActionListener(e -> commandes.quitter());
        JPanel bas = panneau(new BorderLayout(0, 11), null);
        bas.setBorder(new javax.swing.border.CompoundBorder(separateur(1, 0, 0), marge(12, 12)));
        bas.add(profil);
        bas.add(quitter, SOUTH);
        barre.add(bas, SOUTH);
        return barre;
    }

    private JPanel barreSuperieure() {
        JPanel entete = panneau(new BorderLayout(), BLANC);
        entete.setBorder(new javax.swing.border.CompoundBorder(separateur(0, 1, 0), marge(0, 18)));
        entete.setPreferredSize(new Dimension(100, 46));
        retour.setForeground(GRIS);
        retour.setIcon(Icone.RETOUR);
        retour.setBorder(marge(5, 8));
        retour.addActionListener(e -> afficherPage(origine));
        navigation.add(retour, WEST);
        navigation.add(titre);
        JPanel gauche = panneau(new GridBagLayout(), null);
        gauche.add(navigation);
        entete.add(gauche, WEST);
        outils.add(supervision);
        outils.add(choixSite);
        entete.add(outils, EAST);
        selecteur.getAccessibleContext().setAccessibleName("Parc sélectionné");
        selecteur.addActionListener(e -> {
            int index = selecteur.getSelectedIndex();
            if (!miseAJour && index >= 0 && index < modele.tableau.parkings().size())
                ouvrir(modele.tableau.parkings().get(index).id());
        });
        return entete;
    }

    void ouvrir(String site) {
        if (pageActive != DETAIL) origine = pageActive;
        modele.site = site;
        modele.place = 0;
        synchroniserSelecteur();
        afficherPage(DETAIL);
    }

    private void synchroniserSelecteur() {
        miseAJour = true;
        List<Parking> parcs = modele.tableau.parkings();
        List<String> noms = parcs.stream().map(p -> identifiant(p.id()) + " — " + nom(p)).toList();
        if (!noms.equals(nomsSites)) {
            nomsSites = noms;
            selecteur.setModel(new DefaultComboBoxModel<>(noms.toArray(String[]::new)));
        }
        Parking selection = modele.selection();
        int index = selection == null ? -1 : parcs.indexOf(selection);
        if (selecteur.getSelectedIndex() != index) selecteur.setSelectedIndex(index);
        selecteur.setToolTipText(index < 0 ? null : noms.get(index));
        miseAJour = false;
    }

    void afficherPage(Page page) {
        if (page == ADMINISTRATION && !modele.session.admin()) return;
        if (page == DETAIL && modele.selection() == null) page = PARKINGS;
        pageActive = page;
        boolean detail = page == DETAIL;
        titre.setText(page.titre);
        retour.setVisible(detail);
        supervision.setVisible(!detail);
        choixSite.setVisible(detail);
        for (var entree : onglets.entrySet()) {
            boolean actif = entree.getKey() == (detail ? PARKINGS : page);
            entree.getValue().setBackground(actif ? BLEU_CLAIR : BLANC);
            entree.getValue().setForeground(actif ? BLEU_FONCE : GRIS);
        }
        if (detail) plan.afficher();
        cartes.show(contenu, page.name());
        revalidate();
        repaint();
    }

    void indisponible() {
        etat.setText("Hors connexion");
        etat.setBackground(ROSE);
        etat.setForeground(CARMIN);
        panne.setVisible(true);
    }

    void afficher(Tableau valeur) {
        modele.tableau = valeur;
        etat.setText("Supervision active");
        etat.setBackground(MENTHE);
        etat.setForeground(VERT_FONCE);
        date.setText(DATE.format(Instant.now()));
        panne.setVisible(false);
        accueil.afficher(valeur);
        parkings.afficher();
        suivi.afficher();
        synchroniserSelecteur();
        if (pageActive == DETAIL) {
            if (modele.selection() == null) afficherPage(PARKINGS);
            else plan.afficher();
        }
    }
}
