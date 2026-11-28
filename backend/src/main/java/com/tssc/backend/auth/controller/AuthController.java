package com.tssc.backend.auth.controller;

import com.tssc.backend.auth.dto.request.LoginRequest;
import com.tssc.backend.auth.dto.request.ProvisionAdminRequest;
import com.tssc.backend.auth.dto.request.RegisterRequest;
import com.tssc.backend.auth.dto.response.AuthResponse;
import com.tssc.backend.auth.dto.response.UserResponse;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.RefreshToken;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.FacultyRepository;
import com.tssc.backend.repository.RefreshTokenRepository;
import com.tssc.backend.repository.SectionRepository;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepository users;
    private final RefreshTokenRepository refresh;
    private final PasswordEncoder passwords;
    private final SecretKey key;
    private final FacultyRepository faculties;
    private final SectionRepository sections;
    private final long accessSeconds;
    private final boolean secureCookie;
    private final String provisionSecret;

    public AuthController(AppUserRepository u, RefreshTokenRepository r, FacultyRepository f, SectionRepository s, PasswordEncoder p, SecretKey k, @Value("${app.jwt.access-seconds:600}") long a, @Value("${app.auth.secure-cookie:true}") boolean c, @Value("${ADMIN_PROVISION_SECRET:}") String provision) {
        users = u;
        refresh = r;
        faculties = f;
        sections = s;
        passwords = p;
        key = k;
        accessSeconds = a;
        secureCookie = c;
        provisionSecret = provision;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest in) {
        AppUser user = users.findByEmailIgnoreCase(in.email()).orElse(null);
        if (user == null || !user.isEnabled() || !passwords.matches(in.password(), user.getPasswordHash()))
            return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials", "message", "Invalid email or password"));
        return issue(user);
    }

    @PostMapping("/refresh")
    @Transactional
    public ResponseEntity<?> refresh(@CookieValue(value = "refresh_token", required = false) String raw) {
        if (raw == null) return ResponseEntity.status(401).body(Map.of("error", "invalid_refresh_token"));
        RefreshToken token = refresh.findByTokenHash(hash(raw)).orElse(null);
        if (token == null || token.isRevoked() || token.getExpiresAt().isBefore(Instant.now()))
            return ResponseEntity.status(401).body(Map.of("error", "invalid_refresh_token"));
        token.revoke();
        refresh.save(token);
        return users.findById(token.getUserId()).filter(AppUser::isEnabled).map(this::issue).orElseGet(() -> ResponseEntity.status(401).build());
    }

    @PostMapping("/logout")
    @Transactional
    public ResponseEntity<?> logout(@CookieValue(value = "refresh_token", required = false) String raw) {
        if (raw != null) refresh.findByTokenHash(hash(raw)).ifPresent(t -> {
            t.revoke();
            refresh.save(t);
        });
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", 0).toString()).build();
    }

    @GetMapping("/me")
    public UserResponse me(HttpServletRequest req) {
        return users.findById((String) req.getAttribute("userId")).map(this::toUser).orElseThrow();
    }

    @PostMapping("/provision-admin")
    @Transactional
    public ResponseEntity<?> provision(@RequestHeader(value = "X-Provision-Secret", required = false) String supplied, @Valid @RequestBody ProvisionAdminRequest in) {
        if (provisionSecret.isBlank() || !MessageDigest.isEqual(provisionSecret.getBytes(StandardCharsets.UTF_8), Objects.toString(supplied, "").getBytes(StandardCharsets.UTF_8)))
            return ResponseEntity.status(403).body(Map.of("error", "forbidden"));
        if (users.countByRole("ADMIN") > 0)
            return ResponseEntity.status(409).body(Map.of("error", "admin_already_provisioned"));
        if (users.findByEmailIgnoreCase(in.email()).isPresent())
            return ResponseEntity.status(409).body(Map.of("error", "email_exists"));
        users.save(new AppUser(in.email(), passwords.encode(in.password()), "ADMIN"));
        return ResponseEntity.status(201).build();
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest in) {
        String role = in.role().toUpperCase(Locale.ROOT);
        if (!Set.of("ADMIN", "FACULTY", "STUDENT").contains(role))
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_role"));
        if (users.findByEmailIgnoreCase(in.email()).isPresent())
            return ResponseEntity.status(409).body(Map.of("error", "email_exists"));
        if ((role.equals("FACULTY") && (in.facultyId() == null || !faculties.existsById(in.facultyId()))) || (role.equals("STUDENT") && (in.sectionId() == null || !sections.existsById(in.sectionId()))) || (role.equals("ADMIN") && (in.facultyId() != null || in.sectionId() != null)))
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_account_link"));
        AppUser user = new AppUser(in.email(), passwords.encode(in.password()), role);
        user.setFacultyId(in.facultyId());
        user.setSectionId(in.sectionId());
        users.save(user);
        return ResponseEntity.status(201).body(toUser(user));
    }

    private ResponseEntity<AuthResponse> issue(AppUser u) {
        String raw = UUID.randomUUID() + "." + UUID.randomUUID();
        refresh.save(new RefreshToken(hash(raw), u.getId(), Instant.now().plus(Duration.ofDays(30))));
        String access = Jwts.builder().subject(u.getId()).claim("role", u.getRole()).issuedAt(new Date()).expiration(Date.from(Instant.now().plusSeconds(accessSeconds))).signWith(key).compact();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(raw, 30 * 24 * 3600).toString()).body(new AuthResponse(access, accessSeconds, toUser(u)));
    }

    private ResponseCookie cookie(String value, int age) {
        return ResponseCookie.from("refresh_token", value).httpOnly(true).secure(secureCookie).sameSite(secureCookie ? "None" : "Lax").path("/api/auth").maxAge(age).build();
    }

    private UserResponse toUser(AppUser u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getRole().toLowerCase(Locale.ROOT), u.getFacultyId(), u.getSectionId());
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
