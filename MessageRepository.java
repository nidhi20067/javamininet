package storage;

import models.DirectMessage;
import models.Notification;
import java.util.*;
import java.util.stream.Collectors;

public class MessageRepository {
    private final List<DirectMessage> messages = new ArrayList<>();

    public void save(DirectMessage msg) { messages.add(msg); }

    public List<DirectMessage> getConversation(String userAId, String userBId) {
        return messages.stream()
                .filter(m -> (m.getSenderId().equals(userAId) && m.getReceiverId().equals(userBId))
                          || (m.getSenderId().equals(userBId) && m.getReceiverId().equals(userAId)))
                .sorted(Comparator.comparing(DirectMessage::getSentAt))
                .collect(Collectors.toList());
    }

    public List<String> getConversationPartnerIds(String userId) {
        Set<String> partners = new LinkedHashSet<>();
        messages.stream()
                .filter(m -> m.getSenderId().equals(userId) || m.getReceiverId().equals(userId))
                .sorted(Comparator.comparing(DirectMessage::getSentAt).reversed())
                .forEach(m -> {
                    if (m.getSenderId().equals(userId)) partners.add(m.getReceiverId());
                    else partners.add(m.getSenderId());
                });
        return new ArrayList<>(partners);
    }

    public long countUnread(String userId) {
        return messages.stream()
                .filter(m -> m.getReceiverId().equals(userId) && !m.isRead())
                .count();
    }
}
