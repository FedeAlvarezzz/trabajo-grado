package co.edu.uniquindio.parking.dto.auth;

import co.edu.uniquindio.parking.model.enums.RolUsuario;
import java.time.Instant;

public record AuthResponseDTO(
        String jwtToken,
        String tokenType,
        String idUsuario,
        String username,
        String nombreCompleto,
        RolUsuario rol,
        Instant expiracion
) {}