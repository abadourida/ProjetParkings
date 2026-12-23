package parking.commun;

import java.util.UUID;
import java.util.regex.Pattern;
import static parking.commun.Donnees.compter;

/** Trames UTF-8. Un datagramme UDP par état et une ligne TCP par événement ou réponse. */
public final class Protocole {
    public static final int TAILLE = 1024;
    private Protocole() {}

    public enum Type { ENTREE, SORTIE, COMPLET, REOUVERTURE, ANOMALIE, SYNCHRO }

    public record Etat(String site, UUID instance, long numero, long date, long version, String places) {
        public String encoder() {
            return site + "|" + instance + "|" + numero + "|" + date + "|" + version + "|" +
                    places.length() + "|" + compter(places, 'L') + "|" + places;
        }

        public static Etat lire(String texte) {
            String[] f = champs(texte, 8);
            Etat e = new Etat(f[0], UUID.fromString(f[1]), entier(f[2]), entier(f[3]), entier(f[4]), f[7]);
            if (!e.places.matches("[LXRC]{1,500}") || entier(f[5]) != e.places.length()
                    || entier(f[6]) != compter(e.places, 'L'))
                throw new IllegalArgumentException("État incohérent");
            return e;
        }
    }

    public record Signal(String site, UUID instance, long version, Type type, int place) {
        public String encoder() { return site + "|" + instance + "|" + version + "|" + type + "|" + place; }
        public static Signal lire(String texte) {
            String[] f = champs(texte, 5);
            return new Signal(f[0], UUID.fromString(f[1]), entier(f[2]), Type.valueOf(f[3]),
                    Integer.parseInt(f[4]));
        }
    }

    public record Reponse(boolean accepte, long version, String places) {
        public String encoder() { return (accepte ? "OK" : "SYNC") + "|" + version + "|" + places; }
        public static Reponse lire(String texte) {
            String[] f = champs(texte, 3);
            if (!f[0].matches("OK|SYNC") || !f[2].matches("[LXRC]{1,500}"))
                throw new IllegalArgumentException("Réponse invalide");
            return new Reponse(f[0].equals("OK"), entier(f[1]), f[2]);
        }
    }

    private static String[] champs(String texte, int taille) {
        if (texte == null || texte.length() > TAILLE) throw new IllegalArgumentException("Trame invalide");
        String[] f = texte.split(Pattern.quote("|"), -1);
        if (f.length != taille) throw new IllegalArgumentException("Trame incomplète");
        return f;
    }

    private static long entier(String texte) {
        long valeur = Long.parseLong(texte);
        if (valeur < 0) throw new IllegalArgumentException("Entier négatif");
        return valeur;
    }
}
