package org.smrp.controllers.auth;

import java.util.LinkedHashMap;
import java.util.Map;

import org.smrp.dtos.*;
import org.smrp.repository.UserRepository;
import org.smrp.services.TokenService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import reactor.core.publisher.Mono;


@Tag(name = "Auth")
@SecurityRequirements({})
@RestController
@RequestMapping("/o")
public class AuthController {
    
    private final TokenService tokenService;
    private final UserRepository userRepository;
    
    public AuthController(TokenService tokenService, UserRepository userRepository) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @PostMapping("/logout")
    public Mono<ResponseEntity<Map<String, String>>> logout() {
        ResponseCookie tokenCookie = createCookie("token", "", "/", 0);
        ResponseCookie refreshTokenCookie = createCookie("refreshToken", "", "/smrp/o/refresh-token", 0);
        return Mono.just(ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, tokenCookie.toString(), refreshTokenCookie.toString())
            .body(Map.of("message", "Logged out successfully")));
    }

    @PostMapping("/token")
    public Mono<ResponseEntity<Map<String, String>>> login(@Valid @RequestBody LoginDto data) {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Credentials");
        return userRepository.findByUsername(data.username())
            .switchIfEmpty(Mono.error(ex))
            .flatMap(user -> {
                boolean valid = userRepository.validateCredentials(user, data.password());
                if (!valid) {
                    return Mono.error(ex);
                }
                
                return userRepository.updateLastLogin(user.getId())
                    .onErrorResume(e -> Mono.empty())
                    .then(Mono.fromSupplier(() -> {
                        String token = tokenService.generateAccessToken(user);
                        String refreshToken = tokenService.generateRefreshToken(user);

                        Map<String, String> mx = new LinkedHashMap<>();
                        mx.put("type", "bearer");
                        mx.put("token", token);
                        mx.put("refresh_token", refreshToken);

                        ResponseCookie tokenCookie = createCookie("token", token, "/", 30 * 24 * 60 * 60);
                        ResponseCookie refreshTokenCookie = createCookie("refreshToken", refreshToken, "/smrp/o/refresh-token", 3650 * 24 * 60 * 60);
                        return ResponseEntity.ok()
                            .header(HttpHeaders.SET_COOKIE, tokenCookie.toString(), refreshTokenCookie.toString())
                            .body(mx);
                    }));
            });
    }

    @PostMapping("/refresh-token")
    public Mono<ResponseEntity<Map<String, String>>> refresh(
        @Valid @RequestBody RefreshTokenDto data, 
        @CookieValue("refreshToken") String cookieToken) {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        String refreshToken = cookieToken;
        if (cookieToken == null || "".equals(cookieToken)) {
            refreshToken = data.refreshToken();
        }

        if (refreshToken == null || "".equals(refreshToken)) {
            return Mono.error(ex);
        }

        return tokenService.createAccessTokenFromRefreshToken(refreshToken)
            .flatMap(md -> {
                String token = (String) md.get("token");
                String rtoken = (String) md.get("refreshToken");
                
                Map<String, String> mx = new LinkedHashMap<>();
                mx.put("type", "bearer");
                mx.put("token", token);
                mx.put("refresh_token", rtoken);
                
                ResponseCookie cookie = createCookie("token", token, "/", 30 * 24 * 60 * 60);
                ResponseCookie refreshCookie = createCookie("refreshToken", rtoken, "/smrp/o/refresh-token", 3650 * 24 * 60 * 60);
                return Mono.just(ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString(), refreshCookie.toString())
                    .body(mx));
        });
    }

    private ResponseCookie createCookie(String name, String value, String path, int maxAge) {
        return ResponseCookie.from(name, value)
            .httpOnly(true)
            .secure(false)
            .sameSite("Lax")
            .path(path)
            .maxAge(maxAge)
            .build();
    }
}
