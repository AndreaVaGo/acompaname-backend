package dev.andrea.acompaname_backend.confirmacionemail;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// El enlace de confirmación no existe, ya se usó o ha caducado.
// Siempre el mismo mensaje, para no dar pistas de cuál de los casos es.
@ResponseStatus(code = HttpStatus.BAD_REQUEST, reason = "Invalid confirmation token")
public class TokenConfirmacionInvalidoException extends RuntimeException {

    public TokenConfirmacionInvalidoException() {
        super("El enlace no es válido o ha caducado. Pide uno nuevo.");
    }
}
