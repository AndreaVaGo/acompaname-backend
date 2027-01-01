package dev.andrea.acompaname_backend.confirmacionemail;

import dev.andrea.acompaname_backend.user.UsuarioEntity;

public interface ConfirmacionEmailService {

    // Crea un enlace nuevo (los anteriores dejan de valer) y lo manda al correo de la persona
    void enviarEnlace(UsuarioEntity usuario);

    // Comprueba el token del enlace y, si vale, marca el correo como confirmado
    void confirmar(String token);

    // Vuelve a mandar el enlace si esa cuenta existe y aún no está confirmada. No dice si existe o no
    void reenviar(String email);
}
