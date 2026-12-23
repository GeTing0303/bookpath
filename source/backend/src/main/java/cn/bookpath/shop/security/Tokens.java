package cn.bookpath.shop.security;

import cn.bookpath.shop.common.ShopException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Component
public class Tokens {
    private final SecretKey key;
    public Tokens(@Value("${shop.jwt-secret}") String secret) {
        // An unconfigured local run gets an ephemeral key. Supply one for durable sessions.
        key = secret.isBlank() ? Jwts.SIG.HS256.key().build() : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    public String issue(long uid) {
        Instant now = Instant.now();
        return Jwts.builder().issuer("bookpath").subject(Long.toString(uid)).issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(7200))).signWith(key).compact();
    }
    public long verify(String bearer) {
        if (bearer == null || !bearer.startsWith("Bearer ")) throw ShopException.auth();
        try {
            return Long.parseLong(Jwts.parser().verifyWith(key).requireIssuer("bookpath").build()
                .parseSignedClaims(bearer.substring(7)).getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            throw ShopException.auth();
        }
    }
}
