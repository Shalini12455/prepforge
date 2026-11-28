package com.prepforge.auth;

import com.prepforge.common.ApiException;
import com.prepforge.common.Limits;
import com.prepforge.common.Values;
import com.prepforge.store.DataStore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String USERS = "users";

    record RegisterRequest(@NotBlank @Size(max = 60) String name,
                           @NotBlank @Email @Size(max = 120) String email,
                           @NotBlank @Size(min = 8, max = 72) String password) {}

    record LoginRequest(@NotBlank @Email @Size(max = 120) String email,
                        @NotBlank @Size(max = 72) String password) {}

    private final DataStore store;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final Limits limits;

    public AuthController(DataStore store, PasswordEncoder passwords, TokenService tokens, Limits limits) {
        this.store = store;
        this.passwords = passwords;
        this.tokens = tokens;
        this.limits = limits;
    }

    @PostMapping("/register")
    Map<String, Object> register(@Valid @RequestBody RegisterRequest request) {
        limits.register();
        // BCrypt only accepts 72 bytes, and some characters take more than one byte.
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String id = userId(email);
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id", id);
        user.put("name", request.name().trim());
        user.put("email", email);
        user.put("passwordHash", passwords.encode(request.password()));
        user.put("createdAt", System.currentTimeMillis());
        // The id is derived from the email, so create() also enforces unique emails.
        if (!store.create(USERS, id, user)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        return session(user);
    }

    @PostMapping("/login")
    Map<String, Object> login(@Valid @RequestBody LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        limits.login(email);
        Map<String, Object> user = store.get(USERS, userId(email))
                .filter(u -> request.password().getBytes(StandardCharsets.UTF_8).length <= 72
                        && passwords.matches(request.password(), Values.asString(u.get("passwordHash"))))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return session(user);
    }

    @GetMapping("/me")
    Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        return store.get(USERS, jwt.getSubject())
                .map(AuthController::publicUser)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private Map<String, Object> session(Map<String, Object> user) {
        return Map.of("token", tokens.issue(Values.asString(user.get("id"))), "user", publicUser(user));
    }

    private static Map<String, Object> publicUser(Map<String, Object> user) {
        return Map.of("id", user.get("id"), "name", user.get("name"), "email", user.get("email"));
    }

    private static String userId(String email) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(email.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
