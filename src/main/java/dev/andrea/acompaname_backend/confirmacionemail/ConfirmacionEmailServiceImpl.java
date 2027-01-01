package dev.andrea.acompaname_backend.confirmacionemail;

import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.andrea.acompaname_backend.mail.CorreoException;
import dev.andrea.acompaname_backend.mail.ServicioDeCorreo;
import dev.andrea.acompaname_backend.passwordreset.CodificadorDeTokens;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

@Service
public class ConfirmacionEmailServiceImpl implements ConfirmacionEmailService {

    private static final Logger log = LoggerFactory.getLogger(ConfirmacionEmailServiceImpl.class);

    private static final String ASUNTO = "Confirma tu correo en Xuntinos";

    private final UsuarioRepository usuarioRepository;
    private final ConfirmacionEmailTokenRepository tokenRepository;
    private final ServicioDeCorreo correo;
    private final long horasDeValidez;
    private final String urlDelFront;

    public ConfirmacionEmailServiceImpl(UsuarioRepository usuarioRepository,
            ConfirmacionEmailTokenRepository tokenRepository, ServicioDeCorreo correo,
            @Value("${confirmacion-email.hours}") long horasDeValidez,
            @Value("${app.frontend-url}") String urlDelFront) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.correo = correo;
        this.horasDeValidez = horasDeValidez;
        this.urlDelFront = urlDelFront;
    }

    @Override
    @Transactional
    public void enviarEnlace(UsuarioEntity usuario) {
        // Solo vale el último enlace pedido: los anteriores se borran
        tokenRepository.deleteByUsuarioId(usuario.getId());

        String token = CodificadorDeTokens.crear();
        ConfirmacionEmailTokenEntity entidad = ConfirmacionEmailTokenEntity.builder()
                .tokenHash(CodificadorDeTokens.hash(token))
                .usuario(usuario)
                .expiraEn(LocalDateTime.now().plusHours(horasDeValidez))
                .build();
        tokenRepository.save(entidad);

        String enlace = urlDelFront + "/confirmar-email?token=" + token;
        try {
            correo.enviar(usuario.getEmail(), ASUNTO, construirTexto(usuario.getNombre(), enlace));
        } catch (CorreoException e) {
            // Si falla el envío, el registro no se estropea: la persona puede pedir otro enlace.
            // Queda en el log, sin el correo
            log.error("No se pudo enviar el correo de confirmación al usuario {}", usuario.getId(), e);
        }
    }

    @Override
    @Transactional
    public void confirmar(String token) {
        if (token == null || token.isBlank()) {
            throw new TokenConfirmacionInvalidoException();
        }
        ConfirmacionEmailTokenEntity entidad = tokenRepository.findByTokenHash(CodificadorDeTokens.hash(token))
                .orElseThrow(TokenConfirmacionInvalidoException::new);
        UsuarioEntity usuario = entidad.getUsuario();

        if (entidad.estaCaducado(LocalDateTime.now())) {
            throw new TokenConfirmacionInvalidoException();
        }

        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);

        // El enlace solo se puede usar una vez: se borran todos los de esa persona
        tokenRepository.deleteByUsuarioId(usuario.getId());
    }

    @Override
    @Transactional
    public void reenviar(String email) {
        if (email == null) {
            return;
        }
        Optional<UsuarioEntity> encontrado = usuarioRepository.findByEmail(email.trim());

        // Si el correo no existe, ya está confirmado, la cuenta está bloqueada o es de la demostración no se hace
        // nada ni se avisa: la respuesta es la misma que si existiera, así no se puede saber quién tiene cuenta
        if (encontrado.isEmpty() || encontrado.get().isEmailVerificado() || !encontrado.get().isActivo()
                || encontrado.get().isEsDemo()) {
            return;
        }
        enviarEnlace(encontrado.get());
    }

    private String construirTexto(String nombre, String enlace) {
        return "Hola " + nombre + ",\n\n"
                + "Gracias por registrarte en Xuntinos. Pulsa en este enlace para confirmar que este correo es tuyo "
                + "(caduca en " + horasDeValidez + " horas):\n\n"
                + enlace + "\n\n"
                + "Si no has sido tú, ignora este correo: la cuenta no se activará.\n\n"
                + "El equipo de Xuntinos";
    }
}
