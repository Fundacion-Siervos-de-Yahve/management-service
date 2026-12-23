package org.fundacionsiervos.management.user.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.user.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {
    private final AppUserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(user -> User.withUsername(user.getUsername()).password(user.getPasswordHash())
                        .roles(user.getRole().name()).disabled(!user.isActive()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }
}
