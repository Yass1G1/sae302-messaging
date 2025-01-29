package rtgre.chat.net;

import javafx.application.Platform;
import org.json.JSONObject;
import rtgre.chat.ChatApplication;
import rtgre.chat.ChatController;
import rtgre.modeles.Contact;
import rtgre.modeles.Event;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.logging.Logger;

import static rtgre.chat.ChatApplication.LOGGER;

public class ChatClient extends ClientTCP {

    private final ChatController listener;

    /**
     * Le constructeur ouvre la connexion TCP au serveur <code>host:port</code>
     * et récupère les flux de caractères en entrée {@link #in} et sortie {@link #out}
     *
     * @param host IP ou nom de domaine du serveur
     * @param port port d'écoute du serveur
     * @throws IOException
     */
    public ChatClient(String host, int port, ChatController listener) throws IOException {
        super(host, port);
        this.listener = listener;
    }

    /**
     * Boucle de réception de message
     */
    @Override
    public void receiveLoop() {
        LOGGER.info("Boucle de réception de messages...");
        try {
            while (this.connected) {
                String message = this.receive();
                LOGGER.info("Réception: " + message);
                if (END_MESSAGE.equals(message)) {
                    break;
                } else if (message.startsWith("{") && listener != null) {
                    Platform.runLater(() -> listener.handleEvent(Event.fromJson(message)));
                } else {
                    LOGGER.severe("Event does not start with \'{\' or listener is null");
                }
            }
            LOGGER.info("Boucle de réception de message fermée.");
            close();
        } catch (IOException e) {
            LOGGER.severe("[%s] %s".formatted(ipPort, e));
            connected = false;
        }
    }

    /**
     * Envoi un évènement sous la forme sérialisée en JSON
     *
     * @param event évènement sous la forme d'un objet "Event"
     */
    public void sendEvent(Event event) {
        try {
            String eventString = event.toString();
            LOGGER.info(BLUE + "Envoi: " + eventString + RST);
            this.send(eventString);
        }
        catch (IOException e) {
            LOGGER.severe(e.toString());
        }
    }

    /**
     * Envoi une demande d'authentification au serveur
     *
     * @param contact information du client à connecter
     */
    public void sendAuthEvent(Contact contact) {
        JSONObject content = new JSONObject();
        content.put("login", contact.getLogin());
        Event authEvent = new Event(Event.AUTH, content);
        sendEvent(authEvent);
    }

    public void sendListPostsEvent(long since, String select) {
        JSONObject content = new JSONObject();
        content.put("since", since);
        content.put("select", select);
        Event listPostEvt = new Event(Event.LIST_POSTS, content);
        sendEvent(listPostEvt);
    }

    //public void sendJoinEvent()

    public void sendQuitEvent(Contact contact) {
        JSONObject content = new JSONObject();
        content.put("login", contact.getLogin());
        Event quitEvt = new Event(Event.QUIT, content);
        sendEvent(quitEvt);
    }

    /**
     * Retourne l'objet de journalisation
     * @return LOGGER l'objet de journalisation
     */
    public Logger getLogger() {
        return LOGGER;
    }
}
