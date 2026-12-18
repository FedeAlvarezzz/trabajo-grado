package co.edu.uniquindio.parking.security;

import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Resuelve la entidad Usuario asociada al contexto de seguridad actual cuando la operación es ejecutada por un humano.
 */
@Component
@RequiredArgsConstructor
public class SecurityContextUtils {

    private final UsuarioRepository usuarioRepository;

    public Optional<Usuario> obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "MODULO_LPR".equals(auth.getName())
                || "anonymousUser".equals(auth.getName())) {
            return Optional.empty();
        }
        return usuarioRepository.findByUsername(auth.getName());
    }
}
