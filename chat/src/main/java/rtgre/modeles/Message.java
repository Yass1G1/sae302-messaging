package rtgre.modeles;

import org.json.JSONObject;

public class Message {
    protected String to;
    protected String body;

    public Message(String to, String body) {
        this.to = to;
        this.body = body;
    }

    public String getTo() {
        return to;
    }

    public String getBody() {
        return body;
    }

    @Override
    public String toString() {
        return "Message{to=" + getTo() + ", body=" + getBody() + "}";
    }

    public JSONObject toJsonObject() {
        JSONObject obj = new JSONObject();
        obj.put("to", getTo());
        obj.put("body", getBody());
        return obj;
    }

    public String toJson() {
        return toJsonObject().toString();
    }

    public static Message fromJson(JSONObject json) {
        return new Message(json.getString("to"), json.getString("body"));
    }
}
