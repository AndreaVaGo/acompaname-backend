package dev.andrea.acompaname_backend.caregiverprofile;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import dev.andrea.acompaname_backend.caregiverprofile.dtos.PerfilCuidadorDTOResponse;
import dev.andrea.acompaname_backend.caregiverprofile.exceptions.PerfilCuidadorExceptionNotFound;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// En la búsqueda y en los perfiles, las cuentas reales y las de la demostración no se ven entre sí (ACOM-314)
@ExtendWith(MockitoExtension.class)
public class PerfilCuidadorServiceImplDemoTest {

    @Mock
    private PerfilCuidadorRepository repository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ValoracionRepository valoracionRepository;
    @Mock
    private FotoValidador fotoValidador;

    private PerfilCuidadorServiceImpl service;

    @BeforeEach
    void setup() {
        service = new PerfilCuidadorServiceImpl(repository, usuarioRepository, valoracionRepository, fotoValidador);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private PerfilCuidadorEntity crearPerfil(Long id, String nombre, boolean demo) {
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setId(id + 100);
        usuario.setNombre(nombre);
        usuario.setEsDemo(demo);
        return new PerfilCuidadorEntity(id, "Geriatría", 4, new BigDecimal("18.00"), "Bio", false, false, usuario);
    }

    // Inicia sesión como una persona real (esDemo = false) o de la demostración (esDemo = true)
    private void iniciarSesion(boolean demo) {
        UsuarioEntity quienMira = new UsuarioEntity();
        quienMira.setEmail("ana@test.com");
        quienMira.setEsDemo(demo);
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(quienMira));
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("ana@test.com", null));
    }

    private void hayUnaRealYUnaDemo() {
        when(repository.findAllConUsuario())
                .thenReturn(List.of(crearPerfil(1L, "Pepe", false), crearPerfil(2L, "Marta", true)));
    }

    @Test
    void testUnaPersonaRealSoloVeCuidadoresReales() {
        iniciarSesion(false);
        hayUnaRealYUnaDemo();

        List<PerfilCuidadorDTOResponse> lista = service.getEntities();

        assertThat(lista.size(), is(equalTo(1)));
        assertThat(lista.get(0).id(), is(equalTo(1L)));
    }

    @Test
    void testUnaCuentaDemoSoloVeCuidadoresDemo() {
        iniciarSesion(true);
        hayUnaRealYUnaDemo();

        List<PerfilCuidadorDTOResponse> lista = service.getEntities();

        assertThat(lista.size(), is(equalTo(1)));
        assertThat(lista.get(0).id(), is(equalTo(2L)));
    }

    @Test
    void testUnaVisitaSinSesionNoVeCuidadoresDemo() {
        hayUnaRealYUnaDemo();

        List<PerfilCuidadorDTOResponse> lista = service.getEntities();

        assertThat(lista.size(), is(equalTo(1)));
        assertThat(lista.get(0).id(), is(equalTo(1L)));
    }

    @Test
    void testUnaPersonaRealNoPuedeAbrirElPerfilDeUnCuidadorDemo() {
        iniciarSesion(false);
        when(repository.findById(2L)).thenReturn(Optional.of(crearPerfil(2L, "Marta", true)));

        assertThrows(PerfilCuidadorExceptionNotFound.class, () -> service.getById(2L));
    }

    @Test
    void testUnaCuentaDemoNoPuedeAbrirElPerfilDeUnCuidadorReal() {
        iniciarSesion(true);
        when(repository.findById(1L)).thenReturn(Optional.of(crearPerfil(1L, "Pepe", false)));

        assertThrows(PerfilCuidadorExceptionNotFound.class, () -> service.getById(1L));
    }

    @Test
    void testUnaCuentaDemoPuedeAbrirElPerfilDeUnCuidadorDemo() {
        iniciarSesion(true);
        when(repository.findById(2L)).thenReturn(Optional.of(crearPerfil(2L, "Marta", true)));

        assertDoesNotThrow(() -> service.getById(2L));
    }
}
