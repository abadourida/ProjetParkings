package parking.agent;

import parking.commun.*;
import parking.commun.Protocole.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

public final class Agent implements AutoCloseable {
    private final Configuration config;
    private final Capteurs capteurs;
    private final InetAddress serveur;
    private final DatagramSocket udp;
    private final BlockingQueue<Signal> mouvements = new ArrayBlockingQueue<>(1);
    private final ScheduledExecutorService simulation = Executors.newSingleThreadScheduledExecutor();
    private final ScheduledExecutorService emission = Executors.newSingleThreadScheduledExecutor();
    private final Thread tcp = new Thread(this::envoyerSignaux, "emission-tcp");
    private volatile long reprise;
    private long tours;

    public Agent(Configuration config, String id) throws IOException {
        this.config = config;
        if (!config.sites.containsKey(id)) throw new IllegalArgumentException("Parking inconnu " + id);
        capteurs = new Capteurs(config.sites.get(id));
        serveur = InetAddress.getByName(config.hote);
        udp = new DatagramSocket();
    }

    public void demarrer() {
        emission.scheduleWithFixedDelay(this::envoyerEtat, 0, config.periodeUdp, MILLISECONDS);
        simulation.schedule(() -> mouvements.offer(capteurs.simuler(false)), 80, MILLISECONDS);
        simulation.scheduleWithFixedDelay(() -> {
            if (!enPause()) {
                boolean anomalie = config.anomalie > 0 && ++tours % config.anomalie == 0;
                mouvements.offer(capteurs.simuler(anomalie));
            }
        }, config.simulation, config.simulation, MILLISECONDS);
        tcp.start();
    }

    public void interrompre(long dureeMs) {
        reprise = System.currentTimeMillis() + dureeMs;
        mouvements.clear();
        System.out.println("Pause des communications pendant " + dureeMs + " ms");
    }

    private boolean enPause() { return System.currentTimeMillis() < reprise; }

    private void envoyerEtat() {
        if (enPause()) return;
        Etat e = capteurs.etat();
        byte[] contenu = e.encoder().getBytes(UTF_8);
        try {
            udp.send(new DatagramPacket(contenu, contenu.length, serveur, config.udp));
            System.out.printf("%s UDP n°%d • %d libres sur %d%n", e.site(), e.numero(),
                    Donnees.compter(e.places(), 'L'), e.places().length());
        } catch (IOException erreur) {
            if (!udp.isClosed()) System.err.println("UDP • " + erreur.getMessage());
        }
    }

    private void envoyerSignaux() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Signal s = mouvements.take();
                if (enPause()) continue;
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(serveur, config.tcp), 2000);
                    socket.setSoTimeout(2500);
                    PrintWriter sortie = new PrintWriter(socket.getOutputStream(), true, UTF_8);
                    sortie.println(s.encoder());
                    BufferedReader entree = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
                    Reponse rep = Reponse.lire(entree.readLine());
                    capteurs.actualiser(rep);
                    System.out.printf("%s TCP • %s %d • %s%n", s.site(), s.type(), s.place(),
                            rep.accepte() ? "accepté" : "état resynchronisé");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("TCP • " + e.getMessage() + " • nouvel essai au prochain cycle");
            }
        }
    }

    @Override public void close() {
        simulation.shutdownNow();
        emission.shutdownNow();
        tcp.interrupt();
        udp.close();
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1 && args.length != 3)
            throw new IllegalArgumentException("Agent <id> [débutPauseMs duréePauseMs]");
        Agent agent = new Agent(new Configuration(), args[0]);
        if (args.length == 3) {
            long debut = Long.parseLong(args[1]), duree = Long.parseLong(args[2]);
            agent.simulation.schedule(() -> agent.interrompre(duree), debut, MILLISECONDS);
        }
        agent.demarrer();
    }
}
