package rtgre.chat.modeles;
import java.awt.Image;

public class Contact {
    protected String login;
    protected Image avatar;
    protected boolean connected;
    protected String currentRoom;

    public Contact(String login, Image avatar) {
        this.login = login;
        this.avatar = avatar;
    }

    public String getLogin() {
        return this.login;
    }

    public boolean isConnected() {
        return connected;
    }

    @Override
    public String toString() {
        return "@" + this.login;
    }

    public void setConnected(boolean connected) {
        this.connected = true;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true; // même objet dans la définition
        if (obj == null || getClass() != obj.getClass()) return false; // classe différentes
        Contact contact = (Contact) obj; // transtypage pour pouvoir comparer les logins
        return login.equals(((Contact) obj).login);
    }
}
