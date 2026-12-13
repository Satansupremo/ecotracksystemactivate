
package org.ecotrack_project.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final UsuarioDetailsServiceImpl usuarioDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorization = request.getHeader("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorization.substring(7);

        if (token.isBlank()) {
            registrarRechazo(request, "empty_bearer_token");
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String username = jwtService.extraerUsername(token);

            if (SecurityContextHolder.getContext()
                    .getAuthentication() == null) {

                UserDetails userDetails = usuarioDetailsService.loadUserByUsername(username);

                if (!userDetails.isEnabled()) {
                    registrarRechazo(request, "account_disabled");
                } else if (jwtService.validarToken(token, userDetails)) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                } else {
                    registrarRechazo(request, "claims_or_username_mismatch");
                }
            }
        } catch (UsernameNotFoundException exception) {
            SecurityContextHolder.clearContext();
            registrarRechazo(request, "user_not_found");
        } catch (JwtException exception) {
            SecurityContextHolder.clearContext();
            LOGGER.warn(
                    "JWT rejected: reason=token_validation_failed errorType={} method={} path={}",
                    exception.getClass().getSimpleName(),
                    request.getMethod(),
                    request.getRequestURI()
            );
        }

        filterChain.doFilter(request, response);
    }

    private void registrarRechazo(
            HttpServletRequest request,
            String reason) {
        LOGGER.warn(
                "JWT rejected: reason={} method={} path={}",
                reason,
                request.getMethod(),
                request.getRequestURI()
        );
    }
}
