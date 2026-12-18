package co.edu.uniquindio.parking.util;

/**
 * Utilidades para la estandarización y validación del formato de placas vehiculares colombianas (RN-02, RN-03).
 */
public final class PlacaUtils {

    /**
     * Formato colombiano: carro (AAA999), moto vigente (AAA99A) y moto anterior (AAA99).
     */
    public static final String PLACA_COLOMBIA_REGEX = "^[A-Z]{3}[0-9]{2}[0-9A-Z]?$";

    private PlacaUtils() {
    }

    /**
     * Normaliza la placa a mayúsculas y elimina espacios y guiones antes de validar o persistir (RN-03).
     */
    public static String normalizar(String placa) {
        if (placa == null) {
            return null;
        }
        return placa.trim().toUpperCase().replaceAll("[\\s-]+", "");
    }
}
