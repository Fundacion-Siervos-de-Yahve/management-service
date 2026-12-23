package org.fundacionsiervos.management.user.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.user.dto.LoginRequestDTO;
import org.fundacionsiervos.management.user.dto.UserRequestDTOs;
import org.fundacionsiervos.management.user.service.UserAdminService;
import org.fundacionsiervos.management.user.dto.UserResponseDTO;
import org.fundacionsiervos.management.user.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AppUserRepository userRepository;
    private final UserAdminService userAdminService;

    @PostMapping("/login")
    public UserResponseDTO login(@Valid @RequestBody LoginRequestDTO body, HttpServletRequest request,
                                 HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(body.username().strip(), body.password()));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        // A new session id after logging in, so an id planted before cannot be reused.
        request.getSession();
        request.changeSessionId();
        securityContextRepository.saveContext(context, request, response);
        return user(authentication.getName());
    }

    @GetMapping("/me")
    public UserResponseDTO me(Authentication authentication) {
        return user(authentication.getName());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeOwnPassword(Authentication authentication, @Valid @RequestBody UserRequestDTOs.OwnPassword body) {
        userAdminService.changeOwnPassword(authentication.getName(), body.currentPassword(), body.password());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    private UserResponseDTO user(String username) {
        return userRepository.findByUsername(username)
                .map(UserResponseDTO::from)
                .orElseThrow();
    }
}
