package ls.co.elearner.auth.security;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

public final class AuthCookies {

    public static final String NAME = "elearner_session";

    private AuthCookies() {
    }

    public static ResponseCookie issue(String token, Duration maxAge) {
        return base(token).maxAge(maxAge).build();
    }

    public static ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private static ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path("/");
    }
}
