package storage;

import models.User;
import java.util.*;

public class UserRepository {
    private final Map<String, User> usersById = new HashMap<>();
    private final Map<String, String> usernameToId = new HashMap<>();
    private final Map<String, String> emailToId = new HashMap<>();

    public void save(User user) {
        usersById.put(user.getId(), user);
        usernameToId.put(user.getUsername().toLowerCase(), user.getId());
        emailToId.put(user.getEmail().toLowerCase(), user.getId());
    }

    public Optional<User> findById(String id) {
        return Optional.ofNullable(usersById.get(id));
    }

    public Optional<User> findByUsername(String u) {
        return Optional.ofNullable(usersById.get(usernameToId.get(u.toLowerCase())));
    }

    public Optional<User> findByEmail(String e) {
        return Optional.ofNullable(usersById.get(e.toLowerCase() != null ? emailToId.get(e.toLowerCase()) : null));
    }

    public boolean existsByUsername(String u) {
        return usernameToId.containsKey(u.toLowerCase());
    }

    public boolean existsByEmail(String e) {
        return emailToId.containsKey(e.toLowerCase());
    }

    public Collection<User> findAll() {
        return usersById.values();
    }
}