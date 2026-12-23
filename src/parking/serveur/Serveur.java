package parking.serveur;

import parking.commun.*;
import parking.commun.Protocole.*;
import java.io.*;
import java.net.*;
import java.nio.file.Path;
import java.rmi.registry.*;
import java.rmi.server.RMIServerSocketFactory;
import java.rmi.server.UnicastRemoteObject;
import java.time.Clock;
import java.util.concurrent.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

public final class Serveur implements AutoCloseable {
    private final Configuration config;
    private final GestionParkings gestion;
    private final ExecutorService clients = Executors.newFixedThreadPool(8);
    private final ScheduledExecutorService surveillance = Executors.newSingleThreadScheduledExecutor();
    private DatagramSocket udp;
    private ServerSocket tcp;
    private Registry registre;
    private boolean publie;

    public Serveur(Configuration config, Path journal) throws IOException {
        this.config = config;
        gestion = new GestionParkings(config, Configuration.lire(Path.of("config/comptes.properties")),
                journal, Clock.systemUTC());
    }

    public void demarrer() throws IOException {
        System.setProperty("java.rmi.server.hostname", config.hote);
        InetAddress adresse = InetAddress.getByName(config.hote);
        udp = new DatagramSocket(config.udp, adresse);
        tcp = new ServerSocket(config.tcp, 50, adresse);
        // Même adresse d’écoute pour les quatre ports, y compris en mode local.
        RMIServerSocketFactory ecoute = port -> new ServerSocket(port, 50, adresse);
        registre = LocateRegistry.createRegistry(config.registre, null, ecoute);
        var stub = UnicastRemoteObject.exportObject(gestion, config.rmi, null, ecoute);
        publie = true;
        registre.rebind(ServiceParking.NOM, stub);
        new Thread(this::ecouterUdp, "reception-udp").start();
        new Thread(this::ecouterTcp, "accueil-tcp").start();
        surveillance.scheduleWithFixedDelay(gestion::verifierActivite, 0,
                Math.min(500, config.inactivite / 2), MILLISECONDS);
        System.out.printf("Serveur prêt sur %s (UDP %d, TCP %d, registre %d, RMI %d)%n",
                config.hote, config.udp, config.tcp, config.registre, config.rmi);
    }

    private void ecouterUdp() {
        byte[] tampon = new byte[Protocole.TAILLE + 1];
        while (!udp.isClosed()) {
            DatagramPacket paquet = new DatagramPacket(tampon, tampon.length);
            try {
                udp.receive(paquet);
                Etat e = Etat.lire(new String(tampon, 0, paquet.getLength(), UTF_8));
                if (!gestion.recevoir(e)) System.err.println("État UDP ignoré pour " + e.site());
            } catch (IOException | RuntimeException e) {
                if (!udp.isClosed()) System.err.println("UDP • " + e.getMessage());
            }
        }
    }

    private void ecouterTcp() {
        while (!tcp.isClosed()) {
            try {
                Socket socket = tcp.accept();
                clients.execute(() -> servir(socket));
            } catch (IOException e) {
                if (!tcp.isClosed()) System.err.println("TCP • " + e.getMessage());
            }
        }
    }

    private void servir(Socket socket) {
        try (socket) {
            socket.setSoTimeout(2500);
            BufferedReader entree = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            Signal signal = Signal.lire(entree.readLine());
            Reponse reponse = gestion.traiter(signal);
            PrintWriter sortie = new PrintWriter(socket.getOutputStream(), true, UTF_8);
            sortie.println(reponse.encoder());
        } catch (IOException | RuntimeException e) {
            System.err.println("Échange TCP interrompu • " + e.getMessage());
        }
    }

    @Override public void close() throws IOException {
        surveillance.shutdownNow();
        if (udp != null) udp.close();
        if (tcp != null) tcp.close();
        clients.shutdownNow();
        if (registre != null) UnicastRemoteObject.unexportObject(registre, true);
        if (publie) UnicastRemoteObject.unexportObject(gestion, true);
    }

    public static void main(String[] args) throws IOException {
        Serveur serveur = new Serveur(new Configuration(), Path.of("donnees/journal.tsv"));
        try {
            serveur.demarrer();
        } catch (IOException e) {
            serveur.close();
            throw e;
        }
    }
}
