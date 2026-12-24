package dev.andrea.acompaname_backend.demo;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import dev.andrea.acompaname_backend.passwordreset.PasswordResetTokenRepository;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.support.ContenedorPostgresAplicacion;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// ACOM-309: con la aplicación completa y un PostgreSQL de verdad, una cuenta de la demostración no puede hacer las acciones
// marcadas con @NoDisponibleEnDemo, una cuenta normal sí, y las acciones que enseñan el producto siguen permitidas.
// Los id de las rutas (999999999) no existen a propósito: la comprobación se hace antes de llegar al controlador,
// así que las acciones de una cuenta normal no llegan a tocar ningún dato.
@SpringBootTest(properties = { "rate-limit.max-requests=1000", "geocoding.enabled=false" })
@AutoConfigureMockMvc
public class RestriccionesDemoIntegrationTest extends ContenedorPostgresAplicacion {

    private static final String EMAIL_DEMO = "restricciones.demo@demo.invalid";
    private static final String EMAIL_NORMAL = "restricciones.normal@test.com";
    private static final String MENSAJE = "cuenta de demostración";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    private UsuarioEntity demo;
    private UsuarioEntity normal;

    private UsuarioEntity crearUsuario(String email, boolean esDemo) {
        RoleEntity deLaBaseDeDatos = roleRepository.findByName("CUIDADOR").orElseThrow();
        RoleEntity rol = new RoleEntity();
        rol.setId(deLaBaseDeDatos.getId());
        rol.setName(deLaBaseDeDatos.getName());
        return usuarioRepository.save(UsuarioEntity.builder()
                .nombre("Persona de prueba")
                .email(email)
                .telefono("600111222")
                .password(passwordEncoder.encode("Secreta123"))
                .roles(Set.of(rol))
                .esDemo(esDemo)
                .build());
    }

    @BeforeEach
    void crearUsuarios() {
        demo = crearUsuario(EMAIL_DEMO, true);
        normal = crearUsuario(EMAIL_NORMAL, false);
    }

    @AfterEach
    void borrarTodo() {
        tokenRepository.deleteAll();
        usuarioRepository.delete(demo);
        usuarioRepository.delete(normal);
    }

    // Las 12 acciones marcadas con @NoDisponibleEnDemo
    static Stream<Arguments> accionesRestringidas() {
        return Stream.of(
                Arguments.of("PUT", "/api/v1/cuidadores/999999999"),
                Arguments.of("DELETE", "/api/v1/cuidadores/999999999"),
                Arguments.of("DELETE", "/api/v1/usuarios/999999999"),
                Arguments.of("PATCH", "/api/v1/usuarios/999999999/password"),
                Arguments.of("POST", "/api/v1/usuarios/999999999/cerrar-sesiones"),
                Arguments.of("PATCH", "/api/v1/usuarios/999999999/contacto"),
                Arguments.of("PUT", "/api/v1/dos-pasos"),
                Arguments.of("PUT", "/api/v1/verificaciones/DNI"),
                Arguments.of("PUT", "/api/v1/bloques-ocupados/suscripcion"),
                Arguments.of("POST", "/api/v1/bloques-ocupados/suscripcion/sincronizar"),
                Arguments.of("DELETE", "/api/v1/bloques-ocupados/suscripcion"),
                Arguments.of("POST", "/api/v1/bloques-ocupados/importar"));
    }

    // Las acciones que enseñan el producto: siguen permitidas para la demostración
    static Stream<Arguments> accionesPermitidas() {
        return Stream.of(
                Arguments.of("POST", "/api/v1/solicitudes"),
                Arguments.of("POST", "/api/v1/valoraciones"),
                Arguments.of("POST", "/api/v1/sugerencias"),
                Arguments.of("POST", "/api/v1/bloques-ocupados"),
                Arguments.of("GET", "/api/v1/usuarios/999999999/mis-datos"));
    }

    private MvcResult lanzar(String metodo, String ruta, String email) throws Exception {
        return mockMvc.perform(request(HttpMethod.valueOf(metodo), ruta)
                .with(user(email).authorities(new SimpleGrantedAuthority("CUIDADOR"),
                        new SimpleGrantedAuthority("FAMILIA")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andReturn();
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("accionesRestringidas")
    void testUnaCuentaDemoNoPuedeHacerLaAccion(String metodo, String ruta) throws Exception {
        MvcResult resultado = lanzar(metodo, ruta, EMAIL_DEMO);

        assertThat(resultado.getResponse().getStatus(), is(403));
        assertThat(resultado.getResponse().getContentAsString(), containsString(MENSAJE));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("accionesRestringidas")
    void testUnaCuentaNormalNoRecibeElBloqueoDeLaDemo(String metodo, String ruta) throws Exception {
        MvcResult resultado = lanzar(metodo, ruta, EMAIL_NORMAL);

        assertThat(resultado.getResponse().getContentAsString(), not(containsString(MENSAJE)));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("accionesPermitidas")
    void testUnaCuentaDemoSiPuedeHacerLoQueEnsenaElProducto(String metodo, String ruta) throws Exception {
        MvcResult resultado = lanzar(metodo, ruta, EMAIL_DEMO);

        assertThat(resultado.getResponse().getContentAsString(), not(containsString(MENSAJE)));
    }

    @Test
    void testElMensajeDelBloqueoEsElDeLaExcepcion() throws Exception {
        mockMvc.perform(request(HttpMethod.PUT, "/api/v1/dos-pasos")
                .with(user(EMAIL_DEMO).authorities(new SimpleGrantedAuthority("CUIDADOR")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(AccionNoDisponibleEnDemoException.MENSAJE));
    }

    @Test
    void testPedirRecuperarLaContrasenaDeUnaCuentaDemoNoCreaNingunEnlace() throws Exception {
        mockMvc.perform(post("/api/v1/olvide-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + EMAIL_DEMO + "\"}"))
                .andExpect(status().isAccepted());

        assertThat(tokenRepository.count(), is(0L));
    }

    @Test
    void testPedirRecuperarLaContrasenaDeUnaCuentaNormalSiCreaElEnlace() throws Exception {
        mockMvc.perform(post("/api/v1/olvide-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + EMAIL_NORMAL + "\"}"))
                .andExpect(status().isAccepted());

        assertThat(tokenRepository.count(), is(1L));
    }

    @Test
    void testSinIniciarSesionLaRuedaDeRecuperarContrasenaNoSeBloquea() throws Exception {
        mockMvc.perform(post("/api/v1/olvide-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nadie@test.com\"}"))
                .andExpect(status().isAccepted());
    }
}
