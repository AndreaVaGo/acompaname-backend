package dev.andrea.acompaname_backend.demo;

import jakarta.validation.constraints.NotNull;

// Lo que envía el front al pulsar "Probar como familia" o "Probar como persona cuidadora"
public record DemoSesionDTORequest(@NotNull(message = "El tipo de cuenta es obligatorio") TipoCuentaDemo tipo) {
}
