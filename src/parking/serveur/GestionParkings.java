package parking.serveur;

import parking.commun.*;
import parking.commun.Configuration.Site;
import parking.commun.Donnees.*;
import parking.commun.Protocole.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import static parking.commun.Donnees.Statut.*;

/**
 * Moniteur partagé entre UDP, les travailleurs TCP, la surveillance et les appels RMI.
 * Aucune référence vers un objet mutable du serveur ne sort de ce moniteur.
 */
public final class GestionParkings implements ServiceParking {
    private static class Parc {
        final Site site;
        final StringBuilder places;
        UUID instance;
        long numero = -1, version;
        Instant dernier;
        boolean actif;

        Parc(Site site) {
            this.site = site;
            places = new StringBuilder("L".repeat(site.capacite()));
        }

        Parking vue() {
            return new Parking(site.id(), site.lieu(), places.toString(), actif, dernier);
        }
    }

    private final Map<String, Parc> parcs = new LinkedHashMap<>();
    private final Map<Long, Reservation> reservations = new LinkedHashMap<>();
    private final Map<String, Session> sessions = new HashMap<>();
    private final Properties comptes;
    private final Clock horloge;
    private final Journal journal;
    private final int delai;
    private int seuil;
    private long prochaine = 1;

    public GestionParkings(Configuration config, Properties comptes, Path fichier, Clock horloge)
            throws IOException {
        this.comptes = comptes;
        this.horloge = horloge;
        seuil = config.seuil;
        delai = config.inactivite;
        config.sites.forEach((id, site) -> parcs.put(id, new Parc(site)));
        journal = new Journal(fichier);
        // Au redémarrage, les places et les réservations sont restaurées.
        // Un nouveau message UDP est toujours nécessaire pour ouvrir le parking.
        for (Evenement e : journal.lignes()) appliquer(e);
    }

    private void appliquer(Evenement e) {
        if (e.type().equals("SEUIL")) {
            seuil = Integer.parseInt(e.detail());
            return;
        }
        Parc p = parcs.get(e.site());
        if (p == null) throw new IllegalStateException("Site du journal absent de la configuration " + e.site());
        int i = e.place() - 1;
        long ref = e.reference();
        switch (e.type()) {
            case "INITIALISATION" -> {
                if (e.detail().length() != p.site.capacite())
                    throw new IllegalStateException("Capacité modifiée pour " + e.site());
                p.places.replace(0, p.places.length(), e.detail());
            }
            case "ENTREE" -> p.places.setCharAt(i, 'X');
            case "SORTIE" -> p.places.setCharAt(i, 'L');
            case "RESERVATION" -> {
                reservations.put(ref, new Reservation(ref, e.site(), e.place(), e.nom(), e.date(), ACTIVE));
                prochaine = ref + 1;
                p.places.setCharAt(i, 'R');
            }
            case "ARRIVEE" -> {
                reservations.put(ref, reservations.get(ref).avecStatut(EN_COURS));
                p.places.setCharAt(i, 'C');
            }
            case "ANNULATION", "LIBERATION" -> {
                Statut statut = e.type().equals("ANNULATION") ? ANNULEE : TERMINEE;
                reservations.put(ref, reservations.get(ref).avecStatut(statut));
                p.places.setCharAt(i, 'L');
            }
            default -> { return; } // Les alertes ne modifient pas les capteurs.
        }
        p.version++;
    }

    private void noter(String id, String type, int place, String nom, long ref, String detail) {
        Evenement e = new Evenement(horloge.instant(), id, type, place, nom, ref, detail);
        journal.ajouter(e);
        appliquer(e);
    }

    private void signaler(Parc p, String type, String detail) {
        noter(p.site.id(), type, 0, "", 0, detail);
    }

    private void alertes(Parc p, Parking avant) {
        Parking apres = p.vue();
        if (apres.taux() >= seuil && (avant == null || avant.taux() < seuil))
            signaler(p, "ALERTE", "Occupation au moins égale à " + seuil + " %");
        if (apres.libres() == 0 && (avant == null || avant.libres() > 0))
            signaler(p, "COMPLET", "Aucune place disponible");
        if (apres.libres() > 0 && avant != null && avant.libres() == 0)
            signaler(p, "REOUVERTURE", "Des places sont à nouveau libres");
    }

    public synchronized boolean recevoir(Etat e) {
        Parc p = parcs.get(e.site());
        if (p == null || e.places().length() != p.site.capacite()) return false;
        verifierActivite();
        boolean memeAgent = e.instance().equals(p.instance);
        if (p.actif && !memeAgent || memeAgent && e.numero() <= p.numero) return false;
        boolean nouveau = p.version == 0;
        if (nouveau) {
            // Seul le serveur peut attribuer des réservations.
            signaler(p, "INITIALISATION", e.places().replace('R', 'L').replace('C', 'L'));
        }
        if (!p.actif) {
            signaler(p, "EN_LIGNE", "Agent connecté");
            alertes(p, null);
        }
        p.instance = e.instance();
        p.numero = e.numero();
        p.dernier = horloge.instant();
        p.actif = true;
        // Une photographie UDP tardive ne peut pas écraser une opération validée.
        if (!nouveau && e.version() == p.version && !e.places().contentEquals(p.places))
            signaler(p, "ANOMALIE", "État divergent, resynchronisation au prochain échange TCP");
        return true;
    }

    public synchronized Reponse traiter(Signal s) {
        verifierActivite();
        Parc p = parcs.get(s.site());
        if (p == null || !p.actif || !s.instance().equals(p.instance))
            throw new IllegalArgumentException("Identification UDP requise");
        p.dernier = horloge.instant();
        boolean accepte = s.version() == p.version;
        if (s.type() == Type.ANOMALIE) {
            signaler(p, "ANOMALIE", "Défaut simulé d’un capteur");
        } else if (accepte && s.type() != Type.SYNCHRO) {
            int n = s.place();
            if (n < 1 || n > p.places.length()) throw new IllegalArgumentException("Place invalide");
            Parking avant = p.vue();
            boolean entree = s.type() == Type.ENTREE || s.type() == Type.COMPLET;
            accepte = p.places.charAt(n - 1) == (entree ? 'L' : 'X');
            if (accepte) {
                noter(s.site(), entree ? "ENTREE" : "SORTIE", n, "", 0, "Capteur");
                alertes(p, avant);
            }
        }
        return new Reponse(accepte, p.version, p.places.toString());
    }

    public synchronized void verifierActivite() {
        for (Parc p : parcs.values()) {
            if (p.actif && Duration.between(p.dernier, horloge.instant()).toMillis() >= delai) {
                signaler(p, "INACTIF", "Aucun message depuis " + delai + " ms");
                p.actif = false;
            }
        }
    }

    @Override public synchronized Session connecter(String nom, String motDePasse) throws Refus {
        String compte = nom == null ? null : comptes.getProperty(nom);
        if (compte == null || !nom.matches("[a-zA-Z0-9_]+") || !compte.contains("|")
                || !compte.substring(compte.indexOf('|') + 1).equals(motDePasse))
            throw new Refus("Identifiant ou mot de passe incorrect.");
        Role role = Role.valueOf(compte.substring(0, compte.indexOf('|')));
        Session s = new Session(UUID.randomUUID().toString(), nom, role);
        sessions.put(s.jeton(), s);
        return s;
    }

    @Override public synchronized void deconnecter(String jeton) { sessions.remove(jeton); }

    private Session session(String jeton) throws Refus {
        Session s = sessions.get(jeton);
        if (s == null) throw new Refus("Session expirée. Reconnectez-vous.");
        return s;
    }

    @Override public synchronized void agir(String jeton, Action action, String site, int place, long ref)
            throws Refus {
        Session s = session(jeton);
        verifierActivite();
        Parc p = parcs.get(site);
        if (p == null || place < 1 || place > p.places.length()) throw new Refus("Place inconnue.");
        if (!p.actif && action != Action.ANNULER) throw new Refus("Agent indisponible.");
        Parking avant = p.vue();
        char code = p.places.charAt(place - 1);
        if (action == Action.RESERVER) {
            if (code != 'L') throw new Refus("Cette place n’est plus disponible.");
            noter(site, "RESERVATION", place, s.nom(), prochaine, "Place réservée");
        } else if (action == Action.LIBERER && code == 'X' && ref == 0 && s.admin()) {
            noter(site, "SORTIE", place, s.nom(), 0, "Libération manuelle");
        } else {
            Reservation r = reservations.get(ref);
            if (r == null || !r.ouverte() || !r.site().equals(site) || r.place() != place)
                throw new Refus("Réservation introuvable ou déjà clôturée.");
            if (!s.admin() && !s.nom().equals(r.nom())) throw new Refus("Réservation d’un autre utilisateur.");
            String type = switch (action) {
                case ANNULER -> "ANNULATION";
                case OCCUPER -> "ARRIVEE";
                case LIBERER -> "LIBERATION";
                default -> throw new Refus("Action inconnue.");
            };
            if ((action == Action.LIBERER) != (r.statut() == EN_COURS))
                throw new Refus("Cette action ne correspond plus à l’état de la réservation.");
            noter(site, type, place, s.nom(), ref, "Réservation de " + r.nom());
        }
        if (p.actif) alertes(p, avant);
    }

    @Override public synchronized void reglerSeuil(String jeton, int valeur) throws Refus {
        Session s = session(jeton);
        if (!s.admin()) throw new Refus("Accès administrateur requis.");
        if (valeur < 1 || valeur > 100) throw new Refus("Seuil attendu entre 1 et 100 %.");
        int ancien = seuil;
        if (valeur == ancien) return;
        noter("*", "SEUIL", 0, s.nom(), 0, Integer.toString(valeur));
        for (Parc p : parcs.values()) {
            double taux = p.vue().taux();
            if (p.actif && taux < ancien && taux >= seuil)
                signaler(p, "ALERTE", "Nouveau seuil atteint (" + seuil + " %)");
        }
    }

    private List<Evenement> evenements(Session s, int limite) {
        List<Evenement> resultat = new ArrayList<>();
        List<Evenement> lignes = journal.lignes();
        for (int i = lignes.size() - 1; i >= 0 && resultat.size() < limite; i--) {
            Evenement e = lignes.get(i);
            Reservation r = reservations.get(e.reference());
            if (s.admin() || e.nom().isEmpty() || e.nom().equals(s.nom()) || r != null && r.nom().equals(s.nom()))
                resultat.add(e);
        }
        return List.copyOf(resultat);
    }

    @Override public synchronized List<Evenement> historique(String jeton) throws Refus {
        return evenements(session(jeton), Integer.MAX_VALUE);
    }

    @Override public synchronized Tableau consulter(String jeton) throws Refus {
        Session s = session(jeton);
        verifierActivite();
        return new Tableau(parcs.values().stream().map(Parc::vue).toList(),
                reservations.values().stream().filter(r -> s.admin() || r.nom().equals(s.nom())).toList(),
                evenements(s, 200), seuil);
    }
}
