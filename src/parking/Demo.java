package parking;

import parking.commun.Configuration;
import parking.serveur.Serveur;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/** Lance le serveur puis une JVM par agent et une JVM pour Swing. */
public final class Demo {
    private static final List<Process> enfants = new CopyOnWriteArrayList<>();

    private static Process lancer(String classe, String... arguments) throws IOException {
        List<String> commande = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), classe));
        commande.addAll(List.of(arguments));
        Process processus = new ProcessBuilder(commande).inheritIO().start();
        enfants.add(processus);
        return processus;
    }

    public static void main(String[] args) throws Exception {
        Configuration config = new Configuration();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> enfants.forEach(Process::destroy)));
        try (Serveur serveur = new Serveur(config, Path.of("donnees/journal.tsv"))) {
            serveur.demarrer();
            for (String id : config.sites.keySet()) {
                if (id.equals("P03") && Arrays.asList(args).contains("pause"))
                    lancer("parking.agent.Agent", id, "20000", "18000");
                else lancer("parking.agent.Agent", id);
            }
            int resultat = lancer("parking.client.Client").waitFor();
            if (resultat != 0) throw new IllegalStateException("Arrêt du client Swing.");
        } finally {
            enfants.forEach(Process::destroy);
        }
    }
}
