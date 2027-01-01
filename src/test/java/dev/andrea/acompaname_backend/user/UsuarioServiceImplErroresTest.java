package dev.andrea.acompaname_backend.user;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.confirmacionemail.ConfirmacionEmailService;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.role.RoleRepository;
import dev.andrea.acompaname_backend.user.dtos.ActualizarContactoDTO;
import dev.andrea.acompaname_backend.user.dtos.CambiarPasswordDTO;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTORequest;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTOResponse;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionEmailDuplicado;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionNotFound;
import dev.andrea.acompaname_backend.user.exceptions.UsuarioExceptionPasswordInvalida;

// Tests de los casos de error y de seguridad de UsuarioServiceImpl:
// email repetido (409), usuario que no existe (404), datos de otra persona (403),
// errores al cambiar la contraseña (400) y al actualizar los datos de contacto.
@ExtendWith(MockitoExtension.class)
public class UsuarioServiceImplErroresTest {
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
    private SecurityContext contextoOriginal;

    @BeforeEach
    void setup() {
        // Uso un contexto de seguridad vacío para no afectar a los otros tests
        contextoOriginal = SecurityContextHolder.getContext();
        SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext());
        service = new UsuarioServiceImpl(repository, roleRepository, perfilCuidadorRepository, passwordEncoder,
                anonimizador, exportador, confirmacionEmail);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.setContext(contextoOriginal);
    }

    private void loguearComo(String email) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(email, null));
    }

    private RoleEntity rol(Long id, String nombre) {
        RoleEntity rol = new RoleEntity();
        rol.setId(id);
        rol.setName(nombre);
        return rol;
    }

    private UsuarioEntity juan() {
        return new UsuarioEntity(1L, "Juan", "juan@test.com", "600111222", "1234", Set.of(rol(1L, "FAMILIA")));
    }

    private UsuarioDTORequest dtoAna(Long rolId) {
        return new UsuarioDTORequest("Ana", "ana@test.com", "600555666", "12345678", Set.of(rolId));
    }

    @Test
    void testRegistroConEmailRepetidoDaConflictoYNoGuarda() {
        when(repository.findByEmail("ana@test.com")).thenReturn(Optional.of(juan()));

        assertThrows(UsuarioExceptionEmailDuplicado.class, () -> service.storeEntity(dtoAna(1L)));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testRegistroDeCuidadorCreaSuPerfilVacio() {
        RoleEntity rolCuidador = rol(2L, "CUIDADOR");
        when(roleRepository.findById(2L)).thenReturn(Optional.of(rolCuidador));
        when(passwordEncoder.encode("12345678")).thenReturn("encriptada123");
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(
                new UsuarioEntity(5L, "Ana", "ana@test.com", "600555666", "encriptada123", Set.of(rolCuidador)));

        UsuarioDTOResponse usuario = service.storeEntity(dtoAna(2L));

        assertThat(usuario.nombre(), is(equalTo("Ana")));
        verify(perfilCuidadorRepository).save(Mockito.any(PerfilCuidadorEntity.class));
    }

    @Test
    void testRegistroDeFamiliaNoCreaPerfilDeCuidador() {
        RoleEntity rolFamilia = rol(1L, "FAMILIA");
        when(roleRepository.findById(1L)).thenReturn(Optional.of(rolFamilia));
        when(passwordEncoder.encode("12345678")).thenReturn("encriptada123");
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(
                new UsuarioEntity(5L, "Ana", "ana@test.com", "600555666", "encriptada123", Set.of(rolFamilia)));

        service.storeEntity(dtoAna(1L));

        verify(perfilCuidadorRepository, never()).save(Mockito.any(PerfilCuidadorEntity.class));
    }

    @Test
    void testRegistroConRolQueNoExisteDaNotFoundYNoGuarda() {
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UsuarioExceptionNotFound.class, () -> service.storeEntity(dtoAna(99L)));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testRegistroConRolAdminDaAccesoDenegadoYNoGuarda() {
        when(roleRepository.findById(3L)).thenReturn(Optional.of(rol(3L, "ADMIN")));

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.storeEntity(dtoAna(3L)));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testUpdateConEmailDeOtroUsuarioDaConflictoYNoGuarda() {
        loguearComo("juan@test.com");
        UsuarioEntity ana = new UsuarioEntity(2L, "Ana", "ana@test.com", "600555666", "1234",
                Set.of(rol(1L, "FAMILIA")));
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));
        when(repository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));

        assertThrows(UsuarioExceptionEmailDuplicado.class, () -> service.update(1L, dtoAna(1L)));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testUpdateConMiPropioEmailNoDaConflicto() {
        loguearComo("juan@test.com");
        UsuarioEntity juan = juan();
        when(repository.findById(1L)).thenReturn(Optional.of(juan));
        when(repository.save(Mockito.any(UsuarioEntity.class))).thenReturn(juan);
        UsuarioDTORequest dto = new UsuarioDTORequest("Juan Nuevo", "juan@test.com", "600999888", "12345678",
                Set.of(1L));

        UsuarioDTOResponse resultado = service.update(1L, dto);

        assertThat(resultado.email(), is(equalTo("juan@test.com")));
        verify(repository, never()).findByEmail(Mockito.anyString());
    }

    @Test
    void testGetByIdNoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UsuarioExceptionNotFound.class, () -> service.getById(99L));
    }

    @Test
    void testGetByIdDeOtroUsuarioDaAccesoDenegado() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.getById(1L));
    }

    @Test
    void testDeleteDeOtroUsuarioDaAccesoDenegadoYNoBorra() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.deleteById(1L));
        verify(repository, never()).deleteById(Mockito.anyLong());
        verify(anonimizador, never()).anonimizar(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testUpdateDeOtroUsuarioDaAccesoDenegadoYNoGuarda() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.update(1L, dtoAna(1L)));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testCambiarPasswordConPasswordActualIncorrectaNoGuarda() {
        loguearComo("juan@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));
        when(passwordEncoder.matches("incorrecta", "1234")).thenReturn(false);
        CambiarPasswordDTO dto = new CambiarPasswordDTO("incorrecta", "nueva12345");

        assertThrows(UsuarioExceptionPasswordInvalida.class, () -> service.cambiarPassword(1L, dto));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testCambiarPasswordIgualALaActualNoGuarda() {
        loguearComo("juan@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));
        when(passwordEncoder.matches("actual1234", "1234")).thenReturn(true);
        CambiarPasswordDTO dto = new CambiarPasswordDTO("actual1234", "actual1234");

        assertThrows(UsuarioExceptionPasswordInvalida.class, () -> service.cambiarPassword(1L, dto));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testCambiarPasswordDeOtroUsuarioDaAccesoDenegadoYNoGuarda() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));
        CambiarPasswordDTO dto = new CambiarPasswordDTO("actual1234", "nueva12345");

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.cambiarPassword(1L, dto));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    // ACOM-265
    @Test
    void testCerrarSesionesDeOtroUsuarioDaAccesoDenegadoYNoGuarda() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.cerrarSesiones(1L));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    // ACOM-267: nadie puede descargar los datos de otra persona
    @Test
    void testExportarDatosDeOtroUsuarioDaAccesoDenegadoYNoExporta() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.exportarDatos(1L));
        verify(exportador, never()).exportar(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testActualizarContactoConEmailDeOtroUsuarioDaConflictoYNoGuarda() {
        loguearComo("juan@test.com");
        UsuarioEntity ana = new UsuarioEntity(2L, "Ana", "ana@test.com", "600555666", "1234",
                Set.of(rol(1L, "FAMILIA")));
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));
        when(repository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));
        ActualizarContactoDTO dto = new ActualizarContactoDTO("Juan", "ana@test.com", "600111222");

        assertThrows(UsuarioExceptionEmailDuplicado.class, () -> service.actualizarContacto(1L, dto));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testActualizarContactoConMiPropioEmailNoDaConflicto() {
        loguearComo("juan@test.com");
        UsuarioEntity juan = juan();
        when(repository.findById(1L)).thenReturn(Optional.of(juan));
        when(repository.save(juan)).thenReturn(juan);
        ActualizarContactoDTO dto = new ActualizarContactoDTO("Juan Nuevo", "juan@test.com", "699000111");

        UsuarioDTOResponse resultado = service.actualizarContacto(1L, dto);

        assertThat(resultado.nombre(), is(equalTo("Juan Nuevo")));
        verify(repository, never()).findByEmail(Mockito.anyString());
    }

    @Test
    void testActualizarContactoDeOtroUsuarioDaAccesoDenegadoYNoGuarda() {
        loguearComo("intruso@test.com");
        when(repository.findById(1L)).thenReturn(Optional.of(juan()));
        ActualizarContactoDTO dto = new ActualizarContactoDTO("Juan", "juan@test.com", "600111222");

        assertThrows(UsuarioExceptionAccesoDenegado.class, () -> service.actualizarContacto(1L, dto));
        verify(repository, never()).save(Mockito.any(UsuarioEntity.class));
    }

    @Test
    void testActualizarContactoDeUsuarioQueNoExisteDaNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        ActualizarContactoDTO dto = new ActualizarContactoDTO("Juan", "juan@test.com", "600111222");

        assertThrows(UsuarioExceptionNotFound.class, () -> service.actualizarContacto(99L, dto));
    }
}