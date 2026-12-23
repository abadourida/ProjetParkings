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

    private String simplifier(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    List<Parking> filtrer(String recherche, int filtre) {
        String cle = simplifier(recherche.strip());
        return tableau.parkings().stream()
                .filter(p -> simplifier(p.id() + " " + p.lieu()).contains(cle))
                .filter(p -> switch (filtre) {
                    case 1 -> p.actif() && p.libres() > 0;
                    case 2 -> p.actif() && p.libres() == 0;
                    case 3 -> !p.actif();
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
