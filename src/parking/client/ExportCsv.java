package parking.client;

import parking.commun.Donnees.Evenement;
import java.io.*;
import java.nio.file.*;
import java.util.List;

public final class ExportCsv {
    private ExportCsv() {}

    public static void ecrire(Path chemin, List<Evenement> lignes) throws IOException {
        try (BufferedWriter sortie = Files.newBufferedWriter(chemin)) {
            sortie.write("\ufeffDate UTC;Parking;Événement;Place;Utilisateur;Référence;Détail\r\n");
            for (Evenement e : lignes) {
                String[] champs = {e.date().toString(), e.site(), e.type(), e.place() == 0 ? "" : "" + e.place(),
                        e.nom(), e.reference() == 0 ? "" : "" + e.reference(), e.detail()};
                for (int i = 0; i < champs.length; i++) {
                    if (i > 0) sortie.write(';');
                    sortie.write("\"" + champs[i].replace("\"", "\"\"") + "\"");
                }
                sortie.write("\r\n");
            }
        }
    }
}
