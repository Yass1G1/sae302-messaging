package rtgre.modeles;

import rtgre.chat.ChatController;

import java.io.File;
import java.util.Objects;
import java.util.TreeMap;

public class ContactMap extends TreeMap<String, Contact> {

    public void add(Contact c) {
        this.put(c.getLogin(), c); // only "this." cuz we extend from class that already declared constructor
    }

    public void loadDefaultContacts() {
        File banque = new File(Objects.requireNonNull(ChatController.class.getResource("banque_avatars.png")).getFile());
        this.add(new Contact("mickey", false, banque));
        this.add(new Contact("minnie", false, banque));
        this.add(new Contact("dingo", false, banque));
        this.add(new Contact("riri", false, banque));
        this.add(new Contact("fifi", false, banque));
        this.add(new Contact("loulou", false, banque));
        this.add(new Contact("donald", false, banque));
        this.add(new Contact("daisy", false, banque));
        this.add(new Contact("picsou", false, banque));
    }
}
