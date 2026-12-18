package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.celda.CambioEstadoCeldaRequestDTO;
import co.edu.uniquindio.parking.dto.celda.CeldaOcupacionDTO;
import co.edu.uniquindio.parking.dto.celda.CeldaRequestDTO;
import co.edu.uniquindio.parking.dto.celda.OcupacionResumenResponseDTO;
import co.edu.uniquindio.parking.exception.ConflictoNegocioException;
import co.edu.uniquindio.parking.exception.RecursoNoEncontradoException;
import co.edu.uniquindio.parking.model.Celda;
import co.edu.uniquindio.parking.model.Ticket;
import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import co.edu.uniquindio.parking.repository.CeldaRepository;
import co.edu.uniquindio.parking.repository.TicketRepository;
import co.edu.uniquindio.parking.security.SecurityContextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Administración de celdas, cálculo de ocupación y gestión manual con consistencia transaccional (CU-04, CU-11, RN-07 a RN-14).
 */
@Service
@RequiredArgsConstructor
public class CeldaService {

    public static final List<EstadoAcceso> ESTADOS_TICKET_ABIERTOS = List.of(
            EstadoAcceso.ACTIVO,
            EstadoAcceso.PAGADO,
            EstadoAcceso.RELIQUIDACION
    );

    private final CeldaRepository celdaRepository;
    private final TicketRepository ticketRepository;
    private final SecurityContextUtils securityContextUtils;
    private final AuditoriaService auditoriaService;
    private final NotificacionTiempoRealService notificacionTiempoRealService;

    @Transactional
    public CeldaOcupacionDTO crearCelda(CeldaRequestDTO request) {
        String codigo = request.codigo().trim().toUpperCase();
        if (celdaRepository.findByCodigo(codigo).isPresent()) {
            throw new ConflictoNegocioException("Ya existe una celda con el código " + codigo);
        }

        Celda celda = Celda.builder()
                .codigo(codigo)
                .zona(request.zona().trim().toUpperCase())
                .tipoPermitido(request.tipoPermitido())
                .estado(EstadoCelda.LIBRE)
                .build();

        Celda guardada = celdaRepository.save(celda);
        Usuario usuarioActual = securityContextUtils.obtenerUsuarioActual().orElse(null);
        auditoriaService.registrar(usuarioActual, "CREAR_CELDA", "Celda", guardada.getIdCelda(),
                "Creación de celda " + guardada.getCodigo() + " (" + guardada.getTipoPermitido() + ")");
        notificacionTiempoRealService.notificarCambioCelda(guardada, null);

        return new CeldaOcupacionDTO(
                guardada.getIdCelda(),
                guardada.getCodigo(),
                guardada.getZona(),
                guardada.getTipoPermitido(),
                guardada.getEstado(),
                null,
                null
        );
    }

    @Transactional(readOnly = true)
    public OcupacionResumenResponseDTO obtenerResumenOcupacion() {
        List<Celda> celdas = celdaRepository.findAllByOrderByCodigoAsc();
        Map<String, Ticket> ticketsPorCelda = ticketRepository
                .findByEstadoInOrderByHoraIngresoDesc(ESTADOS_TICKET_ABIERTOS)
                .stream()
                .collect(Collectors.toMap(
                        t -> t.getCelda().getIdCelda(),
                        Function.identity(),
                        (primero, segundo) -> primero
                ));

        long libres = 0;
        long ocupadas = 0;
        long mantenimiento = 0;

        List<CeldaOcupacionDTO> detalle = celdas.stream().map(celda -> {
            Ticket ticket = ticketsPorCelda.get(celda.getIdCelda());
            return new CeldaOcupacionDTO(
                    celda.getIdCelda(),
                    celda.getCodigo(),
                    celda.getZona(),
                    celda.getTipoPermitido(),
                    celda.getEstado(),
                    ticket != null ? ticket.getVehiculo().getPlaca() : null,
                    ticket != null ? ticket.getHoraIngreso() : null
            );
        }).toList();

        for (Celda celda : celdas) {
            switch (celda.getEstado()) {
                case LIBRE -> libres++;
                case OCUPADA -> ocupadas++;
                case MANTENIMIENTO -> mantenimiento++;
            }
        }

        // RN-11: las celdas en MANTENIMIENTO se excluyen del denominador
        long celdasOperativas = libres + ocupadas;
        double porcentaje = celdasOperativas == 0
                ? 0.0
                : Math.round((ocupadas * 10000.0) / celdasOperativas) / 100.0;

        return new OcupacionResumenResponseDTO(
                celdas.size(),
                libres,
                ocupadas,
                mantenimiento,
                porcentaje,
                detalle
        );
    }

    @Transactional
    public CeldaOcupacionDTO cambiarEstadoManual(String idCelda, CambioEstadoCeldaRequestDTO request) {
        Celda celda = celdaRepository.findByIdWithLock(idCelda)
                .orElseThrow(() -> new RecursoNoEncontradoException("Celda no encontrada: " + idCelda));

        EstadoCelda estadoAnterior = celda.getEstado();
        EstadoCelda nuevoEstado = request.nuevoEstado();

        if (nuevoEstado == EstadoCelda.OCUPADA) {
            throw new ConflictoNegocioException("Una celda no puede marcarse manualmente como OCUPADA sin un ticket de ingreso");
        }
        if (estadoAnterior == nuevoEstado) {
            throw new ConflictoNegocioException("La celda ya se encuentra en estado " + nuevoEstado);
        }

        Usuario usuarioActual = securityContextUtils.obtenerUsuarioActual().orElse(null);
        Ticket ticketAsociado = ticketRepository.findByCeldaIdCeldaAndEstadoIn(idCelda, ESTADOS_TICKET_ABIERTOS)
                .orElse(null);

        if (nuevoEstado == EstadoCelda.MANTENIMIENTO) {
            // RN-08 / RN-14: No existe transición directa OCUPADA -> MANTENIMIENTO
            if (estadoAnterior == EstadoCelda.OCUPADA || ticketAsociado != null) {
                throw new ConflictoNegocioException(
                        "No se puede inhabilitar por mantenimiento una celda ocupada o con ticket abierto");
            }
            celda.setEstado(EstadoCelda.MANTENIMIENTO);
            celdaRepository.save(celda);
            auditoriaService.registrar(usuarioActual, "INHABILITAR_CELDA", "Celda", celda.getIdCelda(),
                    "Cambio " + estadoAnterior + " -> MANTENIMIENTO. Motivo: " + request.motivo());
        } else if (nuevoEstado == EstadoCelda.LIBRE) {
            if (ticketAsociado != null) {
                // CU-11 flujo 4b / RN-14: Liberación forzada deja el ticket señalado para revisión en auditoría
                ticketAsociado.setEstado(EstadoAcceso.CANCELADO);
                ticketAsociado.setHoraEgreso(LocalDateTime.now());
                ticketAsociado.setObservaciones("LIBERACION_FORZADA_CELDA: " + request.motivo());
                ticketRepository.save(ticketAsociado);

                auditoriaService.registrar(usuarioActual, "LIBERACION_FORZADA_CELDA", "Ticket",
                        ticketAsociado.getIdTicket(),
                        "Celda " + celda.getCodigo() + " liberada manualmente con ticket abierto ("
                                + ticketAsociado.getVehiculo().getPlaca() + "). Motivo: " + request.motivo());
            } else {
                auditoriaService.registrar(usuarioActual, "HABILITAR_CELDA", "Celda", celda.getIdCelda(),
                        "Cambio " + estadoAnterior + " -> LIBRE. Motivo: " + request.motivo());
            }
            celda.setEstado(EstadoCelda.LIBRE);
            celdaRepository.save(celda);
        }

        notificacionTiempoRealService.notificarCambioCelda(celda, null);

        return new CeldaOcupacionDTO(
                celda.getIdCelda(),
                celda.getCodigo(),
                celda.getZona(),
                celda.getTipoPermitido(),
                celda.getEstado(),
                null,
                null
        );
    }
}
