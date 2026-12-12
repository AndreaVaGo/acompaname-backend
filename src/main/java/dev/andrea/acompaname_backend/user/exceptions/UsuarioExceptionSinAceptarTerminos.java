package dev.andrea.acompaname_backend.user.exceptions;

// La persona no ha marcado la casilla de aceptar los términos y la política de privacidad al registrarse
public class UsuarioExceptionSinAceptarTerminos extends UsuarioException {
    public UsuarioExceptionSinAceptarTerminos(String message) {
        super(message);
    }
}
