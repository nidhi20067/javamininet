package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class Notification {
    public enum Type { FOLLOW, LIKE, COMMENT, MESSAGE }

    private final String id;
    private final String userId;       // who receives this
    private final Type type;
    private final String message;
    private final LocalDateTime createdAt;
    private boolean read;

    public Notification(String userId, Type type, String message) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.userId = userId;
        this.type = type;
        this.message = message;
        this.createdAt = LocalDateTime.now();
        this.read = false;
    }

    public String getId()            { return id; }
    public String getUserId()        { return userId; }
    public Type getType()            { return type; }
    public String getMessage()       { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isRead()          { return read; }
    public void markRead()           { this.read = true; }

    public String getIcon() {
        return switch (type) {
            case FOLLOW  -> "👤";
            case LIKE    -> "❤️ ";
            case COMMENT -> "💬";
            case MESSAGE -> "✉️ ";
        };
    }

    public String getTime() {
        long mins = java.time.Duration.between(createdAt, LocalDateTime.now()).toMinutes();
        if (mins < 1)    return "just now";
        if (mins < 60)   return mins + "m ago";
        if (mins < 1440) return (mins / 60) + "h ago";
        return createdAt.format(DateTimeFormatter.ofPattern("MMM d"));
    }
}
