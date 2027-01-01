package dev.andrea.acompaname_backend.confirmacionemail;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.andrea.acompaname_backend.mail.CorreoException;
import dev.andrea.acompaname_backend.mail.ServicioDeCorreo;
import dev.andrea.acompaname_backend.passwordreset.CodificadorDeTokens;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
public class ConfirmacionEmailServiceImplTest {

    private static final String URL_FRONT = "http://localhost:5173";

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ConfirmacionEmailTokenRepository tokenRepository;
    @Mock
    private ServicioDeCorreo correo;

    private ConfirmacionEmailServiceImpl service;
    private UsuarioEntity ana;

    @BeforeEach
    void setUp() {
        service = new ConfirmacionEmailServiceImpl(usuarioRepository, tokenRepository, correo, 24, URL_FRONT);
        ana = UsuarioEntity.builder().id(1L).nombre("Ana").email("ana@test.com").emailVerificado(false).build();
    }

    // ---------- enviarEnlace ----------

    @Test
    void enviarEnlaceGuardaSoloElHashYMandaElTokenPorCorreo() {
        service.enviarEnlace(ana);

        ArgumentCaptor<ConfirmacionEmailTokenEntity> guardado = ArgumentCaptor
                .forClass(ConfirmacionEmailTokenEntity.class);
        verify(tokenRepository).save(guardado.capture());
        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(org.mockito.ArgumentMatchers.eq("ana@test.com"), anyString(), texto.capture());

        String token = texto.getValue().split("token=")[1].split("\\s")[0];
        assertThat(guardado.getValue().getTokenHash(), is(CodificadorDeTokens.hash(token)));
        assertThat(guardado.getValue().getTokenHash(), is(not(token)));
        assertThat(texto.getValue(), containsString(URL_FRONT + "/confirmar-email?token="));
    }

    @Test
    void enviarEnlaceBorraLosEnlacesAnterioresDeEsaPersona() {
        service.enviarEnlace(ana);

        verify(tokenRepository).deleteByUsuarioId(1L);
    }

    @Test
    void enviarEnlaceCaducaEn24Horas() {
        LocalDateTime antes = LocalDateTime.now();

        service.enviarEnlace(ana);

        ArgumentCaptor<ConfirmacionEmailTokenEntity> guardado = ArgumentCaptor
                .forClass(ConfirmacionEmailTokenEntity.class);
        verify(tokenRepository).save(guardado.capture());
        assertThat(guardado.getValue().getExpiraEn().isAfter(antes.plusHours(23)), is(true));
        assertThat(guardado.getValue().getExpiraEn().isBefore(antes.plusHours(25)), is(true));
    }

    @Test
    void siFallaElCorreoNoSeLanzaErrorParaNoEstropearElRegistro() {
        doThrow(new CorreoException("fallo", new RuntimeException())).when(correo)
                .enviar(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> service.enviarEnlace(ana));
    }

    // ---------- confirmar ----------

    private ConfirmacionEmailTokenEntity tokenGuardado(String token, LocalDateTime expiraEn) {
        ConfirmacionEmailTokenEntity entidad = ConfirmacionEmailTokenEntity.builder()
                .tokenHash(CodificadorDeTokens.hash(token)).usuario(ana).expiraEn(expiraEn).build();
        when(tokenRepository.findByTokenHash(CodificadorDeTokens.hash(token))).thenReturn(Optional.of(entidad));
        return entidad;
    }

    @Test
    void confirmarConUnTokenValidoMarcaElCorreoComoConfirmadoYBorraLosTokens() {
        tokenGuardado("abc", LocalDateTime.now().plusHours(1));

        service.confirmar("abc");

        assertThat(ana.isEmailVerificado(), is(true));
        verify(usuarioRepository).save(ana);
        verify(tokenRepository).deleteByUsuarioId(1L);
    }

    @Test
    void confirmarConUnTokenCaducadoLanzaErrorYNoConfirma() {
        tokenGuardado("abc", LocalDateTime.now().minusMinutes(1));

        assertThrows(TokenConfirmacionInvalidoException.class, () -> service.confirmar("abc"));

        assertThat(ana.isEmailVerificado(), is(false));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void confirmarConUnTokenQueNoExisteLanzaError() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThrows(TokenConfirmacionInvalidoException.class, () -> service.confirmar("nada"));
    }

    @Test
    void confirmarConUnTokenVacioLanzaErrorSinMirarLaBaseDeDatos() {
        assertThrows(TokenConfirmacionInvalidoException.class, () -> service.confirmar(" "));

        verifyNoInteractions(tokenRepository);
    }

    // ---------- reenviar ----------

    @Test
    void reenviarMandaOtroEnlaceSiLaCuentaEstaPendiente() {
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));

        service.reenviar("ana@test.com");

        verify(correo).enviar(org.mockito.ArgumentMatchers.eq("ana@test.com"), anyString(), anyString());
    }

    @Test
    void reenviarNoHaceNadaSiElCorreoNoExiste() {
        when(usuarioRepository.findByEmail("nadie@test.com")).thenReturn(Optional.empty());

        service.reenviar("nadie@test.com");

        verifyNoInteractions(correo);
    }

    @Test
    void reenviarNoHaceNadaSiLaCuentaYaEstaConfirmada() {
        ana.setEmailVerificado(true);
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));

        service.reenviar("ana@test.com");

        verifyNoInteractions(correo);
    }

    @Test
    void reenviarNoHaceNadaSiLaCuentaEstaBloqueada() {
        ana.setActivo(false);
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));

        service.reenviar("ana@test.com");

        verifyNoInteractions(correo);
    }
}
