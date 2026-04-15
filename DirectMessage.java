package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class DirectMessage {
    private final String id;
    private final String senderId;
    private final String senderUsername;
    private final String receiverId;
    private final String receiverUsername;
    private final String content;
    private final LocalDateTime sentAt;
    private boolean read;

    public DirectMessage(String senderId, String senderUsername,
                         String receiverId, String receiverUsername, String content) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.senderId = senderId;
        this.senderUsername = senderUsername;
        this.receiverId = receiverId;
        this.receiverUsername = receiverUsername;
        this.content = content;
        this.sentAt = LocalDateTime.now();
        this.read = false;
    }

    public String getId()               { return id; }
    public String getSenderId()         { return senderId; }
    public String getSenderUsername()   { return senderUsername; }
    public String getReceiverId()       { return receiverId; }
    public String getReceiverUsername() { return receiverUsername; }
    public String getContent()          { return content; }
    public LocalDateTime getSentAt()    { return sentAt; }
    public boolean isRead()             { return read; }
    public void markRead()              { this.read = true; }

    public String getTime() {
        return sentAt.format(DateTimeFormatter.ofPattern("HH:mm"));
    }
}
