package parking.client;

import parking.commun.Donnees.*;
import java.util.*;
import java.util.stream.Stream;
import java.text.Normalizer;

final class Modele {
    final Session session;
    Tableau tableau = new Tableau(List.of(), List.of(), List.of(), 80);
    String site;
    int place;

    Modele(Session session) { this.session = session; }

    // Les libellés de présentation ne changent jamais l'identifiant envoyé au serveur.
    static String identifiant(String id) { return id.matches("P[0-9]+") ? "P-" + id.substring(1) : id; }

    static String numero(int place) { return String.format(Locale.ROOT, "A-%02d", place); }

    // Un lieu peut préciser « nom — adresse ». Avec un lieu seul on conserve la valeur configurée.
    static String nom(Parking p) {
        String titre = p.lieu().split(" — ", 2)[0];
        return titre.startsWith("Parking ") ? titre : "Parking " + titre;
    }

    static String localisation(Parking p) {
        String[] morceaux = p.lieu().split(" — ", 2);
        return morceaux.length == 2 ? morceaux[1] : p.lieu();
    }

    private String simplifier(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    List<Parking> filtrer(String recherche, int filtre) {
        String cle = simplifier(recherche.strip());
        return tableau.parkings().stream()
                .filter(p -> simplifier(p.id() + " " + identifiant(p.id()) + " " + nom(p) + " "
                        + localisation(p)).contains(cle))
                .filter(p -> switch (filtre) {
                    case 1 -> p.actif() && p.libres() > 0;
                    case 2 -> p.actif() && p.libres() == 0;
                    case 3 -> !p.actif();
                    case 4 -> p.alerte(tableau.seuil()) && p.libres() > 0;
                    case 5 -> p.actif() && !p.alerte(tableau.seuil());
                    default -> true;
                }).toList();
    }

    Stream<Parking> actifs() { return tableau.parkings().stream().filter(Parking::actif); }

    Parking selection() {
        return tableau.parkings().stream().filter(p -> p.id().equals(site)).findFirst().orElse(null);
    }

    Reservation reservation() {
        return tableau.reservations().stream().filter(r -> r.site().equals(site) && r.place() == place
                && r.ouverte()).findFirst().orElse(null);
    }
}
