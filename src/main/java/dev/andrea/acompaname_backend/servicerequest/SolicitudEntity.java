package dev.andrea.acompaname_backend.servicerequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.globals.GrupoEdad;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "solicitudes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitudEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String tipoCuidado;
    private String nombrePaciente;
    private String notas;
    private Integer edadPaciente;
    private LocalDate fechaCuidado;
    private LocalDate fechaFin;
    @Enumerated(EnumType.STRING)
    private EstadoSolicitud estado;

    @ManyToOne
    @JoinColumn(name = "familia_id")
    private UsuarioEntity familia;

    @ManyToOne
    @JoinColumn(name = "cuidador_id")
    private PerfilCuidadorEntity cuidador;

    // Necesidades del paciente, guardadas como códigos separados por comas (por ejemplo "movilidad,higiene")
    private String necesidades;

    // Dirección del domicilio o nombre del hospital (planta, habitación...) donde se hará el cuidado
    private String direccion;

    // Momento en que se creó la solicitud (para las estadísticas del administrador)
    private LocalDateTime fechaCreacion;

    // Momento en que el cuidador la aceptó; es null mientras no esté aceptada
    private LocalDateTime fechaAceptacion;

    // Grupo de edad de la persona cuidada. Es opcional: las solicitudes antiguas no lo tienen (null)
    @Enumerated(EnumType.STRING)
    private GrupoEdad grupoEdad;

    // Hora de inicio (el primer día) y hora de fin (el último día) del cuidado.
    // Las solicitudes antiguas no las tienen (null) y cuentan como días completos
    private LocalTime horaInicio;
    private LocalTime horaFin;

    // Personas que reciben el cuidado (entre 1 y 5). Se guardan en su propia tabla, en orden.
    // Las solicitudes antiguas no tienen lista: cuentan como una sola persona (nombrePaciente y edadPaciente).
    // nombrePaciente y edadPaciente guardan siempre la primera persona de la lista.
    // SUBSELECT: al cargar una lista de solicitudes, las personas de TODAS se cargan en una sola consulta
    // (sin esto, Hibernate haría una consulta por cada solicitud: problema N+1)
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "solicitud_personas", joinColumns = @JoinColumn(name = "solicitud_id"))
    @OrderColumn(name = "orden")
    @Builder.Default
    private List<PersonaCuidada> personas = new ArrayList<>();

    // Consentimiento explícito de la familia para tratar los datos de la persona cuidada (RGPD, art. 9):
    // cuándo lo dio y qué versión del texto aceptó. Las solicitudes antiguas no lo tienen (null)
    private LocalDateTime fechaConsentimiento;
    private String versionConsentimiento;

    // Momento exacto en que empieza el cuidado: la fecha con su hora de inicio.
    // Sin hora (solicitudes antiguas) empieza a las 00:00
    public LocalDateTime momentoInicio() {
        if (horaInicio == null) {
            return fechaCuidado.atTime(LocalTime.MIN);
        }
        return fechaCuidado.atTime(horaInicio);
    }

    // Momento exacto en que acaba el cuidado: la fecha de fin (o la de inicio, si no hay) con su hora de fin.
    // Sin hora (solicitudes antiguas) acaba a las 23:59
    public LocalDateTime momentoFin() {
        LocalDate ultimoDia = fechaFin;
        if (ultimoDia == null) {
            ultimoDia = fechaCuidado;
        }
        if (horaFin == null) {
            return ultimoDia.atTime(LocalTime.MAX);
        }
        return ultimoDia.atTime(horaFin);
    }

    // Cuántas personas se cuidan. Las solicitudes antiguas no tienen lista y cuentan como una
    public int numeroDePersonas() {
        if (personas == null || personas.isEmpty()) {
            return 1;
        }
        return personas.size();
    }

    // Nombre que sustituye al de la persona cuidada cuando se borran sus datos
    public static final String NOMBRE_ANONIMO = "Persona cuidada";

    // Borra los datos de la persona cuidada (RGPD, art. 9) y deja lo que necesita el historial de la otra parte:
    // fechas, horas, estado, tipo de cuidado, edad y grupo de edad. Se usa al eliminar la cuenta de la familia
    public void vaciarDatosDelPaciente() {
        nombrePaciente = NOMBRE_ANONIMO;
        direccion = null;
        notas = null;
        necesidades = null;
        if (personas != null) {
            for (PersonaCuidada persona : personas) {
                persona.setNombre(NOMBRE_ANONIMO);
            }
        }
    }

    // Dos cuidados se cruzan si cada uno empieza antes de que acabe el otro.
    // Si uno acaba justo cuando empieza el otro (12:00 y 12:00) no se cruzan
    public boolean seCruzaCon(LocalDateTime inicio, LocalDateTime fin) {
        return momentoInicio().isBefore(fin) && momentoFin().isAfter(inicio);
    }

    // Constructor sin el consentimiento, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador, String necesidades, String direccion, LocalDateTime fechaCreacion,
            LocalDateTime fechaAceptacion, GrupoEdad grupoEdad, LocalTime horaInicio, LocalTime horaFin,
            List<PersonaCuidada> personas) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                necesidades, direccion, fechaCreacion, fechaAceptacion, grupoEdad, horaInicio, horaFin, personas,
                null, null);
    }

    // Constructor sin la lista de personas, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador, String necesidades, String direccion, LocalDateTime fechaCreacion,
            LocalDateTime fechaAceptacion, GrupoEdad grupoEdad, LocalTime horaInicio, LocalTime horaFin) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                necesidades, direccion, fechaCreacion, fechaAceptacion, grupoEdad, horaInicio, horaFin,
                new ArrayList<>());
    }

    // Constructor sin horas, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador, String necesidades, String direccion, LocalDateTime fechaCreacion,
            LocalDateTime fechaAceptacion, GrupoEdad grupoEdad) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                necesidades, direccion, fechaCreacion, fechaAceptacion, grupoEdad, null, null);
    }

    // Constructor sin grupo de edad, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador, String necesidades, String direccion, LocalDateTime fechaCreacion,
            LocalDateTime fechaAceptacion) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                necesidades, direccion, fechaCreacion, fechaAceptacion, null);
    }

    // Constructor sin las fechas de creación y aceptación, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador, String necesidades, String direccion) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                necesidades, direccion, null, null);
    }

    // Constructor sin dirección, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador, String necesidades) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                necesidades, null);
    }

    // Constructor sin necesidades, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, LocalDate fechaFin, EstadoSolicitud estado, UsuarioEntity familia,
            PerfilCuidadorEntity cuidador) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, fechaFin, estado, familia, cuidador,
                null);
    }

    // Constructor sin fecha de fin ni necesidades, para no romper el código que ya existía
    public SolicitudEntity(Long id, String tipoCuidado, String nombrePaciente, String notas, Integer edadPaciente,
            LocalDate fechaCuidado, EstadoSolicitud estado, UsuarioEntity familia, PerfilCuidadorEntity cuidador) {
        this(id, tipoCuidado, nombrePaciente, notas, edadPaciente, fechaCuidado, null, estado, familia, cuidador);
    }
}