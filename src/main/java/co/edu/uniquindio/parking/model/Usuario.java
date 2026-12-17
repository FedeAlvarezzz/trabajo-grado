package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.RolUsuario;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_usuario", nullable = false, length = 36)
    private String idUsuario;

    @Column(nullable = false, length = 30)
    private String username;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_usuario", nullable = false, length = 20)
    private RolUsuario rolUsuario;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;

}