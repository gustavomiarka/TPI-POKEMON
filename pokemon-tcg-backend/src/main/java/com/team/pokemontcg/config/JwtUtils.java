package com.team.pokemontcg.config;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Date;

/**
 * Utility class for JSON Web Token (JWT) generation, validation, and claim
 * parsing.
 * Loaded dynamically as a Spring component to inject the signing key from
 * application properties.
 * Fully developed and documented in English as per rules.
 */
@Component
public class JwtUtils {
    private final String SECRET;
    private static final long EXPIRATION_TIME = 864_000_000; // 10 days in milliseconds

    /**
     * Spring setter injection to set the static SECRET variable dynamically.
     *
     * @param secret the JWT secret key from configuration properties
     */
    public JwtUtils(@Value("${app.jwt.secret}") String secret) {
        this.SECRET = secret;
    }

    /**
     * Generates a signed JWT access token for a user session containing username
     * and userId claims.
     *
     * @param username the authenticated username
     * @param userId   the unique player database UUID
     * @return the signed JWT string
     */
    public String generateToken(String username, String userId) {
        return JWT.create()
                .withSubject(username)
                .withClaim("userId", userId)
                .withExpiresAt(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .sign(Algorithm.HMAC256(SECRET));
    }

    /**
     * Validates a JWT token's signature, expiration, and extracts the subject
     * (username).
     *
     * @param token the raw JWT token string
     * @return the extracted username string
     */
    public String validateTokenAndGetUsername(String token) {
        DecodedJWT decodedJWT = JWT.require(Algorithm.HMAC256(SECRET))
                .build()
                .verify(token);
        return decodedJWT.getSubject();
    }

    /**
     * Validates a JWT token and extracts the userId claim.
     *
     * @param token the raw JWT token string
     * @return the extracted userId string
     */
    public String getUserIdFromToken(String token) {
        DecodedJWT decodedJWT = JWT.require(Algorithm.HMAC256(SECRET))
                .build()
                .verify(token);
        return decodedJWT.getClaim("userId").asString();
    }
}
