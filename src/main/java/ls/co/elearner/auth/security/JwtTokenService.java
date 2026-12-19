package ls.co.elearner.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ls.co.elearner.profile.enums.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Component
public class JwtTokenService {

    private static final String CLAIM_PROFILE_ID = "profileId";
    private static final String CLAIM_ACCOUNT_ID = "accountId";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_MUST_CHANGE_PASSWORD = "mustChangePassword";

    private final SecretKey key;
    private final Duration ttl;

    public JwtTokenService(@Value("${app.jwt.secret}") String secret,
                           @Value("${app.jwt.expiry-hours}") long expiryHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttl = Duration.ofHours(expiryHours);
    }

    public String issue(AuthenticatedUser user) {
        return issue(user, false);
    }

    public String issue(AuthenticatedUser user, boolean mustChangePassword) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.emailAddress())
                .claim(CLAIM_PROFILE_ID, user.profileId())
                .claim(CLAIM_ACCOUNT_ID, user.accountId())
                .claim(CLAIM_EMAIL, user.emailAddress())
                .claim(CLAIM_ROLE, user.role().name())
                .claim(CLAIM_MUST_CHANGE_PASSWORD, mustChangePassword)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    public boolean isMustChangePassword(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Boolean.TRUE.equals(claims.get(CLAIM_MUST_CHANGE_PASSWORD, Boolean.class));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public Optional<AuthenticatedUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Number profileId = claims.get(CLAIM_PROFILE_ID, Number.class);
            Number accountId = claims.get(CLAIM_ACCOUNT_ID, Number.class);
            return Optional.of(new AuthenticatedUser(
                    profileId.longValue(),
                    accountId == null ? null : accountId.longValue(),
                    claims.get(CLAIM_EMAIL, String.class),
                    Role.valueOf(claims.get(CLAIM_ROLE, String.class))));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }
}
