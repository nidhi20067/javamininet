package services;

import models.User;
import storage.UserRepository;
import utils.PasswordUtils;

public class AuthService {
    private final UserRepository repo;
    private User currentUser;

    public AuthService(UserRepository repo) { this.repo = repo; }

    public AuthResult register(String username, String email, String password) {
        if (username == null || username.isBlank())
            return AuthResult.failure("Username cannot be empty.");
        if (username.length() < 3 || username.length() > 20)
            return AuthResult.failure("Username must be 3–20 characters.");
        if (!username.matches("[a-zA-Z0-9_]+"))
            return AuthResult.failure("Username: letters, numbers, underscores only.");
        if (repo.existsByUsername(username))
            return AuthResult.failure("Username '@" + username + "' is already taken.");
        if (email == null || !email.matches("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$"))
            return AuthResult.failure("Enter a valid email address.");
        if (repo.existsByEmail(email))
            return AuthResult.failure("Email already registered.");
        var pw = PasswordUtils.validatePassword(password);
        if (!pw.valid()) return AuthResult.failure(pw.message());

        User user = new User(username, email, PasswordUtils.createStorableHash(password));
        repo.save(user);
        return AuthResult.success("Account created! Welcome, @" + username, user);
    }

    public AuthResult login(String usernameOrEmail, String password) {
        if (currentUser != null)
            return AuthResult.failure("Already logged in as @" + currentUser.getUsername() + ".");
        User user = repo.findByUsername(usernameOrEmail)
                .or(() -> repo.findByEmail(usernameOrEmail)).orElse(null);
        if (user == null)           return AuthResult.failure("No account found.");
        if (!PasswordUtils.verifyPassword(password, user.getPasswordHash()))
            return AuthResult.failure("Incorrect password.");
        user.setLoggedIn(true);
        currentUser = user;
        return AuthResult.success("Welcome back, @" + user.getUsername() + "!", user);
    }

    public AuthResult logout() {
        if (currentUser == null) return AuthResult.failure("No one is logged in.");
        String name = currentUser.getUsername();
        currentUser.setLoggedIn(false);
        currentUser = null;
        return AuthResult.success("Goodbye, @" + name + "!", null);
    }

    public User getCurrentUser() { return currentUser; }
    public boolean isLoggedIn()  { return currentUser != null; }

    public record AuthResult(boolean success, String message, User user) {
        public static AuthResult success(String msg, User u) { return new AuthResult(true, msg, u); }
        public static AuthResult failure(String msg)         { return new AuthResult(false, msg, null); }
    }
}
