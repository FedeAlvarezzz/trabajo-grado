package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.usuario.UsuarioCreateRequestDTO;
import co.edu.uniquindio.parking.dto.usuario.UsuarioResponseDTO;
import co.edu.uniquindio.parking.dto.usuario.UsuarioUpdateRequestDTO;
import co.edu.uniquindio.parking.exception.ConflictoNegocioException;
import co.edu.uniquindio.parking.exception.RecursoNoEncontradoException;
import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.model.enums.RolUsuario;
import co.edu.uniquindio.parking.repository.UsuarioRepository;
import co.edu.uniquindio.parking.security.SecurityContextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Administración de cuentas de usuario y roles operativos (CU-12, RF-18, RN-37 a RN-41).
 */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextUtils securityContextUtils;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarUsuarios() {
        return usuarioRepository.findAll().stream()
                .map(this::mapearAResponse)
                .toList();
    }

    @Transactional
    public UsuarioResponseDTO crearUsuario(UsuarioCreateRequestDTO request) {
        String username = request.username().trim();
        String correo = request.correo().trim().toLowerCase();

        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictoNegocioException("El nombre de usuario '" + username + "' ya está registrado");
        }
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new ConflictoNegocioException("El correo '" + correo + "' ya está registrado");
        }

        Usuario nuevo = Usuario.builder()
                .username(username)
                .nombreCompleto(request.nombreCompleto().trim())
                .correo(correo)
                .password(passwordEncoder.encode(request.password()))
                .rolUsuario(request.rolUsuario())
                .activo(request.activo() != null ? request.activo() : true)
                .build();

        Usuario guardado = usuarioRepository.save(nuevo);
        Usuario actor = securityContextUtils.obtenerUsuarioActual().orElse(null);
        auditoriaService.registrar(actor, "CREAR_USUARIO", "Usuario", guardado.getIdUsuario(),
                "Creación de cuenta " + guardado.getUsername() + " con rol " + guardado.getRolUsuario().name());

        return mapearAResponse(guardado);
    }

    @Transactional
    public UsuarioResponseDTO actualizarUsuario(String idUsuario, UsuarioUpdateRequestDTO request) {
        Usuario objetivo = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + idUsuario));

        String correoNuevo = request.correo().trim().toLowerCase();
        usuarioRepository.findByCorreo(correoNuevo)
                .filter(existente -> !existente.getIdUsuario().equals(idUsuario))
                .ifPresent(duplicado -> {
                    throw new ConflictoNegocioException("El correo '" + correoNuevo + "' ya está en uso");
                });

        Usuario actor = securityContextUtils.obtenerUsuarioActual().orElse(null);
        validarProteccionAdministrativa(objetivo, request, actor);

        objetivo.setNombreCompleto(request.nombreCompleto().trim());
        objetivo.setCorreo(correoNuevo);
        objetivo.setRolUsuario(request.rolUsuario());
        objetivo.setActivo(request.activo());

        if (Boolean.TRUE.equals(request.activo())) {
            objetivo.setIntentosFallidos(0);
            objetivo.setBloqueadoHasta(null);
        }

        if (request.nuevaPassword() != null && !request.nuevaPassword().isBlank()) {
            objetivo.setPassword(passwordEncoder.encode(request.nuevaPassword()));
        }

        Usuario actualizado = usuarioRepository.save(objetivo);
        auditoriaService.registrar(actor, "ACTUALIZAR_USUARIO", "Usuario", actualizado.getIdUsuario(),
                "Actualización de cuenta " + actualizado.getUsername()
                        + " (rol=" + actualizado.getRolUsuario().name() + ", activo=" + actualizado.getActivo() + ")");

        return mapearAResponse(actualizado);
    }

    private void validarProteccionAdministrativa(Usuario objetivo, UsuarioUpdateRequestDTO request, Usuario actor) {
        if (actor != null && actor.getIdUsuario().equals(objetivo.getIdUsuario()) && !Boolean.TRUE.equals(request.activo())) {
            throw new ConflictoNegocioException("No puede suspender su propia cuenta");
        }

        boolean eraAdminActivo = objetivo.getRolUsuario() == RolUsuario.ADMINISTRADOR
                && Boolean.TRUE.equals(objetivo.getActivo());
        boolean dejaraDeSerAdminActivo = request.rolUsuario() != RolUsuario.ADMINISTRADOR
                || !Boolean.TRUE.equals(request.activo());

        if (eraAdminActivo && dejaraDeSerAdminActivo) {
            long adminsActivos = usuarioRepository.findByRolUsuarioAndActivoTrue(RolUsuario.ADMINISTRADOR).size();
            if (adminsActivos <= 1) {
                throw new ConflictoNegocioException(
                        "No se puede suspender ni degradar al último administrador activo del sistema");
            }
        }
    }

    private UsuarioResponseDTO mapearAResponse(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getIdUsuario(),
                usuario.getUsername(),
                usuario.getNombreCompleto(),
                usuario.getCorreo(),
                usuario.getRolUsuario(),
                usuario.getActivo(),
                usuario.getBloqueadoHasta()
        );
    }
}
