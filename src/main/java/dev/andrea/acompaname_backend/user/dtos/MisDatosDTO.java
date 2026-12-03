package dev.andrea.acompaname_backend.user.dtos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

// Todo lo que la aplicación guarda de una persona, para que pueda descargarlo (derecho de acceso, RGPD).
// A propósito NO incluye: la contraseña, los tokens, los códigos de acceso, la dirección secreta de su
// calendario externo ni el contenido de su foto, ni datos de contacto de la otra parte en sus solicitudes.
public record MisDatosDTO(
        LocalDateTime generadoEn,
        Cuenta cuenta,
        // Solo si la persona es cuidadora; si no, null
        PerfilCuidador perfilCuidador,
        List<Solicitud> solicitudes,
        List<Valoracion> valoraciones,
        List<Pago> pagos,
        // Solo los mensajes que escribió ella; los de la otra persona son de la otra persona
        List<Mensaje> mensajesEnviados,
        List<Sugerencia> sugerencias) {

    public record Cuenta(Long id, String nombre, String email, String telefono, List<String> roles,
            boolean activo, boolean dosPasos, LocalDateTime fechaAlta) {
    }

    public record PerfilCuidador(String especialidad, Integer anosExperiencia, BigDecimal tarifaHora, String bio,
            boolean tieneVehiculo, boolean disponibleAhora, String tipoCuidado, String servicios, String sexo,
            String ciudad, String gruposEdad, String titulaciones, String otrasTitulaciones,
            Integer recargoPersonaExtra, boolean tieneFoto, boolean calendarioExternoVinculado,
            List<Verificacion> verificaciones, List<BloqueOcupado> bloquesOcupados) {
    }

    public record Verificacion(String tipo, String estado, String referencia, LocalDateTime solicitadaEn,
            LocalDateTime revisadaEn, String motivoRechazo) {
    }

    public record BloqueOcupado(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String motivo) {
    }

    // "rol" dice si la persona participa como FAMILIA o como CUIDADOR. Si es cuidadora, los datos del
    // paciente (nombre, edad, dirección, notas, necesidades y personas) son de la familia y no se incluyen
    public record Solicitud(Long id, String rol, String tipoCuidado, String estado, LocalDate fechaCuidado,
            LocalDate fechaFin, LocalTime horaInicio, LocalTime horaFin, LocalDateTime fechaCreacion,
            LocalDateTime fechaAceptacion, String nombrePaciente, Integer edadPaciente, String direccion,
            String notas, String necesidades, List<Persona> personas, List<Fichaje> fichajes,
            LocalDateTime fechaConsentimiento, String versionConsentimiento) {
    }

    public record Persona(String nombre, Integer edad, String grupoEdad) {
    }

    public record Fichaje(String tipo, LocalDateTime momento, String ubicacion) {
    }

    // "rol" es FAMILIA si la valoración la escribió ella, o CUIDADOR si la recibió
    public record Valoracion(Long solicitudId, String rol, Integer puntuacion, String comentario, LocalDate fecha) {
    }

    public record Pago(Long solicitudId, BigDecimal importe, String estado, LocalDate fecha) {
    }

    public record Mensaje(Long solicitudId, String texto, LocalDateTime fecha) {
    }

    public record Sugerencia(String texto, LocalDateTime fecha) {
    }
}
