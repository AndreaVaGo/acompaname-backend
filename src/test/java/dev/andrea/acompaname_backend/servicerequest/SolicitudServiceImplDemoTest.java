package dev.andrea.acompaname_backend.servicerequest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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
import org.springframework.security.core.context.SecurityContextHolder;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.payment.PagoRepository;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.schedule.BloqueOcupadoRepository;
import dev.andrea.acompaname_backend.servicerequest.dtos.SolicitudDTORequest;
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionAccesoDenegado;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// Las cuentas de la demostración solo piden servicios a otras cuentas de la demostración (ACOM-314)
@ExtendWith(MockitoExtension.class)
public class SolicitudServiceImplDemoTest {
        private SolicitudServiceImpl service;
        @Mock
        private SolicitudRepository repository;
        @Mock
        private UsuarioRepository usuarioRepository;
        @Mock
        private PerfilCuidadorRepository perfilCuidadorRepository;
        @Mock
        private PagoRepository pagoRepository;
        @Mock
        private BloqueOcupadoRepository bloqueRepository;

        @BeforeEach
        void setup() {
                service = new SolicitudServiceImpl(repository, usuarioRepository, perfilCuidadorRepository,
                                pagoRepository, bloqueRepository);
                SecurityContextHolder.getContext()
                                .setAuthentication(new UsernamePasswordAuthenticationToken("ana@test.com", null));
        }

        @AfterEach
        void limpiar() {
                SecurityContextHolder.clearContext();
        }

        private RoleEntity rol(Long id, String nombre) {
                RoleEntity rol = new RoleEntity();
                rol.setId(id);
                rol.setName(nombre);
                return rol;
        }

        private UsuarioEntity familia(boolean demo) {
                UsuarioEntity familia = new UsuarioEntity(1L, "Ana", "ana@test.com", "600111222", "1234",
                                Set.of(rol(1L, "FAMILIA")));
                familia.setEsDemo(demo);
                return familia;
        }

        private PerfilCuidadorEntity cuidador(boolean demo) {
                UsuarioEntity usuario = new UsuarioEntity(2L, "Pepe", "pepe@test.com", "600333444", "5678",
                                Set.of(rol(2L, "CUIDADOR")));
                usuario.setEsDemo(demo);
                return new PerfilCuidadorEntity(1L, "Geriatría", 4, new BigDecimal("18.00"), "Bio", true, true,
                                usuario);
        }

        private SolicitudDTORequest peticion() {
                return new SolicitudDTORequest("Acompañamiento", "Manuel", null, 80, LocalDate.of(2099, 9, 10), null,
                                1L, 1L, List.of("movilidad"), null, null, LocalTime.of(9, 0), LocalTime.of(12, 0),
                                null, true);
        }

        private void prepararPersonas(boolean familiaDemo, boolean cuidadorDemo) {
                when(usuarioRepository.findById(1L)).thenReturn(Optional.of(familia(familiaDemo)));
                when(perfilCuidadorRepository.findById(1L)).thenReturn(Optional.of(cuidador(cuidadorDemo)));
        }

        @Test
        void testFamiliaRealNoPuedePedirleACuidadorDemo() {
                prepararPersonas(false, true);

                assertThrows(SolicitudExceptionAccesoDenegado.class, () -> service.storeEntity(peticion()));
                verify(repository, never()).save(Mockito.any(SolicitudEntity.class));
        }

        @Test
        void testFamiliaDemoNoPuedePedirleACuidadorReal() {
                prepararPersonas(true, false);

                assertThrows(SolicitudExceptionAccesoDenegado.class, () -> service.storeEntity(peticion()));
                verify(repository, never()).save(Mockito.any(SolicitudEntity.class));
        }

        @Test
        void testFamiliaDemoPuedePedirleACuidadorDemo() {
                prepararPersonas(true, true);
                when(repository.save(Mockito.any(SolicitudEntity.class)))
                                .thenAnswer(invocacion -> invocacion.getArgument(0));

                assertDoesNotThrow(() -> service.storeEntity(peticion()));
        }

        @Test
        void testFamiliaRealPuedePedirleACuidadorReal() {
                prepararPersonas(false, false);
                when(repository.save(Mockito.any(SolicitudEntity.class)))
                                .thenAnswer(invocacion -> invocacion.getArgument(0));

                assertDoesNotThrow(() -> service.storeEntity(peticion()));
        }
}
