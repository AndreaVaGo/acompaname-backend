package dev.andrea.acompaname_backend.user;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.confirmacionemail.ConfirmacionEmailService;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.user.dtos.ActualizarContactoDTO;
import dev.andrea.acompaname_backend.user.dtos.CambiarPasswordDTO;
import dev.andrea.acompaname_backend.user.dtos.MisDatosDTO;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTORequest;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTOResponse;

@ExtendWith(MockitoExtension.class)
public class UsuarioServiceImplTest {
    @InjectMocks
    private UsuarioServiceImpl service;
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

    @BeforeEach
    void setUp() {
        service = new UsuarioServiceImpl(repository, roleRepository, perfilCuidadorRepository, passwordEncoder,
                anonimizador, exportador, confirmacionEmail);
    }

    private RoleEntity crearRolMock() {
        RoleEntity rol = new RoleEntity();
        rol.setId(1L);
        rol.setName("FAMILIA");
        return rol;
    }

    @Test
    void testGetEntitiesSoloDevuelveAlUsuarioLogueado() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);
        RoleEntity rol = crearRolMock();
        UsuarioEntity juan = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "1234", Set.of(rol));
        when(repository.findByEmail("juan@test.com")).thenReturn(Optional.of(juan));

        List<UsuarioDTOResponse> usuarios = service.getEntities();

        assertThat(usuarios.size(), is(equalTo(1)));
        assertThat(usuarios.get(0).nombre(), is(equalTo("Juan")));
        verify(repository, never()).findAll();
    }

    @Test
    void testGetById() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "1234", Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));

        UsuarioDTOResponse usuario = service.getById(1L);

        assertThat(usuario.nombre(), is(equalTo("Juan")));
        assertThat(usuario.email(), is(equalTo("juan@test.com")));
    }

    @Test
    void testStoreUsuario() {
        RoleEntity rol = crearRolMock();
        when(roleRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("12345678")).thenReturn("encriptada123");

        UsuarioDTORequest dto = new UsuarioDTORequest("Ana", "ana@test.com", "600555666", "12345678", Set.of(1L));
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(
                new UsuarioEntity(1L, dto.nombre(), dto.email(), dto.telefono(), "encriptada123", Set.of(rol)));

        UsuarioDTOResponse entity = service.storeEntity(dto);
        assertThat(entity.nombre(), is(equalTo("Ana")));
    }

    @Test
    void testStoreUsuarioCreaLaCuentaSinConfirmarYEnviaElEnlace() {
        RoleEntity rol = crearRolMock();
        when(roleRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("12345678")).thenReturn("encriptada123");
        UsuarioDTORequest dto = new UsuarioDTORequest("Ana", "ana@test.com", "600555666", "12345678", Set.of(1L));
        UsuarioEntity guardado = new UsuarioEntity(1L, dto.nombre(), dto.email(), dto.telefono(), "encriptada123",
                Set.of(rol));
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(guardado);

        service.storeEntity(dto);

        org.mockito.ArgumentCaptor<UsuarioEntity> captor = org.mockito.ArgumentCaptor.forClass(UsuarioEntity.class);
        Mockito.verify(repository).save(captor.capture());
        assertThat(captor.getValue().isEmailVerificado(), is(false));
        Mockito.verify(confirmacionEmail).enviarEnlace(guardado);
    }

    @Test
    void testDeleteById() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "1234", Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));

        service.deleteById(1L);
        // No se borra la fila: se anonimiza, para no romper el historial de la otra parte
        Mockito.verify(anonimizador).anonimizar(usuarioMock);
        Mockito.verify(repository, Mockito.never()).deleteById(Mockito.anyLong());
    }

    @Test
    void testUpdate() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioExistente = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "1234",
                Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(usuarioExistente);

        UsuarioDTORequest dto = new UsuarioDTORequest("Ana", "ana@test.com", "600555666", "12345678", Set.of(1L));
        UsuarioDTOResponse resultado = service.update(1L, dto);
        assertThat(resultado.nombre(), is(equalTo("Ana")));
    }

    @Test
    void testUpdateNoCambiaLosRolesNiLaPassword() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rolFamilia = crearRolMock();
        UsuarioEntity usuarioExistente = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "cifrada",
                Set.of(rolFamilia));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(usuarioExistente);

        // El body intenta cambiar el rol (2 = CUIDADOR) y poner otra contraseña
        UsuarioDTORequest dto = new UsuarioDTORequest("Juan", "juan@test.com", "600111222", "otraPassword1",
                Set.of(2L));
        service.update(1L, dto);

        assertThat(usuarioExistente.getRoles(), is(equalTo(Set.of(rolFamilia))));
        assertThat(usuarioExistente.getPassword(), is(equalTo("cifrada")));
        verify(roleRepository, never()).findById(Mockito.anyLong());
        verify(passwordEncoder, never()).encode(Mockito.anyString());
    }

    @Test
    void testCambiarPasswordGuardaLaNuevaCifrada() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "cifradaVieja",
                Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));
        when(passwordEncoder.matches("actual1234", "cifradaVieja")).thenReturn(true);
        when(passwordEncoder.matches("nueva12345", "cifradaVieja")).thenReturn(false);
        when(passwordEncoder.encode("nueva12345")).thenReturn("cifradaNueva");

        service.cambiarPassword(1L, new CambiarPasswordDTO("actual1234", "nueva12345"));

        assertThat(usuarioMock.getPassword(), is(equalTo("cifradaNueva")));
        verify(repository).save(usuarioMock);
    }

    // ACOM-260: al cambiar la contraseña se cierran las sesiones abiertas
    @Test
    void testCambiarPasswordCierraLasSesionesAbiertas() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "cifradaVieja",
                Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));
        when(passwordEncoder.matches("actual1234", "cifradaVieja")).thenReturn(true);
        when(passwordEncoder.matches("nueva12345", "cifradaVieja")).thenReturn(false);
        when(passwordEncoder.encode("nueva12345")).thenReturn("cifradaNueva");

        service.cambiarPassword(1L, new CambiarPasswordDTO("actual1234", "nueva12345"));

        assertThat(usuarioMock.getSesionesValidasDesde(), is(org.hamcrest.Matchers.notNullValue()));
    }

    // ACOM-265: cerrar sesión en todos los dispositivos
    @Test
    void testCerrarSesionesInvalidaLosTokensAnterioresYGuarda() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "cifrada",
                Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));

        service.cerrarSesiones(1L);

        assertThat(usuarioMock.getSesionesValidasDesde(), is(org.hamcrest.Matchers.notNullValue()));
        verify(repository).save(usuarioMock);
    }

    // ACOM-267: descargar mis datos
    @Test
    void testExportarDatosDelropioUsuarioDelegaEnElExportador() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "cifrada",
                Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));
        MisDatosDTO esperado = new MisDatosDTO(null, null, null, List.of(), List.of(), List.of(), List.of(),
                List.of());
        when(exportador.exportar(usuarioMock)).thenReturn(esperado);

        MisDatosDTO resultado = service.exportarDatos(1L);

        assertThat(resultado, is(equalTo(esperado)));
    }

    @Test
    void testActualizarContactoCambiaNombreEmailYTelefono() {
        Authentication auth = new UsernamePasswordAuthenticationToken("juan@test.com", null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        RoleEntity rol = crearRolMock();
        UsuarioEntity usuarioMock = new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "cifrada",
                Set.of(rol));
        when(repository.findById(1L)).thenReturn(Optional.of(usuarioMock));
        when(repository.findByEmail("nuevo@test.com")).thenReturn(Optional.empty());
        when(repository.save(usuarioMock)).thenReturn(usuarioMock);

        UsuarioDTOResponse resultado = service.actualizarContacto(1L,
                new ActualizarContactoDTO("Juan Nuevo", "nuevo@test.com", "699000111"));

        assertThat(resultado.nombre(), is(equalTo("Juan Nuevo")));
        assertThat(resultado.email(), is(equalTo("nuevo@test.com")));
        assertThat(resultado.telefono(), is(equalTo("699000111")));
        assertThat(usuarioMock.getPassword(), is(equalTo("cifrada")));
    }
}