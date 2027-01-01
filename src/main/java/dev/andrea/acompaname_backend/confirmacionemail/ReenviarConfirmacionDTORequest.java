package dev.andrea.acompaname_backend.confirmacionemail;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// Lo que envía el front al pedir que se vuelva a mandar el enlace de confirmación
public record ReenviarConfirmacionDTORequest(
        @NotBlank(message = "El email es obligatorio") @Email(message = "El email no tiene un formato válido") String email) {
}
