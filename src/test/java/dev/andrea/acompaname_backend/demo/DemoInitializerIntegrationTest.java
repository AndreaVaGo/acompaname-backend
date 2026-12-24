package dev.andrea.acompaname_backend.demo;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import dev.andrea.acompaname_backend.caregiverprofile.FotoValidador;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.payment.PagoRepository;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.servicerequest.EstadoSolicitud;
import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.servicerequest.SolicitudRepository;
import dev.andrea.acompaname_backend.support.ContenedorPostgresRepositorios;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// ACOM-309: prueba contra un PostgreSQL real que los datos de la demostración se crean bien, no se duplican,
// no tocan a las personas reales y no arrancan sin contraseña.
// Cada test se deshace al terminar (rollback), así que no deja datos en la base compartida.
@DataJpaTest
@Import(DemoInitializer.class)
@TestPropertySource(properties = { "demo.activo=true", "demo.password=clave-demo-de-prueba-123" })
public class DemoInitializerIntegrationTest extends ContenedorPostgresRepositorios {

    private static final String PASSWORD_DE_PRUEBA = "clave-demo-de-prueba-123";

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
    private PagoRepository pagoRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // La aplicación crea estos roles al arrancar (RoleInitializer); en el test los creamos a mano
    private void crearRoles() {
        String[] nombres = { "FAMILIA", "CUIDADOR", "ADMIN" };
        for (String nombre : nombres) {
            RoleEntity rol = new RoleEntity();
            rol.setName(nombre);
            roleRepository.saveAndFlush(rol);
        }
    }

    private long solicitudesEn(EstadoSolicitud estado) {
        long total = 0;
        for (SolicitudEntity solicitud : solicitudRepository.findAll()) {
            if (solicitud.getEstado() == estado) {
                total++;
            }
        }
        return total;
    }

    @Test
    void testCreaLaFamiliaYSeisPersonasCuidadorasConSuRol() {
        crearRoles();

        inicializador.run();

        assertThat(usuarioRepository.count(), is(equalTo(7L)));
        UsuarioEntity familia = usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA).orElseThrow();
        assertThat(familia.getRoles().iterator().next().getName(), is(equalTo("FAMILIA")));
        UsuarioEntity cuidador = usuarioRepository.findByEmail("cuidador1@demo.invalid").orElseThrow();
        assertThat(cuidador.getRoles().iterator().next().getName(), is(equalTo("CUIDADOR")));
        assertThat(usuarioRepository.findByEmail("cuidador6@demo.invalid").isPresent(), is(true));
        assertThat(perfilRepository.count(), is(equalTo(6L)));
    }

    @Test
    void testTodasLasCuentasQuedanMarcadasComoDemoYConCorreoReservado() {
        crearRoles();

        inicializador.run();

        for (UsuarioEntity usuario : usuarioRepository.findAll()) {
            assertThat(usuario.getEmail(), usuario.isEsDemo(), is(true));
            assertThat(usuario.getEmail(), endsWith("@demo.invalid"));
        }
    }

    @Test
    void testLaContrasenaSaleDeLaConfiguracionYSeGuardaCifrada() {
        crearRoles();

        inicializador.run();

        UsuarioEntity familia = usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA).orElseThrow();
        assertThat(familia.getPassword().equals(PASSWORD_DE_PRUEBA), is(false));
        assertThat(passwordEncoder.matches(PASSWORD_DE_PRUEBA, familia.getPassword()), is(true));
    }

    @Test
    void testCadaPerfilTieneUnaFotoQueValeParaElBack() {
        crearRoles();
        FotoValidador validador = new FotoValidador(300000);

        inicializador.run();

        for (PerfilCuidadorEntity perfil : perfilRepository.findAll()) {
            assertThat(perfil.getFoto(), startsWith("data:image/png;base64,"));
            assertDoesNotThrow(() -> validador.comprobar(perfil.getFoto()));
        }
    }

    @Test
    void testLosPerfilesNoAtiendenAMenores() {
        crearRoles();

        inicializador.run();

        for (PerfilCuidadorEntity perfil : perfilRepository.findAll()) {
            assertThat(perfil.getGruposEdad(), not(containsString("BEBES")));
            assertThat(perfil.getGruposEdad(), not(containsString("NINOS")));
            assertThat(perfil.getGruposEdad(), not(containsString("ADOLESCENTES")));
        }
    }

    @Test
    void testCreaSolicitudesYValoracionesPeroNingunPago() {
        crearRoles();

        inicializador.run();

        assertThat(solicitudesEn(EstadoSolicitud.COMPLETADA), is(equalTo(5L)));
        assertThat(solicitudesEn(EstadoSolicitud.ACEPTADA), is(equalTo(1L)));
        assertThat(solicitudesEn(EstadoSolicitud.PENDIENTE), is(equalTo(1L)));
        assertThat(valoracionRepository.count(), is(equalTo(5L)));
        assertThat(pagoRepository.count(), is(equalTo(0L)));
    }

    @Test
    void testLasValoracionesNoLlevanComentario() {
        crearRoles();

        inicializador.run();

        valoracionRepository.findAll().forEach(valoracion -> assertThat(valoracion.getComentario(), is((String) null)));
    }

    @Test
    void testNoSeDuplicaAlEjecutarloDosVeces() {
        crearRoles();

        inicializador.run();
        inicializador.run();

        assertThat(usuarioRepository.count(), is(equalTo(7L)));
        assertThat(perfilRepository.count(), is(equalTo(6L)));
        assertThat(solicitudRepository.count(), is(equalTo(7L)));
    }

    @Test
    void testNoTocaLasCuentasQueNoSonDemo() {
        crearRoles();
        RoleEntity rolFamilia = roleRepository.findByName("FAMILIA").orElseThrow();
        UsuarioEntity real = new UsuarioEntity(null, "Persona Real", "real@example.com", "611111111", "hash",
                Set.of(rolFamilia));
        usuarioRepository.saveAndFlush(real);

        inicializador.run();

        UsuarioEntity guardado = usuarioRepository.findByEmail("real@example.com").orElseThrow();
        assertThat(guardado.isEsDemo(), is(false));
        assertThat(guardado.getPassword(), is(equalTo("hash")));
        assertThat(usuarioRepository.count(), is(equalTo(8L)));
    }

    @Test
    void testSinContrasenaLaAplicacionNoArranca() {
        crearRoles();
        DemoInitializer sinContrasena = new DemoInitializer(usuarioRepository, roleRepository, perfilRepository,
                solicitudRepository, valoracionRepository, passwordEncoder, "");

        assertThrows(IllegalStateException.class, () -> sinContrasena.run());
        assertThat(usuarioRepository.count(), is(equalTo(0L)));
    }

    @Test
    void testUnaContrasenaMuyCortaTampocoArranca() {
        crearRoles();
        DemoInitializer contrasenaCorta = new DemoInitializer(usuarioRepository, roleRepository, perfilRepository,
                solicitudRepository, valoracionRepository, passwordEncoder, "corta123");

        assertThrows(IllegalStateException.class, () -> contrasenaCorta.run());
        assertThat(usuarioRepository.count(), is(equalTo(0L)));
    }

    @Test
    void testSoloSeActivaConDemoActivo() {
        ConditionalOnProperty condicion = DemoInitializer.class.getAnnotation(ConditionalOnProperty.class);

        assertThat(condicion.name()[0], is(equalTo("demo.activo")));
        assertThat(condicion.havingValue(), is(equalTo("true")));
        assertThat(condicion.matchIfMissing(), is(false));
    }
}
