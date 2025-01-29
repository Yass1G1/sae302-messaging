package rtgre.modeles;

public class UnreadCount {
    private int unreadCount = 0;

    public int getUnreadCount() {
        return this.unreadCount;
    }

    public int incrementUnreadCount() {
        this.unreadCount++;
        return unreadCount;
    }

    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }
}
