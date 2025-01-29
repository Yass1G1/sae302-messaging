package rtgre.modeles;

import org.json.JSONObject;

import java.util.HashSet;
import java.util.Objects;

public class Room {

    protected String roomName;
    protected HashSet<String> loginSet;
    //private UnreadCount unreadCount;
    //public UnreadCount getUnreadCount() { return this.unreadCount; }

    public String getRoomName() {
        return this.roomName;
    }

    public HashSet<String> getLoginSet() {
        return this.loginSet;
    }

    public Room(String roomName) {
        this.roomName = roomName;
        //this.unreadCount = new UnreadCount();
    }

    public String abbreviation() {
        return this.roomName.substring(2); // on évite le "#"
    }

    @Override
    public String toString() {
        return this.roomName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Room room = (Room) o;
        return Objects.equals(roomName, room.roomName) && Objects.equals(loginSet, room.loginSet);
    }

    public void add(String login) {
        loginSet.add(login);
    }

    public JSONObject toJsonObject() {
        JSONObject obj = new JSONObject();
        obj.put("roomName", roomName);
        obj.put("loginSet", loginSet);
        return obj;
    }

    public String toJson() {
        return toJsonObject().toString();
    }

    public static Room fromJson(JSONObject jsonObject) {
        return new Room(jsonObject.getString("roomName"));
    }

}
