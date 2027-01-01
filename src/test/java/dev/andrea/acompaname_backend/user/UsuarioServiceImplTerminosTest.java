package dev.andrea.acompaname_backend.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.confirmacionemail.ConfirmacionEmailService;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTORequest;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionSinAceptarTerminos;

// Al registrarse hay que marcar la casilla de términos y privacidad, y se guarda cuándo y qué versión (ACOM-285)
@ExtendWith(MockitoExtension.class)
public class UsuarioServiceImplTerminosTest {

    @Mock
    private UsuarioRepository repository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PerfilCuidadorRepository perfilCuidadorRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AnonimizadorDeCuenta anonimizador;
    @Mock
    private ExportadorDeDatos exportador;
    @Mock
    private ConfirmacionEmailService confirmacionEmail;

    private UsuarioServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UsuarioServiceImpl(repository, roleRepository, perfilCuidadorRepository, passwordEncoder,
                anonimizador, exportador, confirmacionEmail);
    }

    private UsuarioDTORequest registro(Boolean aceptaTerminos) {
        return new UsuarioDTORequest("Ana", "nuevo@test.com", "600111222", "Clave#1234", Set.of(1L), null,
                aceptaTerminos);
    }

    @Test
    void sinMarcarLaCasillaNoSeCreaLaCuenta() {
        assertThrows(UsuarioExceptionSinAceptarTerminos.class, () -> service.storeEntity(registro(false)));

        verify(repository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void sinValorEnLaCasillaNoSeCreaLaCuenta() {
        assertThrows(UsuarioExceptionSinAceptarTerminos.class, () -> service.storeEntity(registro(null)));

        verify(repository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void conLaCasillaMarcadaSeGuardaLaFechaYLaVersionAceptadas() {
        RoleEntity rol = new RoleEntity();
        rol.setId(1L);
        rol.setName("FAMILIA");
        when(repository.findByEmail("nuevo@test.com")).thenReturn(Optional.empty());
        when(roleRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("Clave#1234")).thenReturn("hash");
        when(repository.save(any(UsuarioEntity.class))).thenAnswer(llamada -> llamada.getArgument(0));

        service.storeEntity(registro(true));

        ArgumentCaptor<UsuarioEntity> guardado = ArgumentCaptor.forClass(UsuarioEntity.class);
        verify(repository).save(guardado.capture());
        assertNotNull(guardado.getValue().getFechaAceptacionTerminos());
        assertEquals(TerminosYPrivacidad.VERSION_ACTUAL, guardado.getValue().getVersionTerminos());
    }
}
