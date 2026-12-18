package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.auth.AuthResponseDTO;
import co.edu.uniquindio.parking.dto.auth.LoginRequestDTO;
import co.edu.uniquindio.parking.exception.AccesoDenegadoException;
import co.edu.uniquindio.parking.exception.CredencialesInvalidasException;
import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.repository.UsuarioRepository;
import co.edu.uniquindio.parking.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Servicio de autenticación JWT, control de cuentas suspendidas y bloqueo temporal por intentos fallidos (CU-08, RN-41, RN-42).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditoriaService auditoriaService;

    @Value("${parking.security.max-intentos-fallidos:5}")
    private int maxIntentosFallidos;

    @Value("${parking.security.minutos-bloqueo:15}")
    private int minutosBloqueo;

    @Transactional(noRollbackFor = {CredencialesInvalidasException.class, AccesoDenegadoException.class})
    public AuthResponseDTO login(LoginRequestDTO request) {
        String username = request.username().trim();
        Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);

        if (usuario == null) {
            auditoriaService.registrar(null, "LOGIN_FALLIDO", "Usuario", username,
                    "Intento de inicio de sesión con usuario inexistente");
            throw new CredencialesInvalidasException("Credenciales inválidas");
        }

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            auditoriaService.registrar(usuario, "LOGIN_RECHAZADO", "Usuario", usuario.getIdUsuario(),
                    "Intento de acceso con cuenta suspendida");
            throw new AccesoDenegadoException("La cuenta se encuentra suspendida");
        }

        LocalDateTime ahora = LocalDateTime.now();
        if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora)) {
            auditoriaService.registrar(usuario, "LOGIN_BLOQUEADO", "Usuario", usuario.getIdUsuario(),
                    "Intento de acceso durante bloqueo temporal activo");
            throw new AccesoDenegadoException("La cuenta está bloqueada temporalmente por intentos fallidos");
        }

        if (!passwordEncoder.matches(request.password(), usuario.getPassword())) {
            registrarIntentoFallido(usuario, ahora);
            throw new CredencialesInvalidasException("Credenciales inválidas");
        }

        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);

        String token = jwtService.generarToken(usuario);
        auditoriaService.registrar(usuario, "LOGIN_EXITOSO", "Usuario", usuario.getIdUsuario(),
                "Inicio de sesión correcto con rol " + usuario.getRolUsuario().name());

        return new AuthResponseDTO(
                token,
                "Bearer",
                usuario.getIdUsuario(),
                usuario.getUsername(),
                usuario.getNombreCompleto(),
                usuario.getRolUsuario(),
                jwtService.extraerExpiracion(token)
        );
    }

    private void registrarIntentoFallido(Usuario usuario, LocalDateTime ahora) {
        int intentos = (usuario.getIntentosFallidos() != null ? usuario.getIntentosFallidos() : 0) + 1;
        usuario.setIntentosFallidos(intentos);

        String detalle = "Contraseña incorrecta (intento " + intentos + " de " + maxIntentosFallidos + ")";
        if (intentos >= maxIntentosFallidos) {
            usuario.setBloqueadoHasta(ahora.plusMinutes(minutosBloqueo));
            usuario.setIntentosFallidos(0);
            detalle = "Cuenta bloqueada temporalmente por " + minutosBloqueo + " minutos tras alcanzar el límite de intentos";
        }

        usuarioRepository.save(usuario);
        auditoriaService.registrar(usuario, "LOGIN_FALLIDO", "Usuario", usuario.getIdUsuario(), detalle);
    }
}
