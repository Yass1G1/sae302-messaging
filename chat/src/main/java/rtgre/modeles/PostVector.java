package rtgre.modeles;

import java.util.Objects;
import java.util.UUID;
import java.util.Vector;

public class PostVector extends Vector<Post> {

    public Post getPostById(UUID uuid) {
        int i = 0;
        while (!(Objects.equals(this.get(i).getId(), uuid))) {
            i++;
        }
        return this.get(i);
    }

    public Vector<Post> getPostsSince(long timestamp) {
        Vector<Post> postSince = new Vector<>();
        for (int j = 0; j < this.size(); j++) {
            if (this.get(j).getTimestamp() >= timestamp) {
                postSince.add(this.get(j));
            }
        } // don't forget how work timestamp (timestamp != "alive" time)
        return postSince;
    }
}
