package rtgre.modeles;

import org.json.JSONObject;

import java.util.Objects;
import java.util.UUID;

public class Post extends Message {

    protected UUID id;
    protected long timestamp;
    protected String from;

    public Post(UUID id, long timestamp, String from, String to, String body) {
        super(to, body);
        this.from = from;
        this.id = id;
        this.timestamp = timestamp;
    }
    public Post(String from, String to, String body) {
        super(to, body);
        this.from = from;
        this.timestamp = System.currentTimeMillis();
        this.id = UUID.randomUUID();
    }

    public Post(String from, Message message) {
        super(message.getTo(), message.getBody()); // super is designed to call parent's class constructor
        this.from = from;
    }

    public UUID getId() {
        return id;
    }

    public String getFrom() {
        return from;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return "Post{" +
                "id=" + id +
                ", timestamp=" + timestamp +
                ", from='" + from + '\'' +
                ", to='" + to + '\'' +
                ", body='" + body + '\'' +
                '}';
    }

    public JSONObject toJsonObject() {
        JSONObject obj = new JSONObject();
        obj.put("id", getId());
        obj.put("timestamp", getTimestamp());
        obj.put("from", getFrom());
        obj.put("to", getTo());
        obj.put("body", getBody());
        return obj;
    }

    public String toJson() {
        return toJsonObject().toString();
    }

    public static Post fromJson(JSONObject json) {
        return new Post(
                UUID.fromString(json.getString("id")),
                json.getLong("timestamp"),
                json.getString("from"),
                json.getString("to"),
                json.getString("body")

        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Post post = (Post) o;
        return Objects.equals(id, post.id);

    }

}
