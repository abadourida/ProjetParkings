package parking.commun;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/** Copies immuables échangées par RMI. Toutes les places sont numérotées à partir de 1. */
public final class Donnees {
    private Donnees() {}

    public enum Role { ADMIN, UTILISATEUR }
    public enum Statut { ACTIVE, EN_COURS, ANNULEE, TERMINEE }
    public enum Action { RESERVER, ANNULER, OCCUPER, LIBERER }

    public record Session(String jeton, String nom, Role role) implements Serializable {
        public boolean admin() { return role == Role.ADMIN; }
    }

    public record Reservation(long reference, String site, int place, String nom, Instant creation,
                              Statut statut) implements Serializable {
        public boolean ouverte() { return statut == Statut.ACTIVE || statut == Statut.EN_COURS; }
        public Reservation avecStatut(Statut s) {
            return new Reservation(reference, site, place, nom, creation, s);
        }
    }

    public record Evenement(Instant date, String site, String type, int place, String nom,
                            long reference, String detail) implements Serializable {}

    // L = libre, X = capteur occupé, R = réservée, C = occupée par le titulaire.
    public record Parking(String id, String lieu, String places, boolean actif, Instant dernierMessage)
            implements Serializable {
        public int total() { return places.length(); }
        public int libres() { return compter(places, 'L'); }
        public int reservees() { return compter(places, 'R'); }
        public int occupees() { return total() - libres() - reservees(); }
        public double taux() { return 100.0 * occupees() / total(); }
        public boolean alerte(int seuil) { return actif && (libres() == 0 || taux() >= seuil); }
    }

    public static int compter(String places, char code) {
        return (int) places.chars().filter(c -> c == code).count();
    }

    public record Tableau(List<Parking> parkings, List<Reservation> reservations,
                          List<Evenement> evenements, int seuil) implements Serializable {}

    public static class Refus extends Exception {
        private static final long serialVersionUID = 1L;
        public Refus(String motif) { super(motif); }
    }
}
