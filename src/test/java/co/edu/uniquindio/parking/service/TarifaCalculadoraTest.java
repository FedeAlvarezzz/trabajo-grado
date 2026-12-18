package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.model.Tarifa;
import co.edu.uniquindio.parking.model.TramoTarifa;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TarifaCalculadoraTest {

    private final TarifaCalculadora calculadora = new TarifaCalculadora();

    private Tarifa crearTarifaBase() {
        return Tarifa.builder()
                .tipoVehiculo(TipoVehiculo.CARRO)
                .valorFraccion(new BigDecimal("1500"))
                .valorHora(new BigDecimal("4500"))
                .tarifaPlena(new BigDecimal("25000"))
                .minutosFraccion(15)
                .minutosCortesia(5)
                .minutosGracia(15)
                .minutosToleranciaHora(0)
                .build();
    }

    private Tarifa crearTarifaMotoConTramosYTolerancia() {
        Tarifa tarifa = Tarifa.builder()
                .tipoVehiculo(TipoVehiculo.MOTO)
                .valorFraccion(new BigDecimal("1600"))
                .valorHora(new BigDecimal("1600"))
                .tarifaPlena(new BigDecimal("10000"))
                .minutosFraccion(60)
                .minutosCortesia(0)
                .minutosGracia(15)
                .minutosToleranciaHora(10)
                .build();
        tarifa.setTramos(List.of(
                TramoTarifa.builder()
                        .tarifa(tarifa)
                        .minutoDesde(1)
                        .minutoHasta(10)
                        .valor(new BigDecimal("1000"))
                        .descripcion("Primeros 10 min")
                        .build()
        ));
        return tarifa;
    }

    @Test
    void dentroDeMinutosCortesiaDebeCobrarCero() {
        Tarifa tarifa = crearTarifaBase();
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 10, 10, 0);

        var resultado = calculadora.calcular(tarifa, inicio, inicio.plusMinutes(5), true);

        assertEquals(BigDecimal.ZERO, resultado.valorCalculado());
        assertEquals(0L, resultado.fraccionesCobradas());
    }

    @Test
    void fraccionIniciadaSeCobraCompletaSinCortesiaEnReliquidacion() {
        Tarifa tarifa = crearTarifaBase();
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 10, 10, 0);

        var resultado = calculadora.calcular(tarifa, inicio, inicio.plusMinutes(3), false);

        assertEquals(new BigDecimal("1500"), resultado.valorCalculado());
        assertEquals(1L, resultado.fraccionesCobradas());
    }

    @Test
    void horaMasFraccionYTopesDeHoraYTarifaPlena() {
        Tarifa tarifa = crearTarifaBase();
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 10, 8, 0);

        // 75 min = 1 hora (4500) + 1 fraccion (1500) = 6000
        var unaHoraQuince = calculadora.calcular(tarifa, inicio, inicio.plusMinutes(75), true);
        assertEquals(new BigDecimal("6000"), unaHoraQuince.valorCalculado());

        // 10 horas superan tarifa plena (25000), debe topar en 25000
        var diezHoras = calculadora.calcular(tarifa, inicio, inicio.plusHours(10), true);
        assertEquals(new BigDecimal("25000"), diezHoras.valorCalculado());
    }

    @Test
    void tarifaMotoConPrimeros10MinutosYTolerancia10MinutosPorHora() {
        Tarifa tarifa = crearTarifaMotoConTramosYTolerancia();
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 10, 9, 0);

        // 1 a 10 min -> 1000
        assertEquals(new BigDecimal("1000"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(8), true).valorCalculado());
        assertEquals(new BigDecimal("1000"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(10), true).valorCalculado());

        // 11 a 70 min (1 hora + 10 min de tolerancia) -> sigue en 1600
        assertEquals(new BigDecimal("1600"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(11), true).valorCalculado());
        assertEquals(new BigDecimal("1600"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(70), true).valorCalculado());

        // Minuto 71 -> salta a la segunda hora (3200) y se mantiene hasta 130 (2h 10m)
        assertEquals(new BigDecimal("3200"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(71), true).valorCalculado());
        assertEquals(new BigDecimal("3200"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(130), true).valorCalculado());

        // Minuto 131 -> salta a tercera hora (4800)
        assertEquals(new BigDecimal("4800"), calculadora.calcular(tarifa, inicio, inicio.plusMinutes(131), true).valorCalculado());
    }
}
