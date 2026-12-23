package parking.commun;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Configuration {
    public record Site(String id, String lieu, int capacite, int occupation) {}

    public final String hote;
    public final int udp, tcp, registre, rmi, periodeUdp, simulation, interfaceMs, inactivite, seuil, anomalie;
    public final Map<String, Site> sites = new LinkedHashMap<>();
    private final Properties valeurs;

    public static Properties lire(Path fichier) throws IOException {
        Properties p = new Properties();
        try (Reader lecteur = Files.newBufferedReader(fichier)) {
            p.load(lecteur);
        }
        return p;
    }

    public Configuration() throws IOException {
        this(lire(Path.of("config/parking.properties")));
    }

    public Configuration(Properties p) {
        valeurs = p;
        hote = p.getProperty("hote");
        udp = entier("port.udp", 1, 65535);
        tcp = entier("port.tcp", 1, 65535);
        registre = entier("port.registre", 1, 65535);
        rmi = entier("port.rmi", 1, 65535);
        periodeUdp = entier("periode.udp", 100, 60000);
        simulation = entier("periode.simulation", 100, 600000);
        interfaceMs = entier("periode.interface", 200, 60000);
        inactivite = entier("delai.inactivite", periodeUdp + 1, 3600000);
        seuil = entier("seuil", 1, 100);
        anomalie = entier("anomalie", 0, Integer.MAX_VALUE);
        for (String s : p.getProperty("parkings").split(",")) {
            String id = s.strip();
            String[] champs = p.getProperty(id, "").split("\\|");
            if (!id.matches("[A-Za-z0-9_-]{1,32}") || champs.length != 3 || sites.containsKey(id))
                throw new IllegalArgumentException("Identifiant ou site invalide " + id);
            Site site = new Site(id, champs[0], Integer.parseInt(champs[1]), Integer.parseInt(champs[2]));
            if (site.capacite < 1 || site.capacite > 500 || site.occupation < 0
                    || site.occupation > site.capacite || site.lieu.isBlank())
                throw new IllegalArgumentException("Paramètres invalides pour " + id);
            sites.put(id, site);
        }
    }

    private int entier(String cle, int min, int max) {
        int v = Integer.parseInt(valeurs.getProperty(cle));
        if (v < min || v > max) throw new IllegalArgumentException("Valeur incorrecte pour " + cle);
        return v;
    }
}
