package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.model.enums.RolUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {
    Optional<Usuario> findByUsername(String username);
    Optional<Usuario> findByUsernameAndActivoTrue(String username);
    boolean existsByUsername(String username);
    Optional<Usuario> findByCorreo(String correo);
    boolean existsByCorreo(String correo);
    List<Usuario> findByRolUsuarioAndActivoTrue(RolUsuario rolUsuario);
}