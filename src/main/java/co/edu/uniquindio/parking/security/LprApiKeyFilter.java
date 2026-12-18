package co.edu.uniquindio.parking.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Autentica peticiones del módulo local Python LPR mediante cabecera X-LPR-API-KEY (Obj. 2, RF-04).
 */
@Component
public class LprApiKeyFilter extends OncePerRequestFilter {

    public static final String LPR_API_KEY_HEADER = "X-LPR-API-KEY";

    private final byte[] expectedKeyBytes;

    public LprApiKeyFilter(@Value("${parking.lpr.api-key}") String expectedApiKey) {
        this.expectedKeyBytes = expectedApiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/lpr/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String providedKey = request.getHeader(LPR_API_KEY_HEADER);
        if (providedKey != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            byte[] providedBytes = providedKey.getBytes(StandardCharsets.UTF_8);
            if (MessageDigest.isEqual(expectedKeyBytes, providedBytes)) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        "MODULO_LPR",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_LPR"))
                );
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        filterChain.doFilter(request, response);
    }
}
