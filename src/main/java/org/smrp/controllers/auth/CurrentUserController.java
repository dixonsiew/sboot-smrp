package org.smrp.controllers.auth;

import java.util.LinkedHashMap;
import java.util.Map;

import org.smrp.dtos.ChangePasswordDto;
import org.smrp.models.CustomUserDetails;
import org.smrp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import reactor.core.publisher.Mono;


@Tag(name = "Auth")
@SecurityRequirement(name = "BearerAuth")
@RestController
@RequestMapping("/api")
public class CurrentUserController {
    
    private final UserRepository userRepository;
    
    public CurrentUserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    @GetMapping("/current-user")
    public Mono<ResponseEntity<Map<String, Object>>> userDetails(
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        return userRepository.findByUsername(username)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")))
            .flatMap(user -> {
                Map<String, Object> mx = new LinkedHashMap<>();
                mx.put("id", user.getId());
                mx.put("username", user.getUsername());
                mx.put("first_name", user.getFirstName());
                mx.put("last_name", user.getLastName());
                mx.put("roles", user.getRoles());
                return Mono.just(ResponseEntity.ok(mx));
            });
    }

    @PostMapping("/change-password")
    public Mono<ResponseEntity<?>> changePassword(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @RequestBody ChangePasswordDto data
    ) {
        if (!data.password().equals(data.confirmPassword())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirm Password does not match"));
        }

        String username = userDetails.getUsername();
        return userRepository.findByUsername(username)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")))
            .flatMap(user -> {
                user.setPassword(data.password());
                ResponseEntity<Object> response = ResponseEntity.ok(Map.of("success", 1));
                return userRepository.updatePassword(user)
                    .thenReturn(response);
            });
    }
}
