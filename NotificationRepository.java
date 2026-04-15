package storage;

import models.Notification;
import java.util.*;
import java.util.stream.Collectors;

public class NotificationRepository {
    private final List<Notification> notifications = new ArrayList<>();

    public void save(Notification n) { notifications.add(n); }

    public List<Notification> findByUserId(String userId) {
        return notifications.stream()
                .filter(n -> n.getUserId().equals(userId))
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public long countUnread(String userId) {
        return notifications.stream()
                .filter(n -> n.getUserId().equals(userId) && !n.isRead())
                .count();
    }
}
