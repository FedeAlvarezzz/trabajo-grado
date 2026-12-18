package co.edu.uniquindio.parking.dto.usuario;

import co.edu.uniquindio.parking.model.enums.RolUsuario;
import jakarta.validation.constraints.*;

public record UsuarioUpdateRequestDTO(
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 100)
        String nombreCompleto,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo inválido")
        @Size(max = 120)
        String correo,

        @Size(min = 8, max = 100, message = "La nueva contraseña debe tener al menos 8 caracteres")
        String nuevaPassword,

        @NotNull(message = "El rol es obligatorio")
        RolUsuario rolUsuario,

        @NotNull(message = "El estado activo es obligatorio")
        Boolean activo
) {}