package com.parkease.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@Slf4j
public class AuthFilter extends AbstractGatewayFilterFactory<AuthFilter.Config> {

    @Value("${jwt.secret}")
    private String secret;

    // Paths that bypass JWT validation
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/oauth2",
            "/login",
            "/api/v1/lots/search",
            "/api/v1/lots/nearby",
            "/api/v1/lots/city",
            "/api/v1/spots/lot",
            "/api/v1/vehicles/plate",
            "/api-docs",
            "/swagger-ui",
            "/actuator"
    );

    public AuthFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getPath().toString();

            // Allow public paths
            boolean isPublic = PUBLIC_PATHS.stream().anyMatch(path::contains) || 
                               (path.startsWith("/api/v1/lots/") && !path.contains("/manager") && !path.contains("/admin"));

            if (isPublic) {
                return chain.filter(exchange);
            }

            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onUnauthorized(exchange, "Missing or invalid Authorization header");
            }

            try {
                String token = authHeader.substring(7);
                SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
                Claims claims = Jwts.parser().verifyWith(key).build()
                        .parseSignedClaims(token).getPayload();

                String email  = claims.getSubject();
                Object userIdObj = claims.get("userId");
                String role   = claims.get("role", String.class);

                if (userIdObj == null) {
                    log.warn("User ID claim missing in JWT for user: {}", email);
                    return onUnauthorized(exchange, "Invalid token: missing user context");
                }

                // Safely convert: JWT may deserialize numbers as Integer or Double (e.g. 3.0)
                // Using longValue() ensures we always get "3" not "3.0"
                String userId = String.valueOf(((Number) userIdObj).longValue());

                // Forward user context headers downstream
                ServerHttpRequest mutatedRequest = request.mutate()
                        .header("X-User-Id", userId)
                        .header("X-User-Role", role != null ? role : "")
                        .header("X-User-Email", email != null ? email : "")
                        .build();

                log.info("Forwarding request: userId={}, role={}, path={}", userId, role, path);
                return chain.filter(exchange.mutate().request(mutatedRequest).build());

            } catch (Exception e) {
                log.warn("JWT validation failed: {}", e.getMessage());
                return onUnauthorized(exchange, "Invalid or expired token");
            }
        };
    }

    private Mono<Void> onUnauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        byte[] body = ("{\"status\":401,\"error\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
    }

    public static class Config {}
}
