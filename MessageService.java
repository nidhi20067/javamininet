package services;

import models.DirectMessage;
import models.Notification;
import storage.MessageRepository;
import storage.NotificationRepository;
import storage.UserRepository;
import models.User;

import java.util.List;
import java.util.Optional;

public class MessageService {
    private final MessageRepository      msgRepo;
    private final UserRepository         userRepo;
    private final NotificationRepository notifRepo;

    public MessageService(MessageRepository msgRepo, UserRepository userRepo,
                          NotificationRepository notifRepo) {
        this.msgRepo   = msgRepo;
        this.userRepo  = userRepo;
        this.notifRepo = notifRepo;
    }

    public String sendMessage(User sender, String recipientUsername, String content) {
        if (content == null || content.isBlank()) return "❌  Message cannot be empty.";
        Optional<User> recipientOpt = userRepo.findByUsername(recipientUsername);
        if (recipientOpt.isEmpty()) return "❌  User @" + recipientUsername + " not found.";
        User recipient = recipientOpt.get();
        if (recipient.getId().equals(sender.getId())) return "❌  You can't message yourself.";

        DirectMessage dm = new DirectMessage(
                sender.getId(), sender.getUsername(),
                recipient.getId(), recipient.getUsername(), content);
        msgRepo.save(dm);

        notifRepo.save(new Notification(recipient.getId(), Notification.Type.MESSAGE,
                "@" + sender.getUsername() + " sent you a message"));
        return "✅  Message sent to @" + recipient.getUsername();
    }

    public List<DirectMessage> getConversation(User me, String partnerUsername) {
        return userRepo.findByUsername(partnerUsername)
                .map(partner -> {
                    List<DirectMessage> msgs = msgRepo.getConversation(me.getId(), partner.getId());
                    msgs.stream().filter(m -> m.getReceiverId().equals(me.getId())).forEach(DirectMessage::markRead);
                    return msgs;
                })
                .orElse(List.of());
    }

    public List<String> getInboxPartnerIds(User me) {
        return msgRepo.getConversationPartnerIds(me.getId());
    }

    public long countUnread(User me) {
        return msgRepo.countUnread(me.getId());
    }

    public UserRepository getUserRepo() { return userRepo; }
}
