package co.edu.uniquindio.parking.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlacaUtilsTest {

    @Test
    void normalizarDebeEliminarEspaciosGuionesYConvertirAMayusculas() {
        assertEquals("ABC123", PlacaUtils.normalizar(" abc-123 "));
        assertEquals("XYZ99A", PlacaUtils.normalizar("xyz 99a"));
        assertNull(PlacaUtils.normalizar(null));
    }

    @Test
    void regexDebeAceptarFormatosColombianosCarroYMoto() {
        assertTrue("ABC123".matches(PlacaUtils.PLACA_COLOMBIA_REGEX));
        assertTrue("ABC12D".matches(PlacaUtils.PLACA_COLOMBIA_REGEX));
        assertTrue("ABC12".matches(PlacaUtils.PLACA_COLOMBIA_REGEX));
        assertFalse("AB1234".matches(PlacaUtils.PLACA_COLOMBIA_REGEX));
    }
}
