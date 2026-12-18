package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.tarifa.TarifaRequestDTO;
import co.edu.uniquindio.parking.dto.tarifa.TarifaResponseDTO;
import co.edu.uniquindio.parking.dto.tarifa.TramoTarifaRequestDTO;
import co.edu.uniquindio.parking.dto.tarifa.TramoTarifaResponseDTO;
import co.edu.uniquindio.parking.exception.ConflictoNegocioException;
import co.edu.uniquindio.parking.exception.RecursoNoEncontradoException;
import co.edu.uniquindio.parking.model.Tarifa;
import co.edu.uniquindio.parking.model.TramoTarifa;
import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import co.edu.uniquindio.parking.repository.TarifaRepository;
import co.edu.uniquindio.parking.security.SecurityContextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Gestión de parámetros tarifarios vigentes e intervalos configurables por categoría (CU-09, RF-15, RN-15 a RN-21).
 */
@Service
@RequiredArgsConstructor
public class TarifaService {

    private final TarifaRepository tarifaRepository;
    private final SecurityContextUtils securityContextUtils;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<TarifaResponseDTO> listarActivas() {
        return tarifaRepository.findByActivaTrue().stream()
                .map(this::mapearAResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TarifaResponseDTO> listarHistorialPorTipo(TipoVehiculo tipoVehiculo) {
        return tarifaRepository.findByTipoVehiculoOrderByVigenciaDesdeDesc(tipoVehiculo).stream()
                .map(this::mapearAResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Tarifa obtenerEntidadActiva(TipoVehiculo tipoVehiculo) {
        return tarifaRepository.findFirstByTipoVehiculoAndActivaTrueOrderByVigenciaDesdeDesc(tipoVehiculo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una tarifa activa configurada para " + tipoVehiculo));
    }

    @Transactional
    public TarifaResponseDTO configurarTarifa(TarifaRequestDTO request) {
        List<TramoTarifaRequestDTO> tramosOrdenados = validarYOrdenarTramos(request);
        validarCoherenciaTarifa(request);

        LocalDateTime ahora = LocalDateTime.now();
        Usuario usuarioActual = securityContextUtils.obtenerUsuarioActual().orElse(null);

        tarifaRepository.findFirstByTipoVehiculoAndActivaTrueOrderByVigenciaDesdeDesc(request.tipoVehiculo())
                .ifPresent(anterior -> {
                    anterior.setActiva(false);
                    anterior.setVigenciaHasta(ahora);
                    tarifaRepository.saveAndFlush(anterior);
                });

        Tarifa nueva = Tarifa.builder()
                .tipoVehiculo(request.tipoVehiculo())
                .valorFraccion(request.valorFraccion())
                .valorHora(request.valorHora())
                .tarifaPlena(request.tarifaPlena())
                .minutosFraccion(request.minutosFraccion())
                .minutosCortesia(request.minutosCortesia())
                .minutosGracia(request.minutosGracia())
                .minutosToleranciaHora(request.minutosToleranciaHora())
                .vigenciaDesde(ahora)
                .activa(true)
                .usuario(usuarioActual)
                .tramos(new ArrayList<>())
                .build();

        for (TramoTarifaRequestDTO tramoDto : tramosOrdenados) {
            nueva.getTramos().add(TramoTarifa.builder()
                    .tarifa(nueva)
                    .minutoDesde(tramoDto.minutoDesde())
                    .minutoHasta(tramoDto.minutoHasta())
                    .valor(tramoDto.valor())
                    .descripcion(tramoDto.descripcion())
                    .build());
        }

        Tarifa guardada = tarifaRepository.save(nueva);
        String motivo = (request.motivo() != null && !request.motivo().isBlank())
                ? request.motivo()
                : "Actualización de tarifa vigente para " + request.tipoVehiculo();
        auditoriaService.registrar(usuarioActual, "ACTUALIZAR_TARIFA", "Tarifa", guardada.getIdTarifa(), motivo);

        return mapearAResponse(guardada);
    }

    private void validarCoherenciaTarifa(TarifaRequestDTO request) {
        if (request.valorFraccion().compareTo(request.valorHora()) > 0) {
            throw new ConflictoNegocioException("El valor por fracción no puede superar el valor por hora");
        }
        if (request.valorHora().compareTo(request.tarifaPlena()) > 0) {
            throw new ConflictoNegocioException("El valor por hora no puede superar la tarifa plena");
        }
        if (request.minutosFraccion() > 60) {
            throw new ConflictoNegocioException("Los minutos por fracción no pueden ser mayores a 60");
        }
        if (request.minutosCortesia() >= request.minutosFraccion() && request.minutosCortesia() > 0) {
            throw new ConflictoNegocioException(
                    "Los minutos de cortesía deben ser menores que la fracción cobrable para evitar solapamientos");
        }
    }

    private List<TramoTarifaRequestDTO> validarYOrdenarTramos(TarifaRequestDTO request) {
        if (request.tramos() == null || request.tramos().isEmpty()) {
            return List.of();
        }

        List<TramoTarifaRequestDTO> ordenados = request.tramos().stream()
                .sorted(Comparator.comparing(TramoTarifaRequestDTO::minutoDesde))
                .toList();

        TramoTarifaRequestDTO primero = ordenados.getFirst();
        if (primero.minutoDesde() != 1) {
            throw new ConflictoNegocioException("El primer intervalo de tarifa debe iniciar en el minuto 1");
        }

        TramoTarifaRequestDTO anterior = null;
        for (TramoTarifaRequestDTO actual : ordenados) {
            if (actual.minutoHasta() < actual.minutoDesde()) {
                throw new ConflictoNegocioException(
                        "En cada tramo, minutoHasta debe ser mayor o igual a minutoDesde");
            }
            if (actual.valor().compareTo(request.tarifaPlena()) > 0) {
                throw new ConflictoNegocioException(
                        "El valor de un intervalo no puede superar la tarifa plena de 24 horas");
            }
            if (anterior != null) {
                if (actual.minutoDesde() <= anterior.minutoHasta()) {
                    throw new ConflictoNegocioException(
                            "Los intervalos de tarifa no pueden solaparse (" + anterior.minutoHasta()
                                    + " vs " + actual.minutoDesde() + ")");
                }
                if (actual.minutoDesde() != anterior.minutoHasta() + 1) {
                    throw new ConflictoNegocioException(
                            "Los intervalos deben ser contiguos sin huecos (después del minuto "
                                    + anterior.minutoHasta() + " debe seguir " + (anterior.minutoHasta() + 1) + ")");
                }
            }
            anterior = actual;
        }

        return ordenados;
    }

    private TarifaResponseDTO mapearAResponse(Tarifa tarifa) {
        List<TramoTarifaResponseDTO> tramos = tarifa.getTramos() == null
                ? List.of()
                : tarifa.getTramos().stream()
                        .sorted(Comparator.comparing(TramoTarifa::getMinutoDesde))
                        .map(t -> new TramoTarifaResponseDTO(
                                t.getIdTramo(),
                                t.getMinutoDesde(),
                                t.getMinutoHasta(),
                                t.getValor(),
                                t.getDescripcion()
                        ))
                        .toList();

        return new TarifaResponseDTO(
                tarifa.getIdTarifa(),
                tarifa.getTipoVehiculo(),
                tarifa.getValorFraccion(),
                tarifa.getValorHora(),
                tarifa.getTarifaPlena(),
                tarifa.getMinutosFraccion(),
                tarifa.getMinutosCortesia(),
                tarifa.getMinutosGracia(),
                tarifa.getMinutosToleranciaHora(),
                tramos,
                tarifa.getVigenciaDesde(),
                tarifa.getVigenciaHasta(),
                tarifa.getActiva()
        );
    }
}
