package dev.andrea.acompaname_backend.confirmacionemail;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.andrea.acompaname_backend.security.DemasiadasPeticionesException;
import dev.andrea.acompaname_backend.security.LimitadorDePeticiones;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = ConfirmacionEmailController.class)
@AutoConfigureMockMvc(addFilters = false)
public class ConfirmacionEmailControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private ConfirmacionEmailService service;
    @MockitoBean
    private LimitadorDePeticiones limitador;

    private MockHttpServletResponse confirmar(String token) throws Exception {
        return mockMvc.perform(post("/api/v1/confirmar-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new ConfirmarEmailDTORequest(token))))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse reenviar(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/reenviar-confirmacion")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new ReenviarConfirmacionDTORequest(email))))
                .andReturn().getResponse();
    }

    @Test
    void confirmarDevuelve204YPasaElTokenAlServicio() throws Exception {
        MockHttpServletResponse respuesta = confirmar("abc");

        assertThat(respuesta.getStatus(), is(204));
        verify(service).confirmar("abc");
    }

    @Test
    void confirmarConTokenInvalidoDevuelve400() throws Exception {
        doThrow(new TokenConfirmacionInvalidoException()).when(service).confirmar("malo");

        assertThat(confirmar("malo").getStatus(), is(400));
    }

    @Test
    void confirmarSinTokenDevuelve400YNoLlamaAlServicio() throws Exception {
        assertThat(confirmar("").getStatus(), is(400));

        verify(service, never()).confirmar(anyString());
    }

    @Test
    void confirmarCompruebaElLimiteDePeticiones() throws Exception {
        confirmar("abc");

        verify(limitador).comprobar(org.mockito.ArgumentMatchers.startsWith("confirmar-email:"));
    }

    @Test
    void confirmarConDemasiadasPeticionesDevuelve429() throws Exception {
        doThrow(new DemasiadasPeticionesException("Demasiados intentos")).when(limitador).comprobar(anyString());

        assertThat(confirmar("abc").getStatus(), is(429));
        verify(service, never()).confirmar(anyString());
    }

    @Test
    void reenviarDevuelve202ConElMensajeDeSiempre() throws Exception {
        MockHttpServletResponse respuesta = reenviar("ana@test.com");

        assertThat(respuesta.getStatus(), is(202));
        assertThat(respuesta.getContentAsString(), is(equalTo(ConfirmacionEmailController.MENSAJE_REENVIO)));
        verify(service).reenviar("ana@test.com");
    }

    @Test
    void reenviarConEmailSinFormatoDevuelve400() throws Exception {
        assertThat(reenviar("no-es-un-correo").getStatus(), is(400));

        verify(service, never()).reenviar(anyString());
    }

    @Test
    void reenviarCompruebaElLimiteDePeticiones() throws Exception {
        reenviar("ana@test.com");

        verify(limitador).comprobar(org.mockito.ArgumentMatchers.startsWith("reenviar-confirmacion:"));
    }
}
