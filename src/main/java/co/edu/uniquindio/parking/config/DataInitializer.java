package co.edu.uniquindio.parking.config;

import co.edu.uniquindio.parking.model.Celda;
import co.edu.uniquindio.parking.model.Tarifa;
import co.edu.uniquindio.parking.model.TramoTarifa;
import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import co.edu.uniquindio.parking.model.enums.RolUsuario;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import co.edu.uniquindio.parking.repository.CeldaRepository;
import co.edu.uniquindio.parking.repository.TarifaRepository;
import co.edu.uniquindio.parking.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Inicializa datos base de desarrollo (usuarios iniciales, tarifas y celdas) si la base de datos está vacía.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final TarifaRepository tarifaRepository;
    private final CeldaRepository celdaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Usuario admin = inicializarUsuarios();
        inicializarTarifas(admin);
        inicializarCeldas();
    }

    private Usuario inicializarUsuarios() {
        if (usuarioRepository.count() > 0) {
            return usuarioRepository.findByRolUsuarioAndActivoTrue(RolUsuario.ADMINISTRADOR)
                    .stream()
                    .findFirst()
                    .orElse(null);
        }

        Usuario admin = Usuario.builder()
                .username("admin")
                .nombreCompleto("Administrador Parqueadero El Lobo")
                .correo("admin@parqueaderoellobo.local")
                .password(passwordEncoder.encode("Admin123*"))
                .rolUsuario(RolUsuario.ADMINISTRADOR)
                .activo(true)
                .build();

        Usuario operario = Usuario.builder()
                .username("operario")
                .nombreCompleto("Operario Turno Día")
                .correo("operario@parqueaderoellobo.local")
                .password(passwordEncoder.encode("Operario123*"))
                .rolUsuario(RolUsuario.OPERARIO)
                .activo(true)
                .build();

        usuarioRepository.saveAll(List.of(admin, operario));
        log.info("Usuarios base creados: 'admin' y 'operario' (cambiar credenciales en entorno productivo)");
        return admin;
    }

    private void inicializarTarifas(Usuario admin) {
        if (tarifaRepository.count() > 0) {
            return;
        }

        LocalDateTime ahora = LocalDateTime.now();
        Tarifa tarifaCarro = Tarifa.builder()
                .tipoVehiculo(TipoVehiculo.CARRO)
                .valorFraccion(new BigDecimal("1500"))
                .valorHora(new BigDecimal("4500"))
                .tarifaPlena(new BigDecimal("25000"))
                .minutosFraccion(15)
                .minutosCortesia(0)
                .minutosGracia(15)
                .minutosToleranciaHora(10)
                .vigenciaDesde(ahora)
                .activa(true)
                .usuario(admin)
                .build();

        Tarifa tarifaMoto = Tarifa.builder()
                .tipoVehiculo(TipoVehiculo.MOTO)
                .valorFraccion(new BigDecimal("1600"))
                .valorHora(new BigDecimal("1600"))
                .tarifaPlena(new BigDecimal("10000"))
                .minutosFraccion(60)
                .minutosCortesia(0)
                .minutosGracia(15)
                .minutosToleranciaHora(10)
                .vigenciaDesde(ahora)
                .activa(true)
                .usuario(admin)
                .build();

        tarifaMoto.getTramos().add(TramoTarifa.builder()
                .tarifa(tarifaMoto)
                .minutoDesde(1)
                .minutoHasta(10)
                .valor(new BigDecimal("1000"))
                .descripcion("Primeros 10 minutos")
                .build());

        tarifaRepository.saveAll(List.of(tarifaCarro, tarifaMoto));
        log.info("Tarifas base inicializadas para CARRO y MOTO");
    }

    private void inicializarCeldas() {
        if (celdaRepository.count() > 0) {
            return;
        }

        for (int i = 1; i <= 10; i++) {
            celdaRepository.save(Celda.builder()
                    .codigo(String.format("C-%02d", i))
                    .zona("ZONA_CARROS")
                    .tipoPermitido(TipoVehiculo.CARRO)
                    .estado(EstadoCelda.LIBRE)
                    .build());
        }
        for (int i = 1; i <= 10; i++) {
            celdaRepository.save(Celda.builder()
                    .codigo(String.format("M-%02d", i))
                    .zona("ZONA_MOTOS")
                    .tipoPermitido(TipoVehiculo.MOTO)
                    .estado(EstadoCelda.LIBRE)
                    .build());
        }
        log.info("20 celdas base inicializadas (C-01..C-10 y M-01..M-10)");
    }
}
