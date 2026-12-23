package parking.agent;

import parking.commun.Configuration.Site;
import parking.commun.Protocole.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import static parking.commun.Donnees.compter;
import static parking.commun.Protocole.Type.*;

/** La simulation prépare un mouvement. Le serveur arbitre entre ce mouvement et les clients RMI. */
public class Capteurs {
    private final Site site;
    private final UUID instance = UUID.randomUUID();
    private long version, numero;
    private String places;

    public Capteurs(Site site) {
        this.site = site;
        List<String> depart = new ArrayList<>(Collections.nCopies(site.capacite(), "L"));
        Collections.fill(depart.subList(0, site.occupation()), "X");
        Collections.shuffle(depart);
        places = String.join("", depart);
    }

    public synchronized Etat etat() {
        return new Etat(site.id(), instance, ++numero, System.currentTimeMillis(), version, places);
    }

    public synchronized Signal simuler(boolean anomalie) {
        // Après un redémarrage, récupérer les réservations avant tout mouvement.
        if (version == 0) return new Signal(site.id(), instance, 0, SYNCHRO, 0);
        int libres = compter(places, 'L');
        int occupees = compter(places, 'X');
        if (anomalie || libres + occupees == 0)
            return new Signal(site.id(), instance, version, anomalie ? ANOMALIE : SYNCHRO, 0);
        ThreadLocalRandom hasard = ThreadLocalRandom.current();
        boolean entree = libres > 0 && (occupees == 0 || hasard.nextBoolean());
        char cible = entree ? 'L' : 'X';
        int rang = hasard.nextInt(entree ? libres : occupees);
        int index = -1;
        do {
            index = places.indexOf(cible, index + 1);
        } while (rang-- > 0);
        Type type = entree ? (libres == 1 ? COMPLET : ENTREE) : (libres == 0 ? REOUVERTURE : SORTIE);
        return new Signal(site.id(), instance, version, type, index + 1);
    }

    public synchronized void actualiser(Reponse reponse) {
        if (reponse.places().length() != site.capacite()) throw new IllegalArgumentException("Capacité inattendue");
        version = reponse.version();
        places = reponse.places();
    }
}
