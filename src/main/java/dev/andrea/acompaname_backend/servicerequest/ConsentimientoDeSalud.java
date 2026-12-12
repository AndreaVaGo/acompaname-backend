package dev.andrea.acompaname_backend.servicerequest;

// Versión del texto de consentimiento que ve la familia al enviar una solicitud.
// Si el texto de la casilla cambia en el front, se cambia aquí también, para saber
// qué texto aceptó cada familia (RGPD, artículo 9: datos de salud con consentimiento explícito)
public final class ConsentimientoDeSalud {

    public static final String VERSION_ACTUAL = "2026-12-2";

    private ConsentimientoDeSalud() {
    }
}
