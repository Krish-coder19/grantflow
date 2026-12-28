/*
 * ======================================================================
 * FILE: JwtAuthFilter.java
 * Servlet filter that runs ONCE for every HTTP request, before the controllers.
 * 1. Reads the token from "Authorization: Bearer <token>" (or ?access_token= for file
 *    download links opened in a new browser tab).
 * 2. Verifies the signature/expiry (JwtService.parse), rejects revoked tokens (logout),
 *    and re-checks in the DB that the user is still active and has the same role.
 * 3. If all OK, stores the AuthUser with authority "ROLE_<role>" in the SecurityContext.
 * If anything fails the request continues WITHOUT a user, so protected endpoints answer 401.
 * ======================================================================
 */
package in.lnmiit.grantflow.auth.security;

import in.lnmiit.grantflow.auth.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Reads "Authorization: Bearer <token>", verifies it and puts an AuthUser with ROLE_<role> in the context. */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TokenRevocationList revocationList;
    private final UserRepository userRepository;

    /** Does the token checks described above for one request, then passes the request on. */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        String token = null;
        if (header != null && header.startsWith("Bearer ")) {
            token = header.substring(7);
        } else if (request.getParameter("access_token") != null && request.getRequestURI().contains("/download")) {
            token = request.getParameter("access_token"); // lets the browser open a file download link
        }
        if (token != null) {
            jwtService.parse(token)
                    .filter(t -> !revocationList.isRevoked(t.user().tokenId()))
                    // a deactivated account loses access immediately (FR-002 / account status)
                    .filter(t -> userRepository.findById(t.user().userId())
                            .map(u -> Boolean.TRUE.equals(u.getIsActive()) && u.getRole() == t.user().role())
                            .orElse(false))
                    .ifPresent(t -> {
                        var auth = new UsernamePasswordAuthenticationToken(t.user(), null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + t.user().role().name())));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
        }
        chain.doFilter(request, response);
    }
}
