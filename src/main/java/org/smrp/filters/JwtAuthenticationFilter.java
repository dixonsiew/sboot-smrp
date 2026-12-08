package org.smrp.filters;

import org.smrp.services.TokenService;
import org.springframework.http.HttpCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.userdetails.ReactiveUserDetailsService;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import io.jsonwebtoken.Claims;
import reactor.core.publisher.Mono;


public class JwtAuthenticationFilter implements WebFilter {

    private final TokenService tokenService;
    private final ReactiveUserDetailsService userDetailsService;
    
    public JwtAuthenticationFilter(TokenService tokenService, ReactiveUserDetailsService userDetailsService) {
        this.tokenService = tokenService;
        this.userDetailsService = userDetailsService;
    }
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        HttpCookie tokenCookie = exchange.getRequest().getCookies().getFirst("token");
        String token = "";
        if (tokenCookie != null) {
            token = tokenCookie.getValue();
        }

        if (token.isEmpty()) {
            String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.replace("Bearer ", "").replace("Bearer", "").trim();
            }
        }

        if (token.isEmpty()) {
            return chain.filter(exchange);
        }

        String tokenStr = token.trim();
        final String username;
        // final String sub;

        try {
            Claims claims = tokenService.decodeToken(tokenStr);
            // sub = claims.getSubject();
            username = (String) claims.get("username");
        } catch (Exception e) {
            System.err.println("JWT authentication failed: " + e.getMessage());
            return chain.filter(exchange);
        }

        if (username == null) {
            return chain.filter(exchange);
        }

        return userDetailsService.findByUsername(username)
            .flatMap(userDetails -> {
                Authentication auth = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities()
                );
                return chain.filter(exchange)
                    .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                    .thenReturn(true);
            })
            .switchIfEmpty(Mono.defer(() -> chain.filter(exchange).thenReturn(false)))
            .then();
    }
}
