package dev.andrea.acompaname_backend.servicerequest.exceptions;

// La familia no ha marcado la casilla de consentimiento para tratar los datos de la persona cuidada
public class SolicitudExceptionSinConsentimiento extends SolicitudException {
    public SolicitudExceptionSinConsentimiento(String message) {
        super(message);
    }
}
