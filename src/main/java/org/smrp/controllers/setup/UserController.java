package org.smrp.controllers.setup;

import java.util.List;
import java.util.Map;

import org.smrp.Constants;
import org.smrp.dtos.*;
import org.smrp.models.*;
import org.smrp.repository.RoleRepository;
import org.smrp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import reactor.core.publisher.*;


@Tag(name = "Setup/User") 
@SecurityRequirement(name = "BearerAuth")
@RestController
@RequestMapping("/api")
public class UserController {
    
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    
    public UserController(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Schema(implementation = User[].class)
    @GetMapping("/users")
    public Flux<User> list(
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "sort", required = false) String sorts,
        ServerHttpResponse response
    ) {
        String sortBy = "username";
        String sortDir = "asc";

        if (sorts != null && !sorts.isEmpty()) {
            String[] lis = sorts.split("\\$");
            String s = lis[0];
            String[] arr = s.split(":");
            sortBy = arr[0];
            sortDir = arr[1];
        }

        final String fsortBy = sortBy;
        final String fsortDir = sortDir;

        return userRepository.count()
            .flatMapMany(total -> {
                Pager pg = Pager.from(total, page, limit);
                response.getHeaders().add(Constants.X_TOTAL_COUNT, String.valueOf(total));
                response.getHeaders().add(Constants.X_TOTAL_PAGE, String.valueOf(pg.getTotalPages()));
                return userRepository.findAll(pg.getLowerBound(), pg.getPageSize(), fsortBy, fsortDir);
            });
    }

    @Schema(implementation = User[].class)
    @PostMapping("/users")
    public Flux<User> searchList(
        @Valid  @RequestBody KeywordDto data,
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "sort", required = false) String sorts,
        ServerHttpResponse response
    ) {
        String sortBy = "username";
        String sortDir = "asc";

        if (sorts != null && !sorts.isEmpty()) {
            String[] lis = sorts.split("\\$");
            String s = lis[0];
            String[] arr = s.split(":");
            sortBy = arr[0];
            sortDir = arr[1];
        }

        final String key = String.format("%%%s%%", data.getKeyword());
        final String fsortBy = sortBy;
        final String fsortDir = sortDir;
        
        return userRepository.countByKeyword(key)
            .flatMapMany(total -> {
                Pager pg = Pager.from(total, page, limit);
                response.getHeaders().add(Constants.X_TOTAL_COUNT, String.valueOf(total));
                response.getHeaders().add(Constants.X_TOTAL_PAGE, String.valueOf(pg.getTotalPages()));
                return userRepository.findByKeyword(key, pg.getLowerBound(), pg.getPageSize(), fsortBy, fsortDir);
            });
    }

    @PostMapping("/user")
    public Mono<ResponseEntity<?>> create(
        @Valid @RequestBody UserDto data
    ) {
        return userRepository.existsByUsername(data.username())
            .flatMap(b -> {
                if (b) {
                    return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "A user with that username already exists"));
                }

                return roleRepository.findById(data.roleId())
                    .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found")))
                    .flatMap(role -> {
                        User o = new User();
                        o.setUsername(data.username());
                        o.setPassword(data.password());
                        o.setFirstName(data.firstname());
                        o.setLastName(data.lastname());
                        o.setRoles(List.of(role));
                        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
                        return userRepository.save(o)
                            .thenReturn(response);
                    });
            });
    }

    @GetMapping("/user/{id}")
    public Mono<User> edit(@PathVariable Long id) {
        return userRepository.findById(id)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")));
    }

    @PutMapping("/user/{id}")
    public Mono<ResponseEntity<?>> update(
        @PathVariable Long id,
        @Valid @RequestBody UserDto data
    ) {
        String password = data.password();
        return userRepository.existsByOtherUsername(data.username(), id)
            .flatMap(b -> {
                if (b) {
                    return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "A user with that username already exists"));
                }

                return roleRepository.findById(data.roleId())
                    .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found")))
                    .flatMap(role -> {
                        User o = new User();
                        o.setId(id);
                        o.setUsername(data.username());
                        o.setPassword(!"********".equals(password) ? password : "");
                        o.setFirstName(data.firstname());
                        o.setLastName(data.lastname());
                        o.setRoles(List.of(role));
                        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
                        return userRepository.update(o)
                            .thenReturn(response);
                    });
            });
    }

    @DeleteMapping("/user/{id}")
    public Mono<ResponseEntity<?>> delete(@PathVariable Long id) {
        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
        return userRepository.deleteById(id)
            .thenReturn(response);
    }
}
