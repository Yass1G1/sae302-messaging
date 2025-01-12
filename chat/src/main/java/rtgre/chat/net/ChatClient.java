package rtgre.chat.net;

import rtgre.chat.ChatApplication;
import rtgre.chat.ChatController;

import java.io.IOException;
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

    public void receiveLoop() {
        LOGGER.info("Boucle de réception de messages...");
        connected = true;
        try {
            while (connected) {
                String message = this.receive();
                LOGGER.info("Réception: " + message);
            }
        } catch (IOException e) {
            LOGGER.severe("[%s] %s".formatted(ipPort, e));
            connected = false;
        }
        close();
    }

    public Logger getLogger() {
        return LOGGER;
    }
}
