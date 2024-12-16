package rtgre.modeles;

import java.util.TreeMap;

public class ContactMap extends TreeMap<String, Contact> {

    public void add(Contact c) {
        this.put(c.getLogin(), c); // only "this." cuz we extend from class that already declared constructor
    }
}
