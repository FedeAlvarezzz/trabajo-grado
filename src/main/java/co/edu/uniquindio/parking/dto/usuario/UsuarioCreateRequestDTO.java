package co.edu.uniquindio.parking.dto.usuario;

import co.edu.uniquindio.parking.model.enums.RolUsuario;
import jakarta.validation.constraints.*;

public record UsuarioCreateRequestDTO(
        @NotBlank(message = "El username es obligatorio")
        @Size(min = 3, max = 50, message = "El username debe tener entre 3 y 50 caracteres")
        String username,

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 100)
        String nombreCompleto,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo inválido")
        @Size(max = 120)
        String correo,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 100, message = "La contraseña debe tener al menos 8 caracteres")
        String password,

        @NotNull(message = "El rol es obligatorio")
        RolUsuario rolUsuario,

        Boolean activo
) {}