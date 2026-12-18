package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.pago.PagoResponseDTO;
import co.edu.uniquindio.parking.dto.reporte.*;
import co.edu.uniquindio.parking.dto.ticket.ReliquidacionResponseDTO;
import co.edu.uniquindio.parking.dto.vehiculo.IngresoResponseDTO;
import co.edu.uniquindio.parking.model.ModuloLPR;
import co.edu.uniquindio.parking.model.Pago;
import co.edu.uniquindio.parking.model.RegistroAuditoria;
import co.edu.uniquindio.parking.model.Ticket;
import co.edu.uniquindio.parking.model.enums.EstadoPago;
import co.edu.uniquindio.parking.model.enums.TipoEventoLPR;
import co.edu.uniquindio.parking.repository.ModuloLPRRepository;
import co.edu.uniquindio.parking.repository.PagoRepository;
import co.edu.uniquindio.parking.repository.RegistroAuditoriaRepository;
import co.edu.uniquindio.parking.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Generación de reportes consolidados, métricas LPR y consulta de bitácora de auditoría (CU-10, RF-16).
 */
@Service
@RequiredArgsConstructor
public class ReporteService {

    private final TicketRepository ticketRepository;
    private final PagoRepository pagoRepository;
    private final ModuloLPRRepository moduloLPRRepository;
    private final RegistroAuditoriaRepository registroAuditoriaRepository;

    @Transactional(readOnly = true)
    public ReporteResponseDTO generarReporte(TipoReporte tipo, LocalDateTime desde, LocalDateTime hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new IllegalArgumentException("El rango de fechas es inválido: 'desde' debe ser menor o igual a 'hasta'");
        }

        List<Ticket> tickets = ticketRepository.findByHoraIngresoBetweenOrderByHoraIngresoDesc(desde, hasta);
        List<Pago> pagosAprobados = pagoRepository.findByEstadoAndFechaPagoBetweenOrderByFechaPagoDesc(
                EstadoPago.APROBADO, desde, hasta);
        BigDecimal totalRecaudo = pagoRepository.sumarRecaudoPorEstadoYFechas(EstadoPago.APROBADO, desde, hasta)
                .orElse(BigDecimal.ZERO);

        List<ModuloLPR> capturasEntrada = moduloLPRRepository
                .findByTipoEventoAndFechaCapturaBetween(TipoEventoLPR.ENTRADA, desde, hasta);
        List<ModuloLPR> capturasSalida = moduloLPRRepository
                .findByTipoEventoAndFechaCapturaBetween(TipoEventoLPR.SALIDA, desde, hasta);
        long exitosas = moduloLPRRepository.countByExitosaAndFechaCapturaBetween(true, desde, hasta);
        long fallidas = moduloLPRRepository.countByExitosaAndFechaCapturaBetween(false, desde, hasta);
        long totalCapturas = exitosas + fallidas;
        double tasaExito = totalCapturas == 0 ? 0.0 : Math.round((exitosas * 10000.0) / totalCapturas) / 100.0;
        double tiempoPromedioMs = moduloLPRRepository.calcularTiempoPromedioProcesamientoMs(desde, hasta)
                .map(v -> Math.round(v * 100.0) / 100.0)
                .orElse(0.0);

        List<ReliquidacionResponseDTO> reliquidaciones = tickets.stream()
                .flatMap(t -> t.getReliquidaciones().stream())
                .map(r -> new ReliquidacionResponseDTO(
                        r.getIdReliquidacion(),
                        r.getTicket().getIdTicket(),
                        r.getTicket().getVehiculo().getPlaca(),
                        r.getTicket().getHoraMaxSalida(),
                        r.getMinutosExcedente(),
                        r.getMontoAdicional(),
                        r.getTicket().getEstado(),
                        r.getEstado(),
                        r.getFechaReliquidacion()
                ))
                .toList();

        BigDecimal totalReliquidaciones = reliquidaciones.stream()
                .map(ReliquidacionResponseDTO::montoExcedente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        ResumenTotalesDTO resumen = new ResumenTotalesDTO(
                tickets.size(),
                totalRecaudo,
                totalReliquidaciones,
                totalCapturas,
                tasaExito,
                tiempoPromedioMs
        );

        List<?> registros;
        List<SerieGraficoDTO> series;

        switch (tipo) {
            case INGRESOS -> {
                registros = pagosAprobados.stream()
                        .map(p -> new PagoResponseDTO(
                                p.getIdPago(),
                                p.getTicket().getIdTicket(),
                                p.getTicket().getVehiculo().getPlaca(),
                                p.getMontoTotal(),
                                p.getMetodoPago(),
                                p.getPasarela(),
                                p.getEntornoPago(),
                                p.getTokenPasarela(),
                                p.getCodigoAutorizacion(),
                                p.getEstado(),
                                p.getFechaPago(),
                                p.getTicket().getHoraMaxSalida(),
                                true
                        ))
                        .toList();
                series = agruparPagosPorDia(pagosAprobados);
            }
            case OCUPACION -> {
                registros = tickets.stream()
                        .map(t -> new IngresoResponseDTO(
                                t.getIdTicket(),
                                t.getVehiculo().getPlaca(),
                                t.getVehiculo().getTipoVehiculo(),
                                t.getCelda().getIdCelda(),
                                t.getCelda().getCodigo(),
                                t.getCelda().getZona(),
                                t.getHoraIngreso(),
                                t.getOrigenIngreso(),
                                t.getEstado()
                        ))
                        .toList();
                series = agruparTicketsPorDia(tickets);
            }
            case RELIQUIDACIONES -> {
                registros = reliquidaciones;
                series = List.of(new SerieGraficoDTO("Reliquidaciones", totalReliquidaciones));
            }
            case AUDITORIA -> {
                List<RegistroAuditoria> auditorias = registroAuditoriaRepository
                        .findByFechaHoraBetweenOrderByFechaHoraDesc(desde, hasta);
                registros = auditorias.stream()
                        .map(a -> new AuditoriaItemDTO(
                                a.getIdAuditoria(),
                                a.getUsuario() != null ? a.getUsuario().getUsername() : "SISTEMA",
                                a.getAccion(),
                                a.getEntidadAfectada(),
                                a.getIdRegistroAfectado(),
                                a.getMotivo(),
                                a.getFechaHora(),
                                a.getDireccionIp()
                        ))
                        .toList();
                series = List.of(new SerieGraficoDTO("Eventos Auditados", BigDecimal.valueOf(auditorias.size())));
            }
            case METRICAS_LPR -> {
                registros = List.of(
                        Map.of("evento", "ENTRADA", "cantidad", capturasEntrada.size()),
                        Map.of("evento", "SALIDA", "cantidad", capturasSalida.size()),
                        Map.of("evento", "EXITOSAS", "cantidad", exitosas),
                        Map.of("evento", "FALLIDAS", "cantidad", fallidas)
                );
                series = List.of(
                        new SerieGraficoDTO("Exitosas", BigDecimal.valueOf(exitosas)),
                        new SerieGraficoDTO("Fallidas", BigDecimal.valueOf(fallidas))
                );
            }
            default -> {
                registros = List.of();
                series = List.of();
            }
        }

        return new ReporteResponseDTO(tipo, desde, hasta, resumen, registros, series);
    }

    private List<SerieGraficoDTO> agruparPagosPorDia(List<Pago> pagos) {
        Map<LocalDate, BigDecimal> acumulado = new TreeMap<>();
        for (Pago pago : pagos) {
            LocalDate dia = pago.getFechaPago().toLocalDate();
            acumulado.merge(dia, pago.getMontoTotal(), BigDecimal::add);
        }
        return acumulado.entrySet().stream()
                .map(e -> new SerieGraficoDTO(e.getKey().toString(), e.getValue()))
                .toList();
    }

    private List<SerieGraficoDTO> agruparTicketsPorDia(List<Ticket> tickets) {
        Map<LocalDate, Long> conteo = tickets.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getHoraIngreso().toLocalDate(),
                        TreeMap::new,
                        Collectors.counting()
                ));
        return conteo.entrySet().stream()
                .map(e -> new SerieGraficoDTO(e.getKey().toString(), BigDecimal.valueOf(e.getValue())))
                .toList();
    }
}
