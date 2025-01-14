package rtgre.modeles;

import java.util.TreeMap;

public class ContactMap extends TreeMap<String, Contact> {

    public void add(Contact c) {
        this.put(c.getLogin(), c); // only "this." cuz we extend from class that already declared constructor
    }

    public void loadDefaultContacts() {
        this.add(new Contact("mickey", null));
        this.add(new Contact("minnie", null));
        this.add(new Contact("dingo", null));
        this.add(new Contact("riri", null));
        this.add(new Contact("fifi", null));
        this.add(new Contact("loulou", null));
        this.add(new Contact("donald", null));
        this.add(new Contact("daisy", null));
        this.add(new Contact("picsou", null));
    }
}
