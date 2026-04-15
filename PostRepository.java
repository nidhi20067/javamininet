package storage;

import models.Post;
import java.util.*;
import java.util.stream.Collectors;

public class PostRepository {
    private final Map<String, Post> postsById = new LinkedHashMap<>();

    public void save(Post post) { postsById.put(post.getId(), post); }

    public Optional<Post> findById(String id) { return Optional.ofNullable(postsById.get(id)); }

    public List<Post> findByAuthorId(String authorId) {
        return postsById.values().stream()
                .filter(p -> p.getAuthorId().equals(authorId))
                .sorted(Comparator.comparing(Post::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public List<Post> getFeedForUser(Set<String> followingIds, String selfId) {
        Set<String> ids = new HashSet<>(followingIds);
        ids.add(selfId);
        return postsById.values().stream()
                .filter(p -> ids.contains(p.getAuthorId()))
                .sorted(Comparator.comparing(Post::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public List<Post> findAll() {
        return postsById.values().stream()
                .sorted(Comparator.comparing(Post::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }
}
