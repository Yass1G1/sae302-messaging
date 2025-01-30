package rtgre.modeles;

import org.json.JSONException;
import org.json.JSONObject;

public class Event {

    public static final String AUTH = "AUTH";
    public static final String QUIT = "QUIT";
    public static final String MESG = "MESG";
    public static final String JOIN = "JOIN";
    public static final String POST = "POST";
    public static final String CONT = "CONT";
    public static final String LIST_ROOMS = "LSTR";
    public static final String ROOM = "ROOM";
    public static final String LIST_CONTACTS = "LSTC";
    public static final String LIST_POSTS = "LSTP";
    public static final String SYSTEM = "SYST";

    private final String type;
    private final JSONObject content;

    public Event(String type, JSONObject content) {
        this.type = type;
        this.content = content;
    }

    public JSONObject getContent() {
        return this.content;
    }

    public String getType() {
        return this.type;
    }

    @Override
    public String toString() {
        return "{\"type\":" + type +
                ",\"content\":" + content + "}";
    }

    public JSONObject toJsonObject() {
        JSONObject obj = new JSONObject();
        obj.put("type", type);
        obj.put("content", content);
        return obj;
    }

    public String toJson() {
        return toJsonObject().toString();
    }

    /**
     * Instance et retourne un évènement crée à partir d'un chaine de caractère sérialisée en json
     *
     * @param json l'évènement sous forme de chaine de caractère séralisé en json
     * @return l'évènement sous la forme d'une instance d'Event
     * @throws JSONException
     */
    public static Event fromJson(String json) throws JSONException {
        JSONObject obj = new JSONObject(json); // put in JSONObject first
        String type = obj.getString("type"); // retreive type from it
        JSONObject content = obj.getJSONObject("content"); // retrieve content
        return new Event(type, content);
    }


}
