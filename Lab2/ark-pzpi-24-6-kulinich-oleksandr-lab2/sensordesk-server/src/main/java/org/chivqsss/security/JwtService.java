package org.chivqsss.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import org.chivqsss.config.AppProperties;
import org.chivqsss.domains.User;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

/**
 * Генерація та перевірка JWT-токенів (access і refresh).
 * Токени містять ідентифікатор користувача, замовника та роль.
 */
@Service
public class JwtService {

    private static final String CLAIM_TENANT = "tenant";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TYPE = "type";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final SecretKey key;
    private final AppProperties properties;

    public JwtService(AppProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.jwt().secret()));
    }

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(properties.jwt().accessTokenTtlMinutes(), ChronoUnit.MINUTES);
        return buildToken(user, TYPE_ACCESS, now, expiry);
    }

    public String generateRefreshToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(properties.jwt().refreshTokenTtlDays(), ChronoUnit.DAYS);
        return buildToken(user, TYPE_REFRESH, now, expiry);
    }

    private String buildToken(User user, String type, Instant issuedAt, Instant expiry) {
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim(CLAIM_TENANT, user.getTenantId().toString())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_TYPE, type)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiry))
                .signWith(key)
                .compact();
    }

    /**
     * Розбирає та перевіряє підпис токена. Кидає JwtException у разі недійсності.
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isRefreshToken(Claims claims) {
        return TYPE_REFRESH.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public UUID extractUserId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    public long accessTokenTtlSeconds() {
        return properties.jwt().accessTokenTtlMinutes() * 60;
    }
}
