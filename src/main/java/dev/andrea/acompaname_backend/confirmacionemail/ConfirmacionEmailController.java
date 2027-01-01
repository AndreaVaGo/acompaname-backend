package dev.andrea.acompaname_backend.confirmacionemail;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.andrea.acompaname_backend.security.LimitadorDePeticiones;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping(path = "${api-endpoint}")
public class ConfirmacionEmailController {

    // Siempre se contesta lo mismo, exista o no el correo, para que nadie pueda
    // averiguar qué correos están registrados
    static final String MENSAJE_REENVIO =
            "Si el correo está registrado y pendiente de confirmar, te hemos enviado un enlace nuevo";

    private final ConfirmacionEmailService service;
    private final LimitadorDePeticiones limitador;

    public ConfirmacionEmailController(ConfirmacionEmailService service, LimitadorDePeticiones limitador) {
        this.service = service;
        this.limitador = limitador;
    }

    @PostMapping("/confirmar-email")
    public ResponseEntity<Void> confirmar(@Valid @RequestBody ConfirmarEmailDTORequest request,
            HttpServletRequest peticion) {
        limitador.comprobar("confirmar-email:" + peticion.getRemoteAddr());

        service.confirmar(request.token());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reenviar-confirmacion")
    public ResponseEntity<String> reenviar(@Valid @RequestBody ReenviarConfirmacionDTORequest request,
            HttpServletRequest peticion) {
        limitador.comprobar("reenviar-confirmacion:" + peticion.getRemoteAddr());

        service.reenviar(request.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(MENSAJE_REENVIO);
    }
}
