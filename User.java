package models;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class User {
    private final String id;
    private String username;
    private String email;
    private String passwordHash;
    private String bio;
    private final LocalDateTime createdAt;
    private boolean isLoggedIn;
    private final Set<String> followingIds;
    private final Set<String> followerIds;

    public User(String username, String email, String passwordHash) {
        this.id           = UUID.randomUUID().toString();
        this.username     = username;
        this.email        = email;
        this.passwordHash = passwordHash;
        this.bio          = "";
        this.createdAt    = LocalDateTime.now();
        this.isLoggedIn   = false;
        this.followingIds = new HashSet<>();
        this.followerIds  = new HashSet<>();
    }

    public String getId()               { return id; }
    public String getUsername()         { return username; }
    public String getEmail()            { return email; }
    public String getPasswordHash()     { return passwordHash; }
    public String getBio()              { return bio; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isLoggedIn()         { return isLoggedIn; }
    public Set<String> getFollowingIds(){ return followingIds; }
    public Set<String> getFollowerIds() { return followerIds; }

    public void setUsername(String u)       { this.username = u; }
    public void setEmail(String e)          { this.email = e; }
    public void setPasswordHash(String h)   { this.passwordHash = h; }
    public void setBio(String b)            { this.bio = b; }
    public void setLoggedIn(boolean v)      { this.isLoggedIn = v; }

    public void follow(String userId)           { followingIds.add(userId); }
    public void unfollow(String userId)         { followingIds.remove(userId); }
    public void addFollower(String userId)      { followerIds.add(userId); }
    public void removeFollower(String userId)   { followerIds.remove(userId); }
    public boolean isFollowing(String userId)   { return followingIds.contains(userId); }
}