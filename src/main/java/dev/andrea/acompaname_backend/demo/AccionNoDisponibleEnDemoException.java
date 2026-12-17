package dev.andrea.acompaname_backend.demo;

// Una cuenta de la demostración ha intentado una acción marcada con @NoDisponibleEnDemo (ACOM-309).
// El GlobalExceptionHandler la convierte en un 403 con este mensaje, que el front enseña tal cual.
public class AccionNoDisponibleEnDemoException extends RuntimeException {

    public static final String MENSAJE = "Esta acción no está disponible en la cuenta de demostración.";

    public AccionNoDisponibleEnDemoException() {
        super(MENSAJE);
    }
}
