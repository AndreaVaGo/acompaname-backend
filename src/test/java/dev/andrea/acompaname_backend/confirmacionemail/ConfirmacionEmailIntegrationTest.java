package dev.andrea.acompaname_backend.confirmacionemail;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.andrea.acompaname_backend.auth.LoginDTORequest;
import dev.andrea.acompaname_backend.mail.ServicioDeCorreo;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.support.ContenedorPostgresAplicacion;
import dev.andrea.acompaname_backend.user.UsuarioRepository;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTORequest;
import tools.jackson.databind.ObjectMapper;

// El recorrido completo con la aplicación y un PostgreSQL de verdad: registrarse, no poder entrar,
// leer el token del correo, confirmarlo y entrar. Solo el envío del correo es falso.
@SpringBootTest(properties = "rate-limit.max-requests=1000")
@AutoConfigureMockMvc
public class ConfirmacionEmailIntegrationTest extends ContenedorPostgresAplicacion {

    private static final String EMAIL = "nueva.confirmar@test.com";
    private static final String PASSWORD = "Segura1234!";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RoleRepository roleRepository;

    @MockitoBean
    private ServicioDeCorreo correo;

    @AfterEach
    void borrarLaCuenta() {
        usuarioRepository.findByEmail(EMAIL).ifPresent(usuarioRepository::delete);
    }

    private int registrar() throws Exception {
        Long idFamilia = roleRepository.findByName("FAMILIA").orElseThrow().getId();
        UsuarioDTORequest dto = new UsuarioDTORequest("Nueva", EMAIL, "600111222", PASSWORD, Set.of(idFamilia),
                null, true);
        return mockMvc.perform(post("/api/v1/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(dto)))
                .andReturn().getResponse().getStatus();
    }

    private MockHttpServletResponse login() throws Exception {
        return mockMvc.perform(post("/api/v1/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new LoginDTORequest(EMAIL, PASSWORD))))
                .andReturn().getResponse();
    }

    private int confirmar(String token) throws Exception {
        return mockMvc.perform(post("/api/v1/confirmar-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new ConfirmarEmailDTORequest(token))))
                .andReturn().getResponse().getStatus();
    }

    private String tokenDelUltimoCorreo() {
        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo, org.mockito.Mockito.atLeastOnce()).enviar(anyString(), anyString(), texto.capture());
        return texto.getValue().split("token=")[1].split("\\s")[0];
    }

    @Test
    void testRecorridoCompletoRegistroConfirmacionYLogin() throws Exception {
        assertThat(registrar(), is(201));

        // Con la contraseña correcta pero sin confirmar el correo, no se entra
        MockHttpServletResponse sinConfirmar = login();
        assertThat(sinConfirmar.getStatus(), is(403));
        assertThat(sinConfirmar.getContentAsString(), is(equalTo("EMAIL_NO_VERIFICADO")));

        String token = tokenDelUltimoCorreo();
        assertThat(confirmar(token), is(204));

        assertThat(login().getStatus(), is(200));
        // El enlace solo se puede usar una vez
        assertThat(confirmar(token), is(400));
    }

    @Test
    void testConUnaContrasenaIncorrectaNoSeSabeSiFaltaConfirmar() throws Exception {
        assertThat(registrar(), is(201));

        int estado = mockMvc.perform(post("/api/v1/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new LoginDTORequest(EMAIL, "Otra1234!"))))
                .andReturn().getResponse().getStatus();

        assertThat(estado, is(401));
    }

    @Test
    void testReenviarMandaUnEnlaceNuevoQueSirve() throws Exception {
        assertThat(registrar(), is(201));

        int reenvio = mockMvc.perform(post("/api/v1/reenviar-confirmacion")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new ReenviarConfirmacionDTORequest(EMAIL))))
                .andReturn().getResponse().getStatus();
        assertThat(reenvio, is(202));

        assertThat(confirmar(tokenDelUltimoCorreo()), is(204));
        assertThat(login().getStatus(), is(200));
    }

    @Test
    void testUnTokenInventadoDa400() throws Exception {
        assertThat(confirmar("token-inventado"), is(400));
    }
}
