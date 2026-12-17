package dev.andrea.acompaname_backend.demo;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.security.DemasiadasPeticionesException;
import dev.andrea.acompaname_backend.security.JwtService;
import dev.andrea.acompaname_backend.security.LimitadorDePeticiones;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// ACOM-309 (parte 4): entrar a la demostración con un clic, sin que la contraseña salga del servidor.
@WebMvcTest(controllers = DemoSesionController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "demo.activo=true")
public class DemoSesionControllerTest {

    private static final String RUTA = "/api/v1/demo/sesion";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioRepository usuarioRepository;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private LimitadorDePeticiones limitador;

    private UsuarioEntity cuenta(Long id, String email, String nombreRol, boolean esDemo, boolean activo) {
        RoleEntity rol = new RoleEntity();
        rol.setId(1L);
        rol.setName(nombreRol);
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(id)
                .nombre("Cuenta de prueba")
                .email(email)
                .telefono("600000000")
                .password("hash-que-nunca-debe-salir")
                .roles(Set.of(rol))
                .esDemo(esDemo)
                .activo(activo)
                .build();
        Mockito.when(usuarioRepository.findByEmail(email)).thenReturn(Optional.of(usuario));
        Mockito.when(jwtService.crearToken(usuario)).thenReturn("token-de-prueba");
        return usuario;
    }

    private MockHttpServletResponse pedir(String cuerpo) throws Exception {
        return mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andReturn().getResponse();
    }

    @Test
    void testEntrarComoFamiliaDaElTokenDeLaCuentaDeFamilia() throws Exception {
        cuenta(7L, "familia@demo.invalid", "FAMILIA", true, true);

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"FAMILIA\"}");

        assertThat(respuesta.getStatus(), is(equalTo(200)));
        assertThat(respuesta.getContentAsString(), containsString("familia@demo.invalid"));
        assertThat(respuesta.getContentAsString(), containsString("FAMILIA"));
        assertThat(respuesta.getContentAsString(), containsString("token-de-prueba"));
    }

    @Test
    void testEntrarComoPersonaCuidadoraDaElTokenDeLaCuentaCuidadora() throws Exception {
        cuenta(9L, "cuidador2@demo.invalid", "CUIDADOR", true, true);

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"CUIDADOR\"}");

        assertThat(respuesta.getStatus(), is(equalTo(200)));
        assertThat(respuesta.getContentAsString(), containsString("cuidador2@demo.invalid"));
        assertThat(respuesta.getContentAsString(), containsString("CUIDADOR"));
    }

    @Test
    void testLaRespuestaNuncaIncluyeLaContrasena() throws Exception {
        cuenta(7L, "familia@demo.invalid", "FAMILIA", true, true);

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"FAMILIA\"}");

        assertThat(respuesta.getContentAsString(), not(containsString("hash-que-nunca-debe-salir")));
        assertThat(respuesta.getContentAsString().toLowerCase(), not(containsString("password")));
    }

    @Test
    void testSiLaCuentaNoEsDeLaDemoNoSeDaSesion() throws Exception {
        cuenta(7L, "familia@demo.invalid", "FAMILIA", false, true);

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"FAMILIA\"}");

        assertThat(respuesta.getStatus(), is(equalTo(404)));
        Mockito.verifyNoInteractions(jwtService);
    }

    @Test
    void testSiLaCuentaEstaBloqueadaNoSeDaSesion() throws Exception {
        cuenta(7L, "familia@demo.invalid", "FAMILIA", true, false);

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"FAMILIA\"}");

        assertThat(respuesta.getStatus(), is(equalTo(404)));
        Mockito.verifyNoInteractions(jwtService);
    }

    @Test
    void testSiLaCuentaNoExisteDa404() throws Exception {
        Mockito.when(usuarioRepository.findByEmail(ArgumentMatchers.anyString())).thenReturn(Optional.empty());

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"CUIDADOR\"}");

        assertThat(respuesta.getStatus(), is(equalTo(404)));
    }

    @Test
    void testSinTipoDa400() throws Exception {
        MockHttpServletResponse respuesta = pedir("{}");

        assertThat(respuesta.getStatus(), is(equalTo(400)));
        Mockito.verifyNoInteractions(jwtService);
    }

    @Test
    void testConUnTipoQueNoExisteDa400() throws Exception {
        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"ADMIN\"}");

        assertThat(respuesta.getStatus(), is(equalTo(400)));
        Mockito.verifyNoInteractions(jwtService);
    }

    @Test
    void testSiHayDemasiadasPeticionesDa429() throws Exception {
        Mockito.doThrow(new DemasiadasPeticionesException("Demasiados intentos. Espera un minuto."))
                .when(limitador).comprobar(ArgumentMatchers.anyString());

        MockHttpServletResponse respuesta = pedir("{\"tipo\":\"FAMILIA\"}");

        assertThat(respuesta.getStatus(), is(equalTo(429)));
        Mockito.verifyNoInteractions(jwtService);
    }

    @Test
    void testElEndpointSoloExisteConLaDemoActiva() {
        ConditionalOnProperty condicion = DemoSesionController.class.getAnnotation(ConditionalOnProperty.class);

        assertNotNull(condicion);
        assertThat(condicion.name()[0], is(equalTo("demo.activo")));
        assertThat(condicion.havingValue(), is(equalTo("true")));
    }
}
