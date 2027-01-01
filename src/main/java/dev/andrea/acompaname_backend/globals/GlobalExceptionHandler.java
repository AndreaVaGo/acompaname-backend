package dev.andrea.acompaname_backend.globals;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import dev.andrea.acompaname_backend.demo.AccionNoDisponibleEnDemoException;
import dev.andrea.acompaname_backend.payment.exceptions.PagoExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.payment.exceptions.PagoExceptionConflicto;
import dev.andrea.acompaname_backend.payment.exceptions.PagoExceptionNotFound;
import dev.andrea.acompaname_backend.caregiverprofile.exceptions.PerfilCuidadorExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.caregiverprofile.exceptions.PerfilCuidadorExceptionFotoInvalida;
import dev.andrea.acompaname_backend.caregiverprofile.exceptions.PerfilCuidadorExceptionNotFound;
import dev.andrea.acompaname_backend.confirmacionemail.TokenConfirmacionInvalidoException;
import dev.andrea.acompaname_backend.passwordreset.TokenRecuperacionInvalidoException;
import dev.andrea.acompaname_backend.auth.CodigoInvalidoException;
import dev.andrea.acompaname_backend.auth.DosPasosException;
import dev.andrea.acompaname_backend.verificacion.VerificacionException;
import dev.andrea.acompaname_backend.captcha.CaptchaInvalidoException;
import dev.andrea.acompaname_backend.security.DemasiadasPeticionesException;
import dev.andrea.acompaname_backend.schedule.exceptions.BloqueOcupadoExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.schedule.exceptions.BloqueOcupadoExceptionFechaInvalida;
import dev.andrea.acompaname_backend.schedule.exceptions.BloqueOcupadoExceptionNotFound;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionEstadoInvalido;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionFechaInvalida;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionGrupoNoAtendido;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionPersonasInvalidas;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionNotFound;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionSinConsentimiento;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionSolapamiento;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionEmailDuplicado;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionNotFound;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionPasswordInvalida;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionSinAceptarTerminos;
import dev.andrea.acompaname_backend.review.exceptions.ValoracionExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.review.exceptions.ValoracionExceptionConflicto;
import dev.andrea.acompaname_backend.review.exceptions.ValoracionExceptionNotFound;
import dev.andrea.acompaname_backend.chat.exceptions.ChatExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.chat.exceptions.ChatExceptionConflicto;
import org.springframework.web.HttpRequestMethodNotSupportedException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UsuarioExceptionNotFound.class)
    public ResponseEntity<String> handleUsuarioNotFoundException(UsuarioExceptionNotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
    }

    // Una cuenta de la demostración ha intentado una acción que no tiene permitida (ACOM-309)
    @ExceptionHandler(AccionNoDisponibleEnDemoException.class)
    public ResponseEntity<String> handleAccionNoDisponibleEnDemo(AccionNoDisponibleEnDemoException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handlerGenericException(Exception exception) {
        log.error("Error no controlado", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error interno del servidor");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(PerfilCuidadorExceptionNotFound.class)
    public ResponseEntity<String> handlePerfilCuidadorNotFoundException(PerfilCuidadorExceptionNotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
    }

    @ExceptionHandler(SolicitudExceptionNotFound.class)
    public ResponseEntity<String> handlerSolicitudNotFoundException(SolicitudExceptionNotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
    }

    @ExceptionHandler(SolicitudExceptionFechaInvalida.class)
    public ResponseEntity<String> handleSolicitudFechaInvalidaException(SolicitudExceptionFechaInvalida exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // La familia no ha dado su consentimiento para tratar los datos de la persona cuidada
    @ExceptionHandler(SolicitudExceptionSinConsentimiento.class)
    public ResponseEntity<String> handleSolicitudSinConsentimientoException(
            SolicitudExceptionSinConsentimiento exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // La persona cuidadora no atiende alguno de los grupos de edad de la solicitud
    @ExceptionHandler(SolicitudExceptionGrupoNoAtendido.class)
    public ResponseEntity<String> handleSolicitudGrupoNoAtendidoException(
            SolicitudExceptionGrupoNoAtendido exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // La lista de personas a cuidar está vacía o tiene más de 5
    @ExceptionHandler(SolicitudExceptionPersonasInvalidas.class)
    public ResponseEntity<String> handleSolicitudPersonasInvalidasException(
            SolicitudExceptionPersonasInvalidas exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // La foto del perfil no es JPG, PNG o WebP, no es una imagen de verdad o es demasiado grande
    @ExceptionHandler(PerfilCuidadorExceptionFotoInvalida.class)
    public ResponseEntity<String> handlePerfilCuidadorFotoInvalidaException(
            PerfilCuidadorExceptionFotoInvalida exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    @ExceptionHandler(SolicitudExceptionSolapamiento.class)
    public ResponseEntity<String> handleSolicitudSolapamientoException(SolicitudExceptionSolapamiento exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    @ExceptionHandler(SolicitudExceptionEstadoInvalido.class)
    public ResponseEntity<String> handleSolicitudEstadoInvalidoException(SolicitudExceptionEstadoInvalido exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    // Calendario de la persona cuidadora (bloques ocupados)
    @ExceptionHandler(BloqueOcupadoExceptionNotFound.class)
    public ResponseEntity<String> handleBloqueOcupadoNotFoundException(BloqueOcupadoExceptionNotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
    }

    @ExceptionHandler(BloqueOcupadoExceptionAccesoDenegado.class)
    public ResponseEntity<String> handleBloqueOcupadoAccesoDenegadoException(
            BloqueOcupadoExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(BloqueOcupadoExceptionFechaInvalida.class)
    public ResponseEntity<String> handleBloqueOcupadoFechaInvalidaException(
            BloqueOcupadoExceptionFechaInvalida exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    @ExceptionHandler(ValoracionExceptionNotFound.class)
    public ResponseEntity<String> handleValoracionNotFoundException(ValoracionExceptionNotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
    }

    @ExceptionHandler(PagoExceptionNotFound.class)
    public ResponseEntity<String> handlePagoNotFoundException(PagoExceptionNotFound exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
    }

    @ExceptionHandler(UsuarioExceptionEmailDuplicado.class)
    public ResponseEntity<String> handleUsuarioEmailDuplicadoException(UsuarioExceptionEmailDuplicado exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    // La persona no ha aceptado los términos y la política de privacidad al registrarse
    @ExceptionHandler(UsuarioExceptionSinAceptarTerminos.class)
    public ResponseEntity<String> handleUsuarioSinAceptarTerminosException(
            UsuarioExceptionSinAceptarTerminos exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    @ExceptionHandler(SolicitudExceptionAccesoDenegado.class)
    public ResponseEntity<String> handleSolicitudAccesoDenegadoException(SolicitudExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(PerfilCuidadorExceptionAccesoDenegado.class)
    public ResponseEntity<String> handlePerfilCuidadorAccesoDenegadoException(
            PerfilCuidadorExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(UsuarioExceptionAccesoDenegado.class)
    public ResponseEntity<String> handleUsuarioAccesoDenegadoException(UsuarioExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(ValoracionExceptionAccesoDenegado.class)
    public ResponseEntity<String> handleValoracionAccesoDenegadoException(ValoracionExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(PagoExceptionAccesoDenegado.class)
    public ResponseEntity<String> handlePagoAccesoDenegadoException(PagoExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(ChatExceptionAccesoDenegado.class)
    public ResponseEntity<String> handleChatAccesoDenegadoException(ChatExceptionAccesoDenegado exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(ChatExceptionConflicto.class)
    public ResponseEntity<String> handleChatConflictoException(ChatExceptionConflicto exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    @ExceptionHandler(ValoracionExceptionConflicto.class)
    public ResponseEntity<String> handleValoracionConflictoException(ValoracionExceptionConflicto exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    @ExceptionHandler(PagoExceptionConflicto.class)
    public ResponseEntity<String> handlePagoConflictoException(PagoExceptionConflicto exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    // La base de datos no deja borrar algo que tiene datos relacionados (por ejemplo, un usuario
    // o un cuidador con solicitudes) ni guardar algo que repite un dato único: es un conflicto, no un fallo nuestro
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> handleDatosRelacionados(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("No se puede completar la operación porque hay datos relacionados");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<String> handleMetodoNoPermitido(HttpRequestMethodNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body("Método no permitido");
    }

    // La contraseña nueva no vale (por ejemplo, es igual a la actual o la actual no es correcta)
    @ExceptionHandler(UsuarioExceptionPasswordInvalida.class)
    public ResponseEntity<String> handlePasswordInvalida(UsuarioExceptionPasswordInvalida exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // El enlace de recuperar la contraseña no existe, ya se usó o ha caducado
    @ExceptionHandler(TokenRecuperacionInvalidoException.class)
    public ResponseEntity<String> handleTokenRecuperacionInvalido(TokenRecuperacionInvalidoException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // El enlace de confirmar el correo no existe, ya se usó o ha caducado
    @ExceptionHandler(TokenConfirmacionInvalidoException.class)
    public ResponseEntity<String> handleTokenConfirmacionInvalido(TokenConfirmacionInvalidoException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // El código del segundo paso del login no vale (incorrecto, caducado, ya usado o con demasiados fallos)
    @ExceptionHandler(CodigoInvalidoException.class)
    public ResponseEntity<String> handleCodigoInvalido(CodigoInvalidoException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // No se ha podido activar o desactivar el segundo paso (por ejemplo, la contraseña no es correcta)
    @ExceptionHandler(DosPasosException.class)
    public ResponseEntity<String> handleDosPasos(DosPasosException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // La verificación no se puede hacer (ya está comprobada, ya está revisada o no existe)
    @ExceptionHandler(VerificacionException.class)
    public ResponseEntity<String> handleVerificacion(VerificacionException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // Una misma dirección IP ha hecho demasiadas peticiones seguidas (login o registro)
    @ExceptionHandler(DemasiadasPeticionesException.class)
    public ResponseEntity<String> handleDemasiadasPeticiones(DemasiadasPeticionesException exception) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(exception.getMessage());
    }

    // El CAPTCHA del registro o del login falta o no es válido
    @ExceptionHandler(CaptchaInvalidoException.class)
    public ResponseEntity<String> handleCaptchaInvalido(CaptchaInvalidoException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }

    // Un parámetro de la URL con formato incorrecto (por ejemplo, /cuidadores/abc) es un fallo del cliente
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> handleParametroConFormatoIncorrecto(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("El parámetro '" + exception.getName() + "' no tiene un formato válido");
    }

    // Falta un parámetro obligatorio de la URL (por ejemplo, ?inicio=...)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<String> handleParametroQueFalta(MissingServletRequestParameterException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Falta el parámetro '" + exception.getParameterName() + "'");
    }

    // El JSON del cuerpo está mal escrito o tiene un tipo de dato que no encaja
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> handleCuerpoMalFormado(HttpMessageNotReadableException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("El cuerpo de la petición no es válido");
    }
}