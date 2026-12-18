package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.usuario.UsuarioCreateRequestDTO;
import co.edu.uniquindio.parking.dto.usuario.UsuarioResponseDTO;
import co.edu.uniquindio.parking.dto.usuario.UsuarioUpdateRequestDTO;
import co.edu.uniquindio.parking.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Administración de usuarios del sistema por parte del Administrador (CU-12, RF-18).
 */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public ResponseEntity<List<UsuarioResponseDTO>> listarUsuarios() {
        return ResponseEntity.ok(usuarioService.listarUsuarios());
    }

    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> crearUsuario(@Valid @RequestBody UsuarioCreateRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crearUsuario(request));
    }

    @PutMapping("/{idUsuario}")
    public ResponseEntity<UsuarioResponseDTO> actualizarUsuario(
            @PathVariable String idUsuario,
            @Valid @RequestBody UsuarioUpdateRequestDTO request) {
        return ResponseEntity.ok(usuarioService.actualizarUsuario(idUsuario, request));
    }
}
