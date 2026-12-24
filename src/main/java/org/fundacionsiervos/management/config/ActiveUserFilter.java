package org.fundacionsiervos.management.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.fundacionsiervos.management.common.audit.CurrentUser;
import org.fundacionsiervos.management.user.repository.AppUserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Ends the session of a user who was deactivated or changed role after logging in, so the change applies at
 * once and not when the session expires.
 */
class ActiveUserFilter extends OncePerRequestFilter {
    private static final String ROLE_PREFIX = "ROLE_";

    private final AppUserRepository userRepository;

    ActiveUserFilter(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean outdated = CurrentUser.username().flatMap(userRepository::findByUsername)
                .map(user -> !user.isActive() || SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                        .stream().noneMatch(a -> (ROLE_PREFIX + user.getRole().name()).equals(a.getAuthority())))
                .orElse(false);
        if (outdated) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();
        }
        chain.doFilter(request, response);
    }
}
