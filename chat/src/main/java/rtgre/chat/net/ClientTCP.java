package rtgre.chat.net;

import rtgre.chat.ChatApplication;

import java.io.*;
import java.net.ConnectException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

import static rtgre.chat.ChatApplication.LOGGER;

/**
 * Client TCP: envoie des chaines de caractères à un serveur et lit les chaines en retour.
 * <p>
 * Serveur netcat à lancer en face : <code>nc -k -l -p 2024 -v</code>
 */
public class ClientTCP {

    public static final String RED = "\u001b[31m";
    public static final String BLUE = "\u001b[34m";
    public static final String RST = "\u001b[0m";
    public static final String END_MESSAGE = "fin";

    public static void main(String[] args) throws Exception {
        ClientTCP client = new ClientTCP("localhost", 2024);
        Thread receive = new Thread(client::receiveLoop);
        Thread send = new Thread(client::sendLoop);
        receive.setDaemon(true);
        // don't add send.setDaemon(true) otherwise close instantly
        receive.start();
        send.start();
    }

    /**
     * Socket connecté au serveur
     */
    protected Socket sock;

    /**
     * Flux de caractères UTF-8 en sortie
     */
    protected PrintStream out;

    /**
     * Flux de caractères UTF-8 en entrée
     */
    protected BufferedReader in;

    /**
     * Chaine de caractères "ip:port" du client
     */
    protected String ipPort;

    /**
     * Etat de connexion du client
     */
    protected boolean connected;

    public boolean isConnected() {
        return connected;
    }

    /**
     * Le constructeur ouvre la connexion TCP au serveur <code>host:port</code>
     * et récupère les flux de caractères en entrée {@link #in} et sortie {@link #out}
     *
     * @param host IP ou nom de domaine du serveur
     * @param port port d'écoute du serveur
     * @throws IOException
     */
    public ClientTCP(String host, int port) throws IOException {
        System.out.printf("Connexion à [%s:%d]%n", host, port);
        try {
            sock = new Socket(host, port);
            ipPort = "%s:%d".formatted(sock.getLocalAddress().getHostAddress(), sock.getLocalPort());
            LOGGER.info("[%s] Connexion établie vers [%s:%d]".formatted(ipPort, host, port));

            LOGGER.fine("[%s] Recuperation des flux d'octets en entree et sortie".formatted(ipPort));
            OutputStream os = sock.getOutputStream();
            InputStream is = sock.getInputStream();
            LOGGER.fine("[%s] Conversion flux d'octets en flux de caractères UTF-8".formatted(ipPort));
            out = new PrintStream(os, true, StandardCharsets.UTF_8);
            in = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8), 2048);

            connected = true;
        } catch (ConnectException e) {
            LOGGER.severe(e.getMessage() + " ; Server not found or can\'t connect ");
            connected = false;
        }

    }

    /**
     * Quand {@code connected} passe à <code>false</code>, on termine les boucles d'émission et de réception
     */
    /*...*/
    public void sendLoop() {
        System.out.println(BLUE + "Boucle d'envoi de messages..." + RST);
        BufferedReader stdIn = new BufferedReader(new InputStreamReader(System.in));
        connected = true;
        try {
            while (connected) {
                System.out.println(BLUE + "Votre message (\"fin\" pour terminer) : " + RST);
                String message = stdIn.readLine();
                if (message == null) { // fin du flux stdIn
                    message = END_MESSAGE;
                }
                System.out.println(BLUE + "Envoi: " + message + RST);
                this.send(message);
                if (END_MESSAGE.equals(message)) {
                    connected = false;
                }
            }
        } catch (IOException e) {
            LOGGER.severe(e.toString());
            connected = false;
        }
    }

    public void receiveLoop() {
        if (!connected || in == null) {
            LOGGER.severe("Cannot establish connection or null in-stream. Closing loop...");
        }
        System.out.println(RED + "Boucle de réception de messages..." + RST);
        try {
            while (connected) {
                String message = this.receive();
                System.out.println(RED + "Réception: " + message + RST);
            }
        } catch (IOException e) {
            LOGGER.severe("[%s] %s".formatted(ipPort, e));
            connected = false;
        }
    }

    /**
     * Envoie une chaine de caractères
     *
     * @param message chaine de caractères à transmettre
     * @throws IOException lorsqu'une erreur sur le flux de sortie est détectée
     */
    public void send(String message) throws IOException {
        LOGGER.finest("send: %s".formatted(message));
        out.println(message);
        if (out.checkError()) {
            throw new IOException("Output stream error");
        }
    }

    /**
     * Attente d'une chaine de caractères en entrée.
     *
     * @return chaine de caractères reçue
     * @throws IOException lorsque la fin du flux est atteinte
     */
    public String receive() throws IOException {
        String message = in.readLine();
        LOGGER.finest("receive: %s".formatted(message));
        if (message == null) {
            throw new IOException("End of the stream has been reached");
        }
        return message;
    }

    /**
     * Fermeture de la connexion TCP
     */
    public void close() {
        LOGGER.info("[%s] Fermeture de la connexion".formatted(ipPort));
        try {
            sock.close();
            connected = false;
        } catch (IOException e) {
            LOGGER.finest("[%s] %s".formatted(ipPort, e));
        }
    }
}