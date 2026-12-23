package parking.serveur;

import parking.commun.Donnees.Evenement;
import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static java.nio.file.StandardOpenOption.*;

/** Journal chronologique. Les champs proviennent de valeurs contrôlées par le serveur. */
final class Journal {
    private final Path fichier;
    private final List<Evenement> lignes = new ArrayList<>();

    Journal(Path fichier) throws IOException {
        this.fichier = fichier;
        Files.createDirectories(fichier.toAbsolutePath().getParent());
        if (Files.exists(fichier)) {
            for (String ligne : Files.readAllLines(fichier)) {
                String[] f = ligne.split("\\t", -1);
                if (f.length != 7) throw new IOException("Journal incomplet, ligne " + (lignes.size() + 1));
                lignes.add(new Evenement(Instant.parse(f[0]), f[1], f[2], Integer.parseInt(f[3]),
                        f[4], Long.parseLong(f[5]), f[6]));
            }
        }
    }

    List<Evenement> lignes() { return lignes; }

    void ajouter(Evenement e) {
        String ligne = String.join("\t", e.date().toString(), e.site(), e.type(),
                Integer.toString(e.place()), e.nom(), Long.toString(e.reference()), e.detail());
        try {
            Files.writeString(fichier, ligne + "\n", CREATE, APPEND);
            lignes.add(e);
        } catch (IOException erreur) {
            throw new UncheckedIOException("Écriture du journal impossible", erreur);
        }
    }
}
