package parking;

import parking.agent.Capteurs;
import parking.client.*;
import parking.commun.*;
import parking.commun.Donnees.*;
import parking.commun.Protocole.*;
import parking.serveur.GestionParkings;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static parking.commun.Donnees.Action.*;
import static parking.commun.Protocole.Type.*;

public final class Tests {
    static final class Temps extends Clock {
        Instant date = Instant.parse("2026-12-18T09:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(date, zone); }
        public Instant instant() { return date; }
    }

    static void verifier(boolean ok, String descriptif) {
        if (!ok) throw new AssertionError(descriptif);
        System.out.println("OK   " + descriptif);
    }

    @FunctionalInterface interface Essai { void lancer() throws Exception; }

    static void refus(Essai action, String message) throws Exception {
        try {
            action.lancer();
            throw new AssertionError("Refus attendu • " + message);
        } catch (Refus | IllegalArgumentException attendu) {
            System.out.println("OK   " + message);
        }
    }

    // Les appels partent ensemble, depuis des sessions indépendantes.
    static void concurrence(ServiceParking service, int nombre) throws Exception {
        ExecutorService groupe = Executors.newFixedThreadPool(nombre);
        CyclicBarrier depart = new CyclicBarrier(nombre);
        try {
            List<Future<Boolean>> resultats = new ArrayList<>();
            for (int i = 0; i < nombre; i++) {
                String nom = i % 2 == 0 ? "sara" : "amine";
                String jeton = service.connecter(nom, "demo-" + nom).jeton();
                resultats.add(groupe.submit(() -> {
                    depart.await(10, TimeUnit.SECONDS);
                    try {
                        service.agir(jeton, RESERVER, "P01", 1, 0);
                        return true;
                    } catch (Refus e) {
                        if (!e.getMessage().contains("disponible")) throw e;
                        return false;
                    } finally {
                        service.deconnecter(jeton);
                    }
                }));
            }
            int succes = 0;
            for (Future<Boolean> f : resultats) if (f.get(15, TimeUnit.SECONDS)) succes++;
            verifier(succes == 1, nombre + " tentatives simultanées, une seule acceptée");
        } finally {
            groupe.shutdownNow();
        }
    }

    static Configuration configuration() throws IOException {
        Properties p = Configuration.lire(Path.of("config/parking.properties"));
        p.setProperty("parkings", "P01,P02");
        p.setProperty("P01", "Test|4|0");
        p.setProperty("P02", "Test secondaire|1|0");
        p.setProperty("seuil", "80");
        return new Configuration(p);
    }

    private static void tester(Path dossier, String[] args) throws Exception {
        Temps temps = new Temps();
        Configuration config = configuration();
        Properties comptes = Configuration.lire(Path.of("config/comptes.properties"));
        Path journal = dossier.resolve("journal.tsv");
        GestionParkings g = new GestionParkings(config, comptes, journal, temps);
        refus(() -> g.connecter("sara", "invalide"), "Identifiants invalides");
        String admin = g.connecter("admin", "demo-admin").jeton();
        String sara = g.connecter("sara", "demo-sara").jeton();
        String amine = g.connecter("amine", "demo-amine").jeton();
        refus(() -> g.reglerSeuil(sara, 1), "Seul l’administrateur règle le seuil");
        refus(() -> g.reglerSeuil(admin, 101), "Seuil hors limites");
        refus(() -> g.agir(sara, RESERVER, "P01", 1, 0), "Pas de réservation avant identification");
        Capteurs capteurs = new Capteurs(config.sites.get("P01"));
        Etat etat = capteurs.etat();
        verifier(Etat.lire(etat.encoder()).equals(etat) && g.recevoir(etat), "Trame UDP et identification");
        verifier(!g.recevoir(etat) && !g.recevoir(new Capteurs(config.sites.get("P01")).etat()),
                "Paquet dupliqué et identifiant déjà actif rejetés");
        refus(() -> Etat.lire(etat.encoder().replace("LLLL", "LLLX")), "Compteur incohérent");
        refus(() -> Signal.lire("P01|incomplet"), "Trame TCP incomplète");
        capteurs.actualiser(g.traiter(capteurs.simuler(false)));
        Etat courant = capteurs.etat();
        g.reglerSeuil(admin, 25);
        concurrence(g, 32);
        Reservation r = g.consulter(admin).reservations().get(0);
        String titulaire = r.nom().equals("sara") ? sara : amine;
        String tiers = r.nom().equals("sara") ? amine : sara;
        verifier(g.consulter(tiers).reservations().isEmpty(), "Confidentialité des réservations");
        refus(() -> g.agir(tiers, ANNULER, "P01", 1, r.reference()), "Annulation par un tiers");
        Signal ancien = new Signal("P01", courant.instance(), courant.version(), ENTREE, 1);
        Reponse synchro = g.traiter(Signal.lire(ancien.encoder()));
        verifier(!synchro.accepte() && synchro.places().equals("RLLL") &&
                Reponse.lire(synchro.encoder()).equals(synchro), "Synchronisation TCP après une réservation");
        g.recevoir(capteurs.etat());
        verifier(g.consulter(admin).parkings().get(0).reservees() == 1, "Un ancien état UDP préserve la réservation");
        g.agir(titulaire, OCCUPER, "P01", 1, r.reference());
        refus(() -> g.agir(titulaire, ANNULER, "P01", 1, r.reference()), "Annulation après l’entrée refusée");
        verifier(g.historique(admin).stream().anyMatch(e -> e.type().equals("ALERTE")), "Seuil atteint");
        g.agir(titulaire, LIBERER, "P01", 1, r.reference());
        g.agir(sara, RESERVER, "P01", 1, 0);
        refus(() -> g.agir(titulaire, LIBERER, "P01", 1, r.reference()), "Ancienne référence sans effet");
        Capteurs autre = new Capteurs(config.sites.get("P02"));
        g.recevoir(autre.etat());
        autre.actualiser(g.traiter(autre.simuler(false)));
        for (int i = 0; i < 3; i++) {
            Signal s = autre.simuler(i == 2);
            Reponse rep = g.traiter(s);
            autre.actualiser(rep);
        }
        for (String type : List.of("ENTREE", "COMPLET", "SORTIE", "REOUVERTURE", "ANOMALIE"))
            verifier(g.historique(admin).stream().anyMatch(e -> e.type().equals(type)), "Journal • " + type);
        temps.date = temps.date.plusMillis(config.inactivite);
        g.verifierActivite();
        verifier(g.consulter(admin).parkings().stream().noneMatch(Parking::actif), "Délai d’inactivité atteint");
        refus(() -> g.agir(sara, RESERVER, "P01", 2, 0), "Réservation bloquée hors ligne");
        g.agir(sara, ANNULER, "P01", 1, 2);
        verifier(g.recevoir(capteurs.etat()) && g.consulter(sara).parkings().get(0).actif(), "Retour de l’agent");
        g.agir(amine, RESERVER, "P01", 2, 0);
        GestionParkings reprise = new GestionParkings(config, comptes, journal, temps);
        String jeton = reprise.connecter("admin", "demo-admin").jeton();
        Tableau t = reprise.consulter(jeton);
        verifier(t.parkings().get(0).places().equals("LRLL") && t.reservations().size() == 3 &&
                t.seuil() == 25 && !t.parkings().get(0).actif(), "Relecture du journal au redémarrage");
        try (var flux = new ObjectOutputStream(new ByteArrayOutputStream())) {
            flux.writeObject(t);
        }
        verifier(true, "Tableau sérialisable par RMI");
        Path csv = dossier.resolve("historique.csv");
        ExportCsv.ecrire(csv, g.historique(admin));
        verifier(Files.readAllLines(csv).size() == g.historique(admin).size() + 1 &&
                Files.readString(csv).contains("\"ANNULATION\""), "Export CSV de l’historique");
        g.deconnecter(amine);
        refus(() -> g.consulter(amine), "Session fermée");
        TestVue.parcours(g, g.connecter("sara", "demo-sara"));
        verifier(true, "Clics Swing • réservation, annulation, entrée et libération");
        TestVue.tester(args.length == 0 ? null : Path.of(args[0]));
        verifier(true, "Rendu Swing hors écran et filtres");
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("parc-test-");
        try {
            tester(dir, args);
        } finally {
            Files.deleteIfExists(dir.resolve("journal.tsv"));
            Files.deleteIfExists(dir.resolve("historique.csv"));
            Files.delete(dir);
        }
    }
}
