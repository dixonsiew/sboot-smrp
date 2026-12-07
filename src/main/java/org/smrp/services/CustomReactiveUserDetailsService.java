package org.smrp.services;

import org.smrp.repository.UserRepository;
import org.springframework.security.core.userdetails.ReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;


@Service
public class CustomReactiveUserDetailsService implements ReactiveUserDetailsService {
    
    private final UserRepository userRepository;
    
    public CustomReactiveUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    @Override
    public Mono<UserDetails> findByUsername(String username) {
        return userRepository.findByUsername(username)
            .switchIfEmpty(Mono.error(new UsernameNotFoundException("User not found: " + username)))
            .map(user -> User.withUsername(user.getUsername())
                .password(user.getPassword()) // Must already be encoded
                .roles(user.getRoles().getFirst().getName())
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(false)
                .build());
    }
}
