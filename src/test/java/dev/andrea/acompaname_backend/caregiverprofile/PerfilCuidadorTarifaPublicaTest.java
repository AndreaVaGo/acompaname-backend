package dev.andrea.acompaname_backend.caregiverprofile;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.andrea.acompaname_backend.caregiverprofile.dtos.PerfilCuidadorDTOResponse;
import dev.andrea.acompaname_backend.caregiverprofile.mappers.PerfilCuidadorMapper;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// ACOM-305: en la beta gratuita (pagos.activos = false) las respuestas públicas no llevan la tarifa
// ni el recargo por persona extra. El propio perfil de la persona cuidadora sí los sigue teniendo.
@ExtendWith(MockitoExtension.class)
public class PerfilCuidadorTarifaPublicaTest {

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

    private PerfilCuidadorEntity crearPerfil() {
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setId(101L);
        usuario.setNombre("Pepe");
        PerfilCuidadorEntity perfil = new PerfilCuidadorEntity(1L, "Geriatría", 4, new BigDecimal("18.00"), "Bio",
                false, false, usuario);
        perfil.setRecargoPersonaExtra(30);
        return perfil;
    }

    @Test
    void testLaListaPublicaNoLlevaTarifaNiRecargoSiLosPagosEstanApagados() {
        service.setPagosActivos(false);
        when(repository.findAllConUsuario()).thenReturn(List.of(crearPerfil()));

        List<PerfilCuidadorDTOResponse> lista = service.getEntities();

        assertThat(lista.get(0).tarifaHora(), is(nullValue()));
        assertThat(lista.get(0).recargoPersonaExtra(), is(nullValue()));
    }

    @Test
    void testElPerfilPublicoNoLlevaTarifaNiRecargoSiLosPagosEstanApagados() {
        service.setPagosActivos(false);
        when(repository.findById(1L)).thenReturn(Optional.of(crearPerfil()));

        PerfilCuidadorDTOResponse dto = service.getById(1L);

        assertThat(dto.tarifaHora(), is(nullValue()));
        assertThat(dto.recargoPersonaExtra(), is(nullValue()));
    }

    @Test
    void testLaListaPublicaLlevaTarifaYRecargoSiLosPagosEstanActivos() {
        service.setPagosActivos(true);
        when(repository.findAllConUsuario()).thenReturn(List.of(crearPerfil()));

        List<PerfilCuidadorDTOResponse> lista = service.getEntities();

        assertThat(lista.get(0).tarifaHora(), is(equalTo(new BigDecimal("18.00"))));
        assertThat(lista.get(0).recargoPersonaExtra(), is(equalTo(30)));
    }

    @Test
    void testElPerfilPublicoLlevaTarifaYRecargoSiLosPagosEstanActivos() {
        service.setPagosActivos(true);
        when(repository.findById(1L)).thenReturn(Optional.of(crearPerfil()));

        PerfilCuidadorDTOResponse dto = service.getById(1L);

        assertThat(dto.tarifaHora(), is(equalTo(new BigDecimal("18.00"))));
        assertThat(dto.recargoPersonaExtra(), is(equalTo(30)));
    }

    @Test
    void testElPerfilPropioSigueLlevandoLaTarifa() {
        // toDTO es el que usa la persona cuidadora para ver y editar su propio perfil
        PerfilCuidadorDTOResponse dto = PerfilCuidadorMapper.toDTO(crearPerfil());

        assertThat(dto.tarifaHora(), is(equalTo(new BigDecimal("18.00"))));
        assertThat(dto.recargoPersonaExtra(), is(equalTo(30)));
    }
}
