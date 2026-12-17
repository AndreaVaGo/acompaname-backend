package dev.andrea.acompaname_backend.demo;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.globals.GrupoEdad;
import dev.andrea.acompaname_backend.review.ValoracionEntity;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.servicerequest.EstadoSolicitud;
import dev.andrea.acompaname_backend.servicerequest.PersonaCuidada;
import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.servicerequest.SolicitudRepository;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// Cuentas y datos de la DEMOSTRACIÓN pública (ACOM-309): una familia y seis personas cuidadoras con perfil y foto,
// y unas solicitudes y valoraciones de ejemplo, para que quien visite la web vea algo vivo.
//
// APAGADO por defecto: solo se ejecuta con DEMO_ACTIVO=true. La contraseña sale de DEMO_PASSWORD y nunca va en el
// código. Si la demo está activa y falta la contraseña (o es muy corta), la aplicación NO arranca.
// Todo son datos inventados: nombres de ficción, correos de un dominio reservado (.invalid, que nunca existe, así que
// no puede llegar ningún correo a nadie), direcciones genéricas, sin pagos y sin datos de menores.
// Todas las cuentas quedan marcadas con esDemo=true: es lo único en lo que se apoyan las restricciones y el
// reinicio nocturno de la demo (partes 2 y 3), para no tocar nunca a una persona real.
// Se ejecuta el cuarto (Order 4), cuando RoleInitializer ya ha creado los roles.
@Component
@ConditionalOnProperty(name = "demo.activo", havingValue = "true")
@Order(4)
public class DemoInitializer implements CommandLineRunner {

    public static final String DOMINIO_EMAIL = "@demo.invalid";
    public static final String EMAIL_FAMILIA = "familia" + DOMINIO_EMAIL;
    public static final int LONGITUD_MINIMA_PASSWORD = 12;
    public static final int NUMERO_DE_PERSONAS_CUIDADORAS = 6;

    // Los datos de una persona cuidadora de ejemplo
    private record PersonaDemo(String nombre, String sexo, String ciudad, String especialidad, int anosExperiencia,
            String tarifa, String bio, boolean tieneVehiculo, boolean disponibleAhora, String tipoCuidado,
            String servicios, String gruposEdad, String titulaciones) {
    }

    // El avatar número N (de 1 a 6) es el de la persona N de esta lista
    private static final List<PersonaDemo> PERSONAS = List.of(
            new PersonaDemo("Iván Cuervo", "HOMBRE", "Oviedo", "Compañía y paseos para personas mayores", 6, "13.00",
                    "Paciente y puntual. Acompaño a personas mayores en casa, en paseos y en sus gestiones.",
                    true, true, "domicilio", "movilidad,medicacion", "MAYORES", "PRIMEROS_AUXILIOS"),
            new PersonaDemo("Noelia Braña", "MUJER", "Gijón", "Acompañamiento en hospital", 9, "17.00",
                    "Enfermera con experiencia en acompañamiento hospitalario y en cuidados nocturnos.",
                    false, true, "hospitalario", "medicacion,higiene", "ADULTOS,MAYORES", "ENFERMERIA"),
            new PersonaDemo("Covadonga Piñera", "MUJER", "Avilés", "Cuidado en domicilio", 4, "12.50",
                    "Cariñosa y organizada. Me gusta que cada persona se sienta cómoda y acompañada en su casa.",
                    false, true, "domicilio", "higiene,movilidad", "MAYORES", "AUXILIAR_ENFERMERIA"),
            new PersonaDemo("Pelayo Villar", "HOMBRE", "Mieres", "Apoyo a personas con dependencia", 7, "14.50",
                    "Auxiliar con experiencia en movilidad y apoyo diario a personas con dependencia.",
                    true, true, "domicilio", "movilidad,higiene,medicacion", "MAYORES,DISCAPACIDAD_DEPENDENCIA",
                    "AUXILIAR_ENFERMERIA,PRIMEROS_AUXILIOS"),
            new PersonaDemo("Anselmo Rueda", "HOMBRE", "Langreo", "Compañía y acompañamiento al médico", 12, "13.50",
                    "Muchos años acompañando a personas mayores a citas médicas y a hacer sus recados.",
                    true, false, "domicilio", "movilidad", "MAYORES", "PRIMEROS_AUXILIOS"),
            new PersonaDemo("Eva Granda", "MUJER", "Siero", "Cuidado y compañía", 3, "12.00",
                    "Empezando en esta profesión con muchas ganas. Cercana, atenta y con disponibilidad por las tardes.",
                    false, true, "domicilio", "higiene", "ADULTOS,MAYORES", "PRIMEROS_AUXILIOS"));

    // Puntuación de la valoración de cada persona cuidadora (de la 1 a la 5); la 6 no tiene todavía
    private static final int[] PUNTUACIONES = { 5, 5, 4, 5, 4 };

    private final UsuarioRepository usuarioRepository;
    private final RoleRepository roleRepository;
    private final PerfilCuidadorRepository perfilRepository;
    private final SolicitudRepository solicitudRepository;
    private final ValoracionRepository valoracionRepository;
    private final PasswordEncoder passwordEncoder;
    private final String password;

    public DemoInitializer(UsuarioRepository usuarioRepository, RoleRepository roleRepository,
            PerfilCuidadorRepository perfilRepository, SolicitudRepository solicitudRepository,
            ValoracionRepository valoracionRepository, PasswordEncoder passwordEncoder,
            @Value("${demo.password:}") String password) {
        this.usuarioRepository = usuarioRepository;
        this.roleRepository = roleRepository;
        this.perfilRepository = perfilRepository;
        this.solicitudRepository = solicitudRepository;
        this.valoracionRepository = valoracionRepository;
        this.passwordEncoder = passwordEncoder;
        this.password = password;
    }

    @Transactional
    @Override
    public void run(String... args) {
        // Primero se comprueba la contraseña: si la configuración está mal, es mejor no arrancar que arrancar sin ella
        comprobarPassword();

        // Si los datos ya están creados, no se vuelven a crear (así no se duplican al reiniciar)
        if (usuarioRepository.findByEmail(EMAIL_FAMILIA).isPresent()) {
            return;
        }

        RoleEntity rolFamilia = roleRepository.findByName("FAMILIA").orElse(null);
        RoleEntity rolCuidador = roleRepository.findByName("CUIDADOR").orElse(null);
        if (rolFamilia == null || rolCuidador == null) {
            return;
        }

        UsuarioEntity familia = crearUsuario("Familia Ejemplo", EMAIL_FAMILIA, "600000000", rolFamilia);

        List<PerfilCuidadorEntity> perfiles = new ArrayList<>();
        for (int i = 0; i < PERSONAS.size(); i++) {
            int numero = i + 1;
            PersonaDemo datos = PERSONAS.get(i);
            UsuarioEntity usuario = crearUsuario(datos.nombre(), "cuidador" + numero + DOMINIO_EMAIL,
                    "60000000" + numero, rolCuidador);
            perfiles.add(crearPerfil(usuario, datos, numero));
        }

        crearSolicitudesYValoraciones(familia, perfiles);
    }

    private void comprobarPassword() {
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "La demostración está activa (DEMO_ACTIVO=true) pero falta DEMO_PASSWORD. "
                            + "Define una contraseña larga o desactiva la demostración.");
        }
        if (password.length() < LONGITUD_MINIMA_PASSWORD) {
            throw new IllegalStateException(
                    "DEMO_PASSWORD es demasiado corta: tiene que tener al menos " + LONGITUD_MINIMA_PASSWORD
                            + " caracteres.");
        }
    }

    private UsuarioEntity crearUsuario(String nombre, String email, String telefono, RoleEntity rol) {
        UsuarioEntity usuario = UsuarioEntity.builder()
                .nombre(nombre)
                .email(email)
                .telefono(telefono)
                .password(passwordEncoder.encode(password))
                .roles(Set.of(rol))
                .esDemo(true)
                .build();
        return usuarioRepository.save(usuario);
    }

    private PerfilCuidadorEntity crearPerfil(UsuarioEntity usuario, PersonaDemo datos, int numeroDeAvatar) {
        PerfilCuidadorEntity perfil = PerfilCuidadorEntity.builder()
                .usuario(usuario)
                .especialidad(datos.especialidad())
                .anosExperiencia(datos.anosExperiencia())
                .tarifaHora(new BigDecimal(datos.tarifa()))
                .bio(datos.bio())
                .tieneVehiculo(datos.tieneVehiculo())
                .disponibleAhora(datos.disponibleAhora())
                .tipoCuidado(datos.tipoCuidado())
                .servicios(datos.servicios())
                .sexo(datos.sexo())
                .ciudad(datos.ciudad())
                .gruposEdad(datos.gruposEdad())
                .titulaciones(datos.titulaciones())
                .foto(leerAvatar(numeroDeAvatar))
                .build();
        return perfilRepository.save(perfil);
    }

    // La foto se guarda como texto ("data:image/png;base64,..."), igual que la de cualquier persona cuidadora
    private String leerAvatar(int numero) {
        String ruta = String.format("/demo/avatares/avatar-%02d.png", numero);
        try (InputStream entrada = getClass().getResourceAsStream(ruta)) {
            if (entrada == null) {
                throw new IllegalStateException("No se encuentra el avatar de la demostración: " + ruta);
            }
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(entrada.readAllBytes());
        } catch (IOException error) {
            throw new IllegalStateException("No se puede leer el avatar de la demostración: " + ruta, error);
        }
    }

    // Una solicitud completada con valoración para las cinco primeras personas, una pendiente y una aceptada.
    // Sin pagos (la beta es gratuita) y sin nombre real de la persona cuidada
    // Package-private: también la usa el reinicio nocturno (ReinicioDeLaDemo) para volver a dejar los datos de ejemplo
    void crearSolicitudesYValoraciones(UsuarioEntity familia, List<PerfilCuidadorEntity> perfiles) {
        LocalDate hoy = LocalDate.now();

        for (int i = 0; i < PUNTUACIONES.length; i++) {
            LocalDate fecha = hoy.minusDays(10L + i * 7L);
            SolicitudEntity completada = crearSolicitud(familia, perfiles.get(i), EstadoSolicitud.COMPLETADA, fecha);
            ValoracionEntity valoracion = ValoracionEntity.builder()
                    .puntuacion(PUNTUACIONES[i])
                    .fecha(fecha)
                    .solicitud(completada)
                    .build();
            valoracionRepository.save(valoracion);
        }

        crearSolicitud(familia, perfiles.get(1), EstadoSolicitud.ACEPTADA, hoy.plusDays(7));
        crearSolicitud(familia, perfiles.get(5), EstadoSolicitud.PENDIENTE, hoy.plusDays(3));
    }

    private SolicitudEntity crearSolicitud(UsuarioEntity familia, PerfilCuidadorEntity cuidador,
            EstadoSolicitud estado, LocalDate fecha) {
        SolicitudEntity solicitud = SolicitudEntity.builder()
                .familia(familia)
                .cuidador(cuidador)
                .estado(estado)
                .tipoCuidado("domicilio")
                .nombrePaciente("Persona mayor")
                .edadPaciente(80)
                .personas(new ArrayList<>(List.of(new PersonaCuidada("Persona mayor", 80))))
                .grupoEdad(GrupoEdad.MAYORES)
                .necesidades("movilidad,higiene")
                .notas("Solicitud de demostración con datos inventados")
                .direccion("Calle de Ejemplo 1, " + cuidador.getCiudad())
                .fechaCuidado(fecha)
                .fechaFin(fecha)
                .horaInicio(LocalTime.of(10, 0))
                .horaFin(LocalTime.of(13, 0))
                .fechaCreacion(LocalDateTime.now())
                .build();
        // Solo las aceptadas y las completadas tienen momento de aceptación
        if (estado == EstadoSolicitud.ACEPTADA || estado == EstadoSolicitud.COMPLETADA) {
            solicitud.setFechaAceptacion(LocalDateTime.now());
        }
        return solicitudRepository.save(solicitud);
    }
}
