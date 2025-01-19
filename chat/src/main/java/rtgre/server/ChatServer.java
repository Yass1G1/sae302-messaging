package rtgre.server;

import org.json.JSONException;
import org.json.JSONObject;
import rtgre.modeles.Contact;
import rtgre.modeles.ContactMap;
import rtgre.modeles.Event;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Vector;
import java.util.logging.Logger;

/**
 * Programme serveur qui renvoie les chaines de caractères lues jusqu'à recevoir le message "fin"
 */
public class ChatServer {

    private static final Logger LOGGER = Logger.getLogger(ChatServer.class.getCanonicalName());
    private Vector<ChatClientHandler> clientList;

    private ContactMap contactMap;
    public ContactMap getContactMap() {
        return contactMap;
    }
    /**
     * Socket passif en écoute
     */
    private ServerSocket passiveSock;

    public static void main(String[] args) throws IOException {
        ChatServer server = new ChatServer(2024);
        server.acceptClients();
    }

    public ChatServer(int port) throws IOException {
        passiveSock = new ServerSocket(port);
        LOGGER.info("Serveur en écoute " + passiveSock);
        clientList = new Vector<>();
        contactMap = new ContactMap();
        contactMap.loadDefaultContacts();
    }

    /**
     * Boucle d'attente des clients
     */
    public void acceptClients() {
        int clientCounter = 1;
        while (true) {
            try {
                LOGGER.info("Attente du client n°%02d".formatted(clientCounter));
                Socket sock = passiveSock.accept();
                LOGGER.info("[%s:%d] Connexion établie (client n°%02d)"
                        .formatted(sock.getInetAddress().getHostAddress(), sock.getPort(), clientCounter));
                handleNewClient(sock);
            } catch (IOException e) {
                LOGGER.severe(e.toString());
            }
            clientCounter++;
        }
    }

    /**
     * Prise en charge d'un nouveau client
     *
     * @param sock socket connecté au client
     * @throws IOException
     */
    private void handleNewClient(Socket sock) throws IOException {
        ChatClientHandler client = new ChatClientHandler(sock);
        client.eventReceiveLoop();
        this.clientList.add(client);
        if (clientList.size() == 1) {
            LOGGER.info("Ajout du client [%s] dans la liste (%d client connecté)"
                    .formatted(client.getIpPort(), clientList.size()));
        } else {
            LOGGER.info("Ajout du client [%s] dans la liste (%d clients connectés)"
                    .formatted(client.getIpPort(), clientList.size()));
        }
    }

    /**
     * Retire {@code client} de la liste des clients connectés {@link #clientList}
     * @param client client à retirer de la liste {@link #clientList}
     */
    public void removeClient(ChatClientHandler client) {
        this.clientList.remove(client);
        LOGGER.fine("Client [%s] retiré de la liste (%d clients connectés)"
                .formatted(client.getIpPort(), clientList.size()));
    }

    public ServerSocket getPassiveSocket() {
        return passiveSock;
    }

    public Vector<ChatClientHandler> getClientList() {
        return clientList;
    }

    public void close() throws IOException {
        passiveSock.close();
    }

    /**
     * Renvoi le client de connexion ChatClientHandler associé à un contact
     * @param contact contact-destinataire sous la forme d'un objet "contact"
     * @return client de connexion sous la forme "client"
     */
    public ChatClientHandler findClient(Contact contact) {
        ChatClientHandler client = null;
        int index = 0;
        for (Contact contact1 : this.contactMap.values()) {
           if (contact1.equals(contact)) {
               break;
           }
           index++;
        }
        client = this.clientList.get(index);
        return client;
    }

    /**
     * Envoi via le réseau un évènement à un contact donné (sous réserve qu'il soit connecté)
     * @param contact contact-destintaire
     * @param event évènement à envoyer
     */
    public void sendEventToContact(Contact contact, Event event) {
        ChatClientHandler client = findClient(contact);
        if (client != null) {
            String eventStr = event.toString();
            try {
                client.send(eventStr);
            } catch (IOException e) {
                LOGGER.severe(e.toString());
                LOGGER.severe("Connection with client = " + client.getIpPort() + " closed");
                client.close();
            }
        } else {
            LOGGER.info("Cannot send event to contact : contact doesn't exist");
        }
    }

    public void sendEventToAllContacts(Event event) {
        String eventStr = event.toString();
        for (ChatClientHandler client : this.clientList) {
            try {
                client.send(eventStr);
            } catch (IOException e) {
                LOGGER.severe(e.toString() + "for client : " + client.getIpPort());
            }
        }
    }

    /**
     * Gestion du dialogue avec un client TCP
     */
    public class ChatClientHandler {

        private static final Logger LOGGER = Logger.getLogger(ChatServer.class.getCanonicalName());

        public static final String END_MESSAGE = "fin";
        /**
         * Socket connecté au client
         */
        private Socket sock;
        /**
         * Flux de caractères en sortie
         */
        private PrintStream out;
        /**
         * Flux de caractères en entrée
         */
        private BufferedReader in;
        /**
         * Chaine de caractères "ip:port" du client
         */
        private String ipPort;

        /**
         * Initialise les attributs {@link #sock} (socket connecté au client),
         * {@link #out} (flux de caractères UTF-8 en sortie) et
         * {@link #in} (flux de caractères UTF-8 en entrée).
         *
         * @param sock socket connecté au client
         * @throws IOException
         */
        public ChatClientHandler(Socket sock) throws IOException {
            this.ipPort = "%s:%d".formatted(sock.getInetAddress().getHostAddress(), sock.getPort());
            this.sock = sock;
            OutputStream os = sock.getOutputStream();
            InputStream is = sock.getInputStream();
            out = new PrintStream(os, true, StandardCharsets.UTF_8);
            in = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8), 2048);
        }

        public String getIpPort() {
            return ipPort;
        }

        public void send(String message) throws IOException {
            LOGGER.finest("send: %s".formatted(message));
            out.println(message);
            if (out.checkError()) {
                throw new IOException("Output stream error");
            }
        }

        public String receive() throws IOException {
            String message = in.readLine();
            LOGGER.finest("receive: %s".formatted(message));
            if (message == null) {
                throw new IOException("End of the stream has been reached");
            }
            return message;
        }

        /**
         * Boucle écho : renvoie tous les messages reçus.
         */
        public void echoLoop() throws IOException {
            try {
                String message = null;
                while (!END_MESSAGE.equals(message)) {
                    message = this.receive();
                    LOGGER.info("[%s] Réception de : %s".formatted(ipPort, message));
                    LOGGER.info("[%s] Envoi de : %s".formatted( ipPort, message));
                    send(message);
                }
            } catch (IOException e) {
                LOGGER.severe("[%s] %s".formatted(ipPort, e));
            }
            sock.close();
        }

        public void eventReceiveLoop() throws IOException {
            try {
                String strEvent = null;
                do {
                    strEvent = this.receive();
                    LOGGER.info("[%s] Réception de : %s".formatted(ipPort, strEvent));
                }
                while (!(handleEvent(strEvent)));
            } catch (IOException e) {
                LOGGER.severe("[%s] %s".formatted(ipPort, e));
            }
            sock.close();
        }

        public boolean handleEvent(String jsonEvent) throws JSONException, IllegalStateException {
            Event event = Event.fromJson(jsonEvent); // Instance an Event out of jsonEvent
            JSONObject content =  event.getContent(); // Get message content
            String messageType = event.getType(); // Get message type (AUTH, QUIT etc...)

            if (messageType.equals(Event.AUTH)) {
                doLogin(content);
                return true;
            }
            return false;
        }

        public void doLogin(JSONObject content) throws IllegalStateException, JSONException {
            String login = content.getString("login");

            if (login.isEmpty()) { // no login passed in JSON event
                throw new JSONException("No login given !");
            }
            else if (!(contactMap.containsKey(login)) || contactMap.get(login).isConnected()) { // login already present in ContactMap
                // sendEventToAllContacts(new Event("SHUT", null));
                throw new IllegalStateException("Login not authorized or already connected !");
            }
            else { // modify connected state by replacing whole contact
                contactMap.get(login).setConnected(true);
                // Contact old = contactMap.get(login);
                // Contact newest = new Contact(login, old.getAvatar());
                // newest.setConnected(true);
                // contactMap.replace(login, old, newest);

                sendEventToAllContacts(new Event(Event.CONT, contactMap.get(login).toJsonObject()));
            }
        }

        public void close() {
            removeClient(this);
        }
    }
}