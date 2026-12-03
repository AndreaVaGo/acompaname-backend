package dev.andrea.acompaname_backend.servicerequest.dtos;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import dev.andrea.acompaname_backend.globals.GrupoEdad;
import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SolicitudDTORequest(

                @NotBlank(message = "El tipo de cuidado no puede estar vacio") String tipoCuidado,

                @Size(max = 100, message = "El nombre no puede superar 100 caracteres") String nombrePaciente,

                @Size(max = 1000, message = "Las notas no pueden superar 1000 caracteres") String notas,

                @Min(value = 0, message = "La edad no puede ser negativa") @Max(value = 120, message = "La edad no puede superar 120 años") Integer edadPaciente,

                @NotNull(message = "La fecha del cuidado no puede ser nulo") @FutureOrPresent(message = "La fecha del cuidado no puede estar en el pasado") LocalDate fechaCuidado,

                @FutureOrPresent(message = "La fecha de fin no puede estar en el pasado") LocalDate fechaFin,

                @NotNull(message = "El id de la familia no puede ser nulo") Long familiaId,

                @NotNull(message = "El id del cuidado no puede ser nulo") Long cuidadorId,

                List<String> necesidades,

                @Size(max = 200, message = "La dirección no puede superar 200 caracteres") String direccion,

                // Grupo de edad de la persona cuidada (opcional). Si llega uno que no existe, Spring responde 400
                GrupoEdad grupoEdad,

                // Hora de inicio (el primer día) y hora de fin (el último día) del cuidado
                @NotNull(message = "La hora de inicio no puede ser nula") LocalTime horaInicio,

                @NotNull(message = "La hora de fin no puede ser nula") LocalTime horaFin,

                // Personas que reciben el cuidado (entre 1 y 5). Si no llega, se usan nombrePaciente y edadPaciente
                @Valid @Size(max = 5, message = "No se pueden indicar más de 5 personas a cuidar") List<PersonaCuidadaDTO> personas,

                // Consentimiento explícito de la familia para tratar los datos de la persona cuidada.
                // Al crear una solicitud tiene que ser true; si falta o es false, el servicio la rechaza
                Boolean consentimiento

)
{

        // Constructor sin el consentimiento. Solo lo usa el código Java que ya existía (sobre todo los tests):
        // da el consentimiento por hecho. Lo que llega del front por JSON usa el constructor completo,
        // así que si el front no manda la casilla marcada, el servicio rechaza la solicitud
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, LocalDate fechaFin, Long familiaId, Long cuidadorId,
                        List<String> necesidades, String direccion, GrupoEdad grupoEdad, LocalTime horaInicio,
                        LocalTime horaFin, List<PersonaCuidadaDTO> personas) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, familiaId, cuidadorId,
                                necesidades, direccion, grupoEdad, horaInicio, horaFin, personas, Boolean.TRUE);
        }

        // Constructor sin la lista de personas (forma antigua: una sola persona con nombrePaciente y edadPaciente)
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, LocalDate fechaFin, Long familiaId, Long cuidadorId,
                        List<String> necesidades, String direccion, GrupoEdad grupoEdad, LocalTime horaInicio,
                        LocalTime horaFin) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, familiaId, cuidadorId,
                                necesidades, direccion, grupoEdad, horaInicio, horaFin, null);
        }

        // Constructor sin horas: el cuidado dura el día completo (de 00:00 a 23:59).
        // Se deja para no romper el código que ya existía
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, LocalDate fechaFin, Long familiaId, Long cuidadorId,
                        List<String> necesidades, String direccion, GrupoEdad grupoEdad) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, familiaId, cuidadorId,
                                necesidades, direccion, grupoEdad, LocalTime.MIN, LocalTime.of(23, 59));
        }

        // Constructor sin grupo de edad, para no romper el código que ya existía
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, LocalDate fechaFin, Long familiaId, Long cuidadorId,
                        List<String> necesidades, String direccion) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, familiaId, cuidadorId,
                                necesidades, direccion, null);
        }

        // Constructor sin dirección, para no romper el código que ya existía
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, LocalDate fechaFin, Long familiaId, Long cuidadorId,
                        List<String> necesidades) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, familiaId, cuidadorId,
                                necesidades, null);
        }

        // Constructor sin necesidades, para no romper el código que ya existía
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, LocalDate fechaFin, Long familiaId, Long cuidadorId) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, familiaId, cuidadorId,
                                null);
        }

        // Constructor sin fecha de fin ni necesidades, para no romper el código que ya existía
        public SolicitudDTORequest(String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
                        LocalDate fechaCuidado, Long familiaId, Long cuidadorId) {
                this(tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, null, familiaId, cuidadorId);
        }

}