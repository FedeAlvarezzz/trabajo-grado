package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.model.Tarifa;
import co.edu.uniquindio.parking.model.TramoTarifa;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Motor determinístico de cálculo tarifario con soporte para intervalos configurables y tolerancia por hora (RN-15 a RN-20, RN-30).
 */
@Component
public class TarifaCalculadora {

    private static final long MINUTOS_DIA = 1440L;
    private static final long MINUTOS_HORA = 60L;

    public ResultadoCalculo calcular(Tarifa tarifa, LocalDateTime desde, LocalDateTime hasta, boolean aplicarCortesia) {
        if (desde == null || hasta == null || !hasta.isAfter(desde)) {
            return new ResultadoCalculo(0L, 0L, BigDecimal.ZERO);
        }

        long minutosTotales = Duration.between(desde, hasta).toMinutes();
        int minutosCortesia = tarifa.getMinutosCortesia() != null ? tarifa.getMinutosCortesia() : 0;

        if (aplicarCortesia && minutosCortesia > 0 && minutosTotales <= minutosCortesia) {
            return new ResultadoCalculo(minutosTotales, 0L, BigDecimal.ZERO);
        }

        long minutosEfectivos = Math.max(1L, minutosTotales);
        int minFraccion = Math.max(1, tarifa.getMinutosFraccion());
        long fraccionesCobradas = (minutosEfectivos + minFraccion - 1) / minFraccion;

        long ciclos24h = minutosEfectivos / MINUTOS_DIA;
        long minutosCiclo = minutosEfectivos % MINUTOS_DIA;

        BigDecimal total = tarifa.getTarifaPlena().multiply(BigDecimal.valueOf(ciclos24h));

        if (minutosCiclo > 0) {
            BigDecimal costoCiclo = calcularCicloDiario(tarifa, minutosCiclo, minFraccion);
            total = total.add(costoCiclo);
        }

        BigDecimal valorRedondeado = total.setScale(0, RoundingMode.HALF_UP);
        return new ResultadoCalculo(minutosTotales, fraccionesCobradas, valorRedondeado);
    }

    private BigDecimal calcularCicloDiario(Tarifa tarifa, long minutosCiclo, int minFraccion) {
        List<TramoTarifa> tramosOrdenados = tarifa.getTramos() == null
                ? List.of()
                : tarifa.getTramos().stream()
                        .sorted(Comparator.comparing(TramoTarifa::getMinutoDesde))
                        .toList();

        for (TramoTarifa tramo : tramosOrdenados) {
            if (minutosCiclo >= tramo.getMinutoDesde() && minutosCiclo <= tramo.getMinutoHasta()) {
                return tramo.getValor().min(tarifa.getTarifaPlena());
            }
        }

        int tolerancia = tarifa.getMinutosToleranciaHora() != null ? tarifa.getMinutosToleranciaHora() : 0;
        if (tolerancia > 0) {
            long horasCobradas = (minutosCiclo <= MINUTOS_HORA + tolerancia)
                    ? 1L
                    : (minutosCiclo - tolerancia + MINUTOS_HORA - 1) / MINUTOS_HORA;
            BigDecimal costo = tarifa.getValorHora().multiply(BigDecimal.valueOf(horasCobradas));
            if (!tramosOrdenados.isEmpty()) {
                TramoTarifa ultimo = tramosOrdenados.getLast();
                if (minutosCiclo > ultimo.getMinutoHasta()) {
                    costo = costo.max(ultimo.getValor());
                }
            }
            return costo.min(tarifa.getTarifaPlena());
        }

        if (!tramosOrdenados.isEmpty()) {
            TramoTarifa ultimo = tramosOrdenados.getLast();
            if (minutosCiclo > ultimo.getMinutoHasta()) {
                long excedente = minutosCiclo - ultimo.getMinutoHasta();
                BigDecimal costoExcedente = calcularPorHorasYFracciones(tarifa, excedente, minFraccion);
                return ultimo.getValor().add(costoExcedente).min(tarifa.getTarifaPlena());
            }
        }

        return calcularPorHorasYFracciones(tarifa, minutosCiclo, minFraccion).min(tarifa.getTarifaPlena());
    }

    private BigDecimal calcularPorHorasYFracciones(Tarifa tarifa, long minutos, int minFraccion) {
        long horasCompletas = minutos / MINUTOS_HORA;
        long minutosSobrantes = minutos % MINUTOS_HORA;
        long fraccionesSobrantes = (minutosSobrantes + minFraccion - 1) / minFraccion;

        BigDecimal costoHoras = tarifa.getValorHora().multiply(BigDecimal.valueOf(horasCompletas));
        BigDecimal costoFracciones = tarifa.getValorFraccion()
                .multiply(BigDecimal.valueOf(fraccionesSobrantes))
                .min(tarifa.getValorHora());

        return costoHoras.add(costoFracciones);
    }

    public record ResultadoCalculo(long minutosTotales, long fraccionesCobradas, BigDecimal valorCalculado) {
    }
}
