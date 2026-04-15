package services;

import models.*;
import storage.*;

import java.util.List;
import java.util.Optional;

public class SocialService {
    private final UserRepository       userRepo;
    private final PostRepository       postRepo;
    private final NotificationRepository notifRepo;

    public SocialService(UserRepository userRepo, PostRepository postRepo,
                         NotificationRepository notifRepo) {
        this.userRepo  = userRepo;
        this.postRepo  = postRepo;
        this.notifRepo = notifRepo;
    }

    // ── FOLLOW ──────────────────────────────────────────
    public String follow(User me, String targetUsername) {
        Optional<User> targetOpt = userRepo.findByUsername(targetUsername);
        if (targetOpt.isEmpty()) return "❌  User @" + targetUsername + " not found.";
        User target = targetOpt.get();
        if (target.getId().equals(me.getId())) return "❌  You can't follow yourself.";

        if (me.isFollowing(target.getId())) {
            me.unfollow(target.getId());
            target.removeFollower(me.getId());
            return "✅  Unfollowed @" + target.getUsername();
        } else {
            me.follow(target.getId());
            target.addFollower(me.getId());
            notifRepo.save(new Notification(target.getId(), Notification.Type.FOLLOW,
                    "@" + me.getUsername() + " started following you"));
            return "✅  Now following @" + target.getUsername();
        }
    }

    // ── POSTS ────────────────────────────────────────────
    public String createPost(User author, String content) {
        if (content == null || content.isBlank()) return "❌  Post content cannot be empty.";
        if (content.length() > 280) return "❌  Post too long (max 280 characters).";
        Post post = new Post(author.getId(), author.getUsername(), content);
        postRepo.save(post);
        return "✅  Posted! [" + post.getId() + "]";
    }

    public String likePost(User user, String postId) {
        Optional<Post> postOpt = postRepo.findById(postId);
        if (postOpt.isEmpty()) return "❌  Post not found.";
        Post post = postOpt.get();
        boolean liked = post.like(user.getId());
        if (liked && !post.getAuthorId().equals(user.getId())) {
            notifRepo.save(new Notification(post.getAuthorId(), Notification.Type.LIKE,
                    "@" + user.getUsername() + " liked your post"));
        }
        return liked ? "❤️   Liked!" : "🤍  Unliked.";
    }

    public String commentOnPost(User user, String postId, String text) {
        Optional<Post> postOpt = postRepo.findById(postId);
        if (postOpt.isEmpty()) return "❌  Post not found.";
        if (text == null || text.isBlank()) return "❌  Comment cannot be empty.";
        Post post = postOpt.get();
        post.addComment(new Post.Comment(user.getUsername(), text));
        if (!post.getAuthorId().equals(user.getId())) {
            notifRepo.save(new Notification(post.getAuthorId(), Notification.Type.COMMENT,
                    "@" + user.getUsername() + " commented on your post"));
        }
        return "✅  Comment added!";
    }

    // ── FEED ─────────────────────────────────────────────
    public List<Post> getFeed(User user) {
        return postRepo.getFeedForUser(user.getFollowingIds(), user.getId());
    }

    public List<Post> getUserPosts(String username) {
        return userRepo.findByUsername(username)
                .map(u -> postRepo.findByAuthorId(u.getId()))
                .orElse(List.of());
    }

    public UserRepository getUserRepo() { return userRepo; }
    public PostRepository getPostRepo() { return postRepo; }
}
