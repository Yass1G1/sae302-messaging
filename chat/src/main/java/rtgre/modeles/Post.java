package rtgre.modeles;

import org.json.JSONObject;

import java.util.Objects;
import java.util.UUID;

public class Post extends Message {

    protected UUID id;
    protected long timestamp;
    protected String from;

    /**
     * Constructeur de post
     * @param id un identifiant
     * @param timestamp heure d'envoi au format unix
     * @param from  emetteur
     * @param to destinataire
     * @param body corps du messagee
     */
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

    /**
     * Getter de l'identifiant
     * @return l'identifiant d'un messsge
     */
    public UUID getId() {
        return this.id;
    }

    /**
     * Getter de l'émetteur
     * @return le login de l'émetteur
     */
    public String getFrom() {
        return this.from;
    }

    /**
     * Getter de l'heure d'envoi
     * @return l'heure d'envoi au format long
     */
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

    /**
     * Crée et retourne le post sous la forme d'un objet JSONObject
     * @return le post sous la forme d'un JSONObject
     */
    public JSONObject toJsonObject() {
        JSONObject obj = new JSONObject();
        obj.put("id", getId());
        obj.put("timestamp", getTimestamp());
        obj.put("from", getFrom());
        obj.put("to", getTo());
        obj.put("body", getBody());
        return obj;
    }

    /**
     * Retourne le post au format JSON
     * @return
     */
    public String toJson() {
        return toJsonObject().toString();
    }

    /**
     * A partir d'un objet JSONObject, retourne une instance de Post
     * @param json le post sous forme d'objet JSONObject
     * @return le post sous forme d'instance d'objet Post
     */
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
