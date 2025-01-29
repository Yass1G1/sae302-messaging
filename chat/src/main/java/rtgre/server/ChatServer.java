package rtgre.server;

import org.json.JSONException;
import org.json.JSONObject;
import rtgre.chat.ChatApplication;
import rtgre.chat.ChatController;
import rtgre.chat.net.ChatClient;
import rtgre.modeles.*;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Vector;
import java.util.logging.Logger;

/**
 * Programme serveur qui renvoie les chaines de caractères lues jusqu'à recevoir le message "fin"
 */
public class ChatServer {

    private static final Logger LOGGER = Logger.getLogger(ChatServer.class.getCanonicalName());
    private Vector<ChatClientHandler> clientList;

    private PostVector postList;
    public PostVector getPostList() {
        return this.postList;
    }

    private ContactMap contactMap;
    public ContactMap getContactMap() {
        return this.contactMap;
    }

    private Room currentRoom;
    public Room getCurrentRoom() { return this.currentRoom; }

    /**
     * Socket passif en écoute
     */
    private ServerSocket passiveSock;
    public ServerSocket getPassiveSock() { return this.passiveSock; }

    private RoomMap roomMap;
    public RoomMap getRoomMap() { return this.roomMap; }

    public static void main(String[] args) throws IOException {
        ChatServer server = new ChatServer(2024);
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        //daisyConnect(); // check daisy connect for simultaneous connection
        server.acceptClients();
    }

    public ChatServer(int port) throws IOException {
        passiveSock = new ServerSocket(port);
        LOGGER.info("Serveur en écoute " + passiveSock);
        clientList = new Vector<>();

        contactMap = new ContactMap();
        contactMap.loadDefaultContacts();

        postList = new PostVector();

        roomMap = new RoomMap();
        roomMap.loadDefaultRooms();
    }

    /** Temporaire : connecte daisy pour test */
    public static void daisyConnect() throws IOException {
        ChatClient client = new ChatClient("localhost", 2024, null);
        client.sendAuthEvent(new Contact("daisy", null));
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
                break;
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
        clientList.add(client);
        if (clientList.size() == 1) {
            LOGGER.info("Ajout du client [%s] dans la liste (%d client connecté)"
                    .formatted(client.getIpPort(), clientList.size()));
        } else {
            LOGGER.info("Ajout du client [%s] dans la liste (%d clients connectés)"
                    .formatted(client.getIpPort(), clientList.size()));
        }
        Thread evtReceive = new Thread(client::eventReceiveLoop);
        evtReceive.setDaemon(true);
        evtReceive.start();
    }

    /**
     * Retire {@code client} de la liste des clients connectés {@link #clientList}
     * @param client client à retirer de la liste {@link #clientList}
     */
    public void removeClient(ChatClientHandler client) {
        if (clientList.remove(client)) {
            LOGGER.fine("Client [%s] retiré de la liste (%d clients connectés)"
                    .formatted(client.getIpPort(), clientList.size()));
        } else {
            LOGGER.warning("Client [%s] non trouvé dans la liste".formatted(client.getIpPort()));
        }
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
    public synchronized ChatClientHandler findClient(Contact contact) {
        if (contact == null) {
            LOGGER.warning("Contact est null");
            return null;
        } else if (contactMap.size() != clientList.size()) { // fake contact doesn't have client assigned
            return clientList.get(clientList.size() - 1);
        }
        for (ChatClientHandler client : clientList) {
            if (client.getLogin() != null && client.getLogin().equals(contact.getLogin())) {
                return client;
            }
        }
        LOGGER.warning("No client found for contact : " + contact.getLogin());
        return null;

    }

    /**
     * Envoi via le réseau un évènement à un contact donné (sous réserve qu'il soit connecté)
     * @param contact contact-destintaire
     * @param event évènement à envoyer
     */
    public synchronized void sendEventToContact(Contact contact, Event event) {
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
            LOGGER.info("Cannot send event to contact : contact doesn\'t exist");
        }
    }

    public synchronized void sendEventToAllContacts(Event event) {
        String eventStr = event.toString();
        for (Contact contact : contactMap.values()) { // this + findClient()'s logic explain why riri get 10x "CONT"...
            ChatClientHandler client = findClient(contact);
            try {
                //if (client != null) {
                    client.send(eventStr);
                //}
            } catch (IOException e) {
                LOGGER.severe("Cannot send event to all client = " + client.getIpPort() + " closed");
            }
        }
    }

    /**
     * Gestion du dialogue avec un client TCP
     */
    public class ChatClientHandler {

        private static final Logger LOGGER = Logger.getLogger(ChatServer.class.getCanonicalName());

        private String login;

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
            this.out = new PrintStream(os, true, StandardCharsets.UTF_8);
            this.in = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8), 2048);
        }

        public String getIpPort() {
            return ipPort;
        }

        // external help needed (synchronized) because multiple client not allowed
        public synchronized void send(String message) throws IOException {
            LOGGER.finest("send: %s".formatted(message));
            out.println(message);
            if (out.checkError()) {
                throw new IOException("Output stream error");
            }
        }

        public synchronized String receive() throws IOException {
            if (sock.isClosed()) { throw new IOException("Socket is closed"); }
            String message = in.readLine();
            if (message == null) {
                throw new IOException("End of the stream has been reached");
            }
            LOGGER.finest("receive: %s".formatted(message));
            return message;
        }

         public void eventReceiveLoop() {
            LOGGER.info("Boucle de réception d'évènement");
            String strEvent;
            try {
                do {
                    strEvent = this.receive();
                    LOGGER.info("[%s] Réception de : %s".formatted(ipPort, strEvent));
                } while(handleEvent(strEvent));
            } catch (IOException e) {
                LOGGER.severe(e.toString());
            }
            LOGGER.info("handleEvent False : closin connection");
            close();

        }

        public boolean handleEvent(String jsonEvent) throws JSONException, IllegalStateException {

            // Instance an Event out of jsonEvent
            Event event = Event.fromJson(jsonEvent);
            // Get message type (AUTH, QUIT etc...)
            String messageType = event.getType();
            // Get message content
            JSONObject content =  event.getContent();

            if (messageType.equals(Event.AUTH)) {
                doLogin(content);
                return true;
            }
            else if (messageType.equals(Event.LIST_CONTACTS)) {
                doListContacts(content);
                return true;
            }
            else if (messageType.equals(Event.MESG)) {
                    // Room
                if (content.getString("to").contains("#")) {
                    doMessageRoom(content);
                } else {
                    // Private Contact
                    doMessage(content);
                }
                return true;
            }
            else if (messageType.equals(Event.LIST_POSTS)) {
                doListPosts(content);
                return true;
            }
            else if (messageType.equals(Event.LIST_ROOMS)) {
                doListRooms(content);
                return true;
            }
            else if (messageType.equals(Event.QUIT)) {
                doQuit(content);
                return false;
            }
            return false;
        }


        public void doListRooms(JSONObject content) {
            String login = content.getString("login");
            for (Room room : roomMap.values()) {
                if (room.getLoginSet() == null || room.getLoginSet().contains(login)) {
                    sendEventToContact(contactMap.get(login), new Event(Event.ROOM, room.toJsonObject()));
                }
            }
        }

        public void doQuit(JSONObject content) {
            String login = content.getString("login");
            contactMap.get(login).setConnected(false);
            removeClient(this);
            LOGGER.info("Login \"" + login + "\" successfully disconnected !");
            sendEventToAllContacts(new Event(Event.CONT, contactMap.get(login).toJsonObject()));
        }

        /**
         * Renvoi la liste des posts lié à un salon ou à un contact
         * @param content le contact/salon pour lequel les messages doivent être renvoyé
         * @throws IllegalStateException si le salon/contact n'existe pas/n'a pas pu être trouvé
         */
        public void doListPosts(JSONObject content) throws IllegalStateException{
            String to = content.getString("select");
            if (to.startsWith("#")) { // Room
                if (!roomMap.containsKey(to)) { // Room not in roomlist
                    throw new IllegalStateException("The selected room \"" + to + "\" does not exist");
                }
            } else if (!contactMap.containsKey(to)) { // Contact not found
                throw new IllegalStateException("Contact " + content.getString("select") + " not found");
            }
            LOGGER.info("Got in right listpost");
            Vector<Post> sincePostList = postList.getPostsSince(content.getLong("since"));
            for (Post post : sincePostList) {
                if (post.getTo().equals(content.getString("select"))) {
                    Event postEvt = new Event(Event.POST, post.toJsonObject());
                    // won't work if multiple client connected BUT can't find anyway to retreive contact out of client
                    sendEventToContact(contactMap.get(post.getFrom()), postEvt);
                }
            }
        }

        public void doMessageRoom(JSONObject content) {
            String roomName = content.getString("to");
            String from = this.getLogin();
            Room room = roomMap.get(roomName);

            if (room.getLoginSet() != null) {
                if (!room.getLoginSet().contains(from)) {
                    LOGGER.warning("User : " + from + " not authorized to post in this room");
                }
            } else {
                Post post = new Post(from, roomName, content.getString("body"));
                Event postEvt = new Event(Event.POST, post.toJsonObject());
                sendEventToContact(contactMap.get(from), postEvt);
                try {
                    send(postEvt.toJson());
                } catch (IOException e) {
                    LOGGER.severe("Cannot send room post event.");
                    return;
                }
                postList.add(post);
            }
        }

        public void doMessage(JSONObject content) throws JSONException, IllegalStateException {
            String to = content.getString("to");
            String from = findClient(contactMap.get(to)).getLogin();
            if (!contactMap.containsKey(to) || from.equals(to)) {
                throw new IllegalStateException("Contact not authorized or sent msg to himself");
            } else {
                Post post = new Post(from, to, content.getString("body"));
                Event postEvt = new Event(Event.POST, post.toJsonObject());
                sendEventToContact(contactMap.get(to), postEvt);
                sendEventToContact(contactMap.get(from), postEvt);
                postList.add(post);
            }
        }

        public synchronized void doListContacts(JSONObject content) throws JSONException, IllegalStateException {
            for (Contact contact : getContactMap().values()) {
                if (!content.getString("login").equals(contact.getLogin())) { // avoid sending his information to  himself
                    Event cont = new Event(Event.CONT, contact.toJsonObject());
                    File banque = new File(Objects.requireNonNull(ChatController.class.getResource("banque_avatars.png")).getFile());
                    sendEventToContact(Contact.fromJSON(content, banque), cont);
                }
            }
        }

        public void doLogin(JSONObject content) throws IllegalStateException, JSONException {
            String login = content.getString("login");

            if (login.isEmpty()) { // no login passed in JSON event
                throw new JSONException("No login given !");
            }
            else if (!(contactMap.containsKey(login)) || contactMap.get(login).isConnected()) { // login already present in ContactMap
                // sendEventToAllContacts(new Event("SHUT", null));
                throw new IllegalStateException(login + " : Login not authorized or already connected !");
            }
            this.setLogin(login);
            contactMap.get(login).setConnected(true);
            LOGGER.info("Login \"" + login + "\" successfully connected !");
            sendEventToAllContacts(new Event(Event.CONT, contactMap.get(login).toJsonObject()));
        }

        public void close()  {
            removeClient(this);
            try {
                ChatServer.this.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        public String getLogin() {
            return this.login;
        }

        public void setLogin(String login) {
            this.login = login;
        }
    }
}