package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Post {
    private final String id;
    private final String authorId;
    private final String authorUsername;
    private String content;
    private final LocalDateTime createdAt;
    private final List<String> likedByUserIds;
    private final List<Comment> comments;

    public Post(String authorId, String authorUsername, String content) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.authorId = authorId;
        this.authorUsername = authorUsername;
        this.content = content;
        this.createdAt = LocalDateTime.now();
        this.likedByUserIds = new ArrayList<>();
        this.comments = new ArrayList<>();
    }

    public String getId()              { return id; }
    public String getAuthorId()        { return authorId; }
    public String getAuthorUsername()  { return authorUsername; }
    public String getContent()         { return content; }
    public LocalDateTime getCreatedAt(){ return createdAt; }
    public List<String> getLikedByUserIds() { return likedByUserIds; }
    public List<Comment> getComments() { return comments; }

    public void setContent(String content) { this.content = content; }

    public boolean like(String userId) {
        if (likedByUserIds.contains(userId)) { likedByUserIds.remove(userId); return false; }
        likedByUserIds.add(userId); return true;
    }

    public void addComment(Comment c) { comments.add(c); }

    public String getTimeAgo() {
        long mins = java.time.Duration.between(createdAt, LocalDateTime.now()).toMinutes();
        if (mins < 1)   return "just now";
        if (mins < 60)  return mins + "m ago";
        if (mins < 1440) return (mins / 60) + "h ago";
        return createdAt.format(DateTimeFormatter.ofPattern("MMM d"));
    }

    public static class Comment {
        public final String username;
        public final String text;
        public final LocalDateTime at;
        public Comment(String username, String text) {
            this.username = username; this.text = text; this.at = LocalDateTime.now();
        }
    }
}
