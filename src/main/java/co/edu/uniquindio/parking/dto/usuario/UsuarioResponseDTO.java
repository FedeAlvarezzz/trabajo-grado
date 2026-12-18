package co.edu.uniquindio.parking.dto.usuario;

import co.edu.uniquindio.parking.model.enums.RolUsuario;
import java.time.LocalDateTime;

public record UsuarioResponseDTO(
        String idUsuario,
        String username,
        String nombreCompleto,
        String correo,
        RolUsuario rolUsuario,
        Boolean activo,
        LocalDateTime bloqueadoHasta
) {}