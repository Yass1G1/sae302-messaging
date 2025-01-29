package rtgre.modeles;

import org.json.JSONObject;

import java.util.TreeMap;

public class RoomMap extends TreeMap<String, Room> {

    /**
     * Ajoute un salon à cet annuaire de salons
     * @param room Un salon sous forme d'instance de "Room"
     */
    public void add(Room room) {
        this.put(room.getRoomName(), room);
    }

    public void loadDefaultRooms() {
        this.add(new Room("#all"));
        this.add(new Room("#juniors"));
        this.add(new Room("#ducks"));
        this.add(new Room("#mice"));
    }
}
