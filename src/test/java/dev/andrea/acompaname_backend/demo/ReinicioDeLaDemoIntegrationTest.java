package dev.andrea.acompaname_backend.demo;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.globals.GrupoEdad;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.schedule.BloqueOcupadoEntity;
import dev.andrea.acompaname_backend.schedule.BloqueOcupadoRepository;
import dev.andrea.acompaname_backend.servicerequest.EstadoSolicitud;
import dev.andrea.acompaname_backend.servicerequest.PersonaCuidada;
import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.servicerequest.SolicitudRepository;
import dev.andrea.acompaname_backend.suggestion.SugerenciaEntity;
import dev.andrea.acompaname_backend.suggestion.SugerenciaRepository;
import dev.andrea.acompaname_backend.support.ContenedorPostgresRepositorios;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// ACOM-309 (parte 3): contra un PostgreSQL real, el reinicio nocturno borra lo que hacen los visitantes en la demostración,
// vuelve a dejar los ejemplos, conserva las cuentas y no toca a las personas reales.
// Cada test se deshace al terminar (rollback), así que no deja datos en la base compartida.
@DataJpaTest
@Import({ DemoInitializer.class, ReinicioDeLaDemo.class })
@TestPropertySource(properties = { "demo.activo=true", "demo.password=clave-demo-de-prueba-123" })
public class ReinicioDeLaDemoIntegrationTest extends ContenedorPostgresRepositorios {

    @TestConfiguration
    static class Configuracion {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }

    @Autowired
    private DemoInitializer inicializador;
    @Autowired
    private ReinicioDeLaDemo reinicio;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PerfilCuidadorRepository perfilRepository;
    @Autowired
    private SolicitudRepository solicitudRepository;
    @Autowired
    private ValoracionRepository valoracionRepository;
    @Autowired
    private SugerenciaRepository sugerenciaRepository;
    @Autowired
    private BloqueOcupadoRepository bloqueRepository;

    private RoleEntity rolFamilia;
    private RoleEntity rolCuidador;

    @BeforeEach
    void crearRoles() {
        for (String nombre : new String[] { "FAMILIA", "CUIDADOR", "ADMIN" }) {
            RoleEntity rol = new RoleEntity();
            rol.setName(nombre);
            roleRepository.saveAndFlush(rol);
        }
        rolFamilia = roleRepository.findByName("FAMILIA").orElseThrow();
        rolCuidador = roleRepository.findByName("CUIDADOR").orElseThrow();
    }

    private SolicitudEntity crearSolicitud(UsuarioEntity familia, PerfilCuidadorEntity cuidador) {
        LocalDate fecha = LocalDate.now().plusDays(2);
        return solicitudRepository.saveAndFlush(SolicitudEntity.builder()
                .familia(familia)
                .cuidador(cuidador)
                .estado(EstadoSolicitud.PENDIENTE)
                .tipoCuidado("domicilio")
                .nombrePaciente("Persona mayor")
                .edadPaciente(80)
                .personas(new ArrayList<>(List.of(new PersonaCuidada("Persona mayor", 80))))
                .grupoEdad(GrupoEdad.MAYORES)
                .necesidades("movilidad")
                .direccion("Calle de Ejemplo 1")
                .fechaCuidado(fecha)
                .fechaFin(fecha)
                .horaInicio(LocalTime.of(10, 0))
                .horaFin(LocalTime.of(12, 0))
                .fechaCreacion(LocalDateTime.now())
                .build());
    }

    private UsuarioEntity crearPersonaReal(String email, RoleEntity rol) {
        return usuarioRepository.saveAndFlush(
                new UsuarioEntity(null, "Persona Real", email, "611111111", "hash", Set.of(rol)));
    }

    private PerfilCuidadorEntity crearPerfilReal(UsuarioEntity usuario) {
        return perfilRepository.saveAndFlush(PerfilCuidadorEntity.builder()
                .usuario(usuario)
                .especialidad("Compañía")
                .anosExperiencia(3)
                .tarifaHora(new BigDecimal("12.00"))
                .bio("Perfil de una persona real")
                .tieneVehiculo(false)
                .disponibleAhora(true)
                .tipoCuidado("domicilio")
                .servicios("higiene")
                .sexo("MUJER")
                .ciudad("Oviedo")
                .gruposEdad("MAYORES")
                .titulaciones("PRIMEROS_AUXILIOS")
                .build());
    }

    @Test
    void testDejaLosEjemplosCuandoNadieHaTocadoNada() {
        inicializador.run();

        reinicio.reiniciar();

        assertThat(solicitudRepository.count(), is(equalTo(7L)));
        assertThat(valoracionRepository.count(), is(equalTo(5L)));
    }

    @Test
    void testBorraLoQueHanHechoLosVisitantes() {
        inicializador.run();
        UsuarioEntity familia = usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA).orElseThrow();
        PerfilCuidadorEntity perfil = perfilRepository.findByUsuarioEmail("cuidador1@demo.invalid").orElseThrow();
        crearSolicitud(familia, perfil);
        sugerenciaRepository.saveAndFlush(SugerenciaEntity.builder().texto("Sugerencia de un visitante")
                .fecha(LocalDateTime.now()).usuario(familia).build());
        bloqueRepository.saveAndFlush(BloqueOcupadoEntity.builder().cuidador(perfil).fecha(LocalDate.now())
                .horaInicio(LocalTime.of(9, 0)).horaFin(LocalTime.of(10, 0)).motivo("Visita").build());

        reinicio.reiniciar();

        assertThat(solicitudRepository.count(), is(equalTo(7L)));
        assertThat(sugerenciaRepository.count(), is(equalTo(0L)));
        assertThat(bloqueRepository.count(), is(equalTo(0L)));
    }

    @Test
    void testConservaLasCuentasDeLaDemo() {
        inicializador.run();
        Long idFamilia = usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA).orElseThrow().getId();

        reinicio.reiniciar();

        assertThat(usuarioRepository.count(), is(equalTo(7L)));
        assertThat(perfilRepository.count(), is(equalTo(6L)));
        assertThat(usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA).orElseThrow().getId(),
                is(equalTo(idFamilia)));
    }

    @Test
    void testPuedeRepetirseSinDuplicarLosEjemplos() {
        inicializador.run();

        reinicio.reiniciar();
        reinicio.reiniciar();

        assertThat(solicitudRepository.count(), is(equalTo(7L)));
        assertThat(valoracionRepository.count(), is(equalTo(5L)));
    }

    @Test
    void testNoTocaLosDatosDePersonasReales() {
        inicializador.run();
        UsuarioEntity familiaReal = crearPersonaReal("familia.real@example.com", rolFamilia);
        UsuarioEntity cuidadorReal = crearPersonaReal("cuidador.real@example.com", rolCuidador);
        PerfilCuidadorEntity perfilReal = crearPerfilReal(cuidadorReal);
        crearSolicitud(familiaReal, perfilReal);
        sugerenciaRepository.saveAndFlush(SugerenciaEntity.builder().texto("Sugerencia real")
                .fecha(LocalDateTime.now()).usuario(familiaReal).build());
        bloqueRepository.saveAndFlush(BloqueOcupadoEntity.builder().cuidador(perfilReal).fecha(LocalDate.now())
                .horaInicio(LocalTime.of(9, 0)).horaFin(LocalTime.of(10, 0)).motivo("Turno").build());

        reinicio.reiniciar();

        assertThat(solicitudRepository.count(), is(equalTo(8L)));
        assertThat(sugerenciaRepository.count(), is(equalTo(1L)));
        assertThat(bloqueRepository.count(), is(equalTo(1L)));
        assertThat(usuarioRepository.count(), is(equalTo(9L)));
    }

    @Test
    void testBorraLasSolicitudesEntrePersonasRealesYPersonasDeLaDemo() {
        inicializador.run();
        UsuarioEntity familiaReal = crearPersonaReal("familia.real@example.com", rolFamilia);
        PerfilCuidadorEntity perfilDemo = perfilRepository.findByUsuarioEmail("cuidador3@demo.invalid").orElseThrow();
        crearSolicitud(familiaReal, perfilDemo);

        reinicio.reiniciar();

        assertThat(solicitudRepository.count(), is(equalTo(7L)));
    }

    @Test
    void testSinCuentasDemoNoHaceNadaYNoFalla() {
        assertDoesNotThrow(() -> reinicio.reiniciar());

        assertThat(usuarioRepository.count(), is(equalTo(0L)));
        assertThat(solicitudRepository.count(), is(equalTo(0L)));
    }
}
