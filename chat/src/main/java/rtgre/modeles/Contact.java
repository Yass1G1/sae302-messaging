package rtgre.modeles;
import javafx.embed.swing.SwingFXUtils;
import org.json.JSONObject;
import rtgre.chat.ChatApplication;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class Contact {
    protected String login;
    protected Image avatar;
    protected boolean connected;
    protected String currentRoom;

    public Contact(String login, Image avatar) {
        this.login = login;
        this.avatar = avatar;
    }

    public Contact(String login, boolean connected, File banque_avatars) {
        this.login = login;
        this.connected = connected;
        try {
            this.avatar = avatarFromLogin(banque_avatars, this.login);
        } catch (IOException e) {
            ChatApplication.LOGGER.info(this.login + " Error while parsing avatar file");
        }

    }

    public String getLogin() {
        return this.login;
    }

    public Image getAvatar() {
        return this.avatar;
    }
    public boolean isConnected() {
        return this.connected;
    }

    @Override
    public String toString() {
        return "@" + this.login;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true; // même objet dans la définition
        if (obj == null || getClass() != obj.getClass()) return false; // classe différentes
        Contact contact = (Contact) obj; // transtypage pour pouvoir comparer les logins
        return login.equals(((Contact) obj).login);
    }

    public int getUnreadCount() { return 1; }

    /**
     * Extrait, d'un fichier contenant 9 avatars, une seule image
     * en utilisant un hash du login pour choisir l'une des images parmi les 9.
     *
     * @param fichier   Un fichier contenant 9 avatars
     * @param login     Un login
     * @return          Une image parmi les 9
     * @throws IOException Si le fichier contenant les 9 avatars n'est pas lisible
     */
    public static BufferedImage avatarFromLogin(File fichier, String login) throws IOException {
        try {
            if (!(fichier == null)) {
                BufferedImage img = ImageIO.read(fichier);
                int width = img.getWidth() / 9;
                int height = img.getHeight();
                int n = Integer.remainderUnsigned(login.hashCode(), 9);
                return img.getSubimage(n*width, 0, width, height);
            } else {
                throw new IOException("File " + fichier + " doesn't exists");
            }
        } catch (IOException e) {
            ChatApplication.LOGGER.info(login + " Error while parsing avatar file");
            throw new IOException(e);
        }
    }

    public void setAvatarFromFile(File f) {
        try {
            this.avatar = ImageIO.read(f);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Renvoi l'objet JSON représentant un contact
     * @return jsonContact l'objet json associé au contact
     */
    public JSONObject toJsonObject() {
        JSONObject obj = new JSONObject();
        obj.put("login", this.login);
        obj.put("connected", this.connected);
        // obj.put("avatar", this.avatar);
        return obj;
    }

    /**
     * Renvoi la chaine de caractère sérialisant l'objet JSON représentant du contact
     * @return le contact JSON sérialisé sous forme de chaine de caractère
     */
    public String toJson() {
        JSONObject obj = toJsonObject();
        return "{\"login\":\"" + this.login + "\",\"connected\":" + this.connected + "}";
    }

    /**
     * Méthode de classe crée un contact et change son état en "connecté"
     *
     * @param jsonObject un contact modélisé sous forme d'objet JSON
     * @param banques_avatar un fichier contenant 9 avatars différents
     * @return
     */
    public static Contact fromJSON(JSONObject jsonObject, File banques_avatar) {
        if (!(jsonObject.has("avatar"))) {
            return new Contact(
                    jsonObject.getString("login"),
                    jsonObject.getBoolean("connected"),
                    banques_avatar
            );
        } else {
            Contact contact = new Contact(
                    jsonObject.getString("login"),
                    (Image) jsonObject.get("avatar")
            );
            contact.setConnected(jsonObject.getBoolean("connected"));
            return contact;
        }

    }
}
