package parking;

import parking.agent.Agent;
import parking.commun.*;
import parking.commun.Donnees.*;
import parking.serveur.Serveur;
import java.nio.file.*;
import java.rmi.registry.LocateRegistry;
import java.util.Properties;
import java.util.function.Predicate;

/** Test d’intégration local avec des sockets réelles et le stub du registre RMI. */
public final class TestReseau {
    private static void attendre(ServiceParking service, String jeton, String message,
                                 Predicate<Tableau> condition) throws Exception {
        long fin = System.nanoTime() + 10_000_000_000L;
        while (System.nanoTime() < fin) {
            if (condition.test(service.consulter(jeton))) {
                System.out.println("OK   " + message);
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Délai dépassé • " + message);
    }

    public static void main(String[] args) throws Exception {
        Properties p = Configuration.lire(Path.of("config/parking.properties"));
        p.setProperty("hote", "127.0.0.1");
        p.setProperty("port.udp", "15100");
        p.setProperty("port.tcp", "15101");
        p.setProperty("port.registre", "15099");
        p.setProperty("port.rmi", "15102");
        p.setProperty("periode.udp", "200");
        p.setProperty("periode.simulation", "400");
        p.setProperty("delai.inactivite", "1500");
        p.setProperty("anomalie", "1");
        p.setProperty("parkings", "P01,P02");
        p.setProperty("P01", "Premier|4|0");
        p.setProperty("P02", "Second|5|5");
        Configuration config = new Configuration(p);
        Path journal = Files.createTempFile("parc-reseau", ".tsv");
        try (Serveur serveur = new Serveur(config, journal)) {
            serveur.demarrer();
            try (Agent premier = new Agent(config, "P01"); Agent second = new Agent(config, "P02")) {
                premier.demarrer();
                second.demarrer();
                ServiceParking service = (ServiceParking) LocateRegistry.getRegistry(config.hote, config.registre)
                        .lookup(ServiceParking.NOM);
                String jeton = service.connecter("admin", "demo-admin").jeton();
                attendre(service, jeton, "États UDP consultés via RMI", t -> t.parkings().size() == 2
                        && t.parkings().stream().allMatch(Parking::actif) && t.parkings().get(1).occupees() == 5);
                attendre(service, jeton, "Anomalie TCP", t -> t.evenements().stream()
                        .anyMatch(e -> e.type().equals("ANOMALIE") && e.detail().startsWith("Défaut")));
                Tests.concurrence(service, 12);
                second.interrompre(4000);
                attendre(service, jeton, "Second agent inactif", t -> !t.parkings().get(1).actif()
                        && t.parkings().get(0).actif());
                attendre(service, jeton, "Agent revenu et réservation intacte", t -> t.parkings().get(1).actif()
                        && t.parkings().get(0).reservees() == 1);
                service.deconnecter(jeton);
            }
        } finally {
            Files.deleteIfExists(journal);
        }
    }
}
