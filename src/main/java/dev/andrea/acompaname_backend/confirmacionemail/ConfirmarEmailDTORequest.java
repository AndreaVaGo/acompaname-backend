package dev.andrea.acompaname_backend.confirmacionemail;

import jakarta.validation.constraints.NotBlank;

// Lo que envía el front al abrir el enlace del correo: el token que venía en el enlace
public record ConfirmarEmailDTORequest(@NotBlank(message = "El token es obligatorio") String token) {

    // El token no se escribe nunca en toString()
    @Override
    public String toString() {
        return "ConfirmarEmailDTORequest[token=***]";
    }
}
