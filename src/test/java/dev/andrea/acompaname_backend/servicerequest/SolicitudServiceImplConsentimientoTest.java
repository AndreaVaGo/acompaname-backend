package dev.andrea.acompaname_backend.servicerequest;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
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
import org.mockito.ArgumentCaptor;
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
import dev.andrea.acompaname_backend.servicerequest.exceptions.SolicitudExceptionSinConsentimiento;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;

// Tests del consentimiento explícito para tratar los datos de la persona cuidada (ACOM-274)
@ExtendWith(MockitoExtension.class)
public class SolicitudServiceImplConsentimientoTest {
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

        private UsuarioEntity crearFamilia() {
                return new UsuarioEntity(1L, "Ana", "ana@test.com", "600111222", "1234", Set.of(rol(1L, "FAMILIA")));
        }

        private PerfilCuidadorEntity crearCuidador() {
                return new PerfilCuidadorEntity(1L, "Geriatría", 4, new BigDecimal("18.00"), "Bio", true, true,
                                new UsuarioEntity(2L, "Pepe", "pepe@test.com", "600333444", "5678",
                                                Set.of(rol(2L, "CUIDADOR"))));
        }

        // Petición completa (15 datos); el último es el consentimiento
        private SolicitudDTORequest peticion(Boolean consentimiento) {
                return new SolicitudDTORequest("Acompañamiento", "Manuel", null, 80, LocalDate.of(2099, 9, 10), null,
                                1L, 1L, List.of("movilidad"), null, null, LocalTime.of(9, 0), LocalTime.of(12, 0),
                                null, consentimiento);
        }

        @Test
        void testStoreEntitySinConsentimientoSeRechazaYNoSeGuardaNada() {
                assertThrows(SolicitudExceptionSinConsentimiento.class, () -> service.storeEntity(peticion(null)));
                verify(repository, never()).save(Mockito.any(SolicitudEntity.class));
        }

        @Test
        void testStoreEntityConConsentimientoFalsoSeRechaza() {
                assertThrows(SolicitudExceptionSinConsentimiento.class, () -> service.storeEntity(peticion(false)));
                verify(repository, never()).save(Mockito.any(SolicitudEntity.class));
        }

        @Test
        void testStoreEntityConConsentimientoGuardaLaFechaYLaVersionDelTexto() {
                when(usuarioRepository.findById(1L)).thenReturn(Optional.of(crearFamilia()));
                when(perfilCuidadorRepository.findById(1L)).thenReturn(Optional.of(crearCuidador()));
                when(repository.save(Mockito.any(SolicitudEntity.class)))
                                .thenAnswer(invocacion -> invocacion.getArgument(0));

                service.storeEntity(peticion(true));

                ArgumentCaptor<SolicitudEntity> captor = ArgumentCaptor.forClass(SolicitudEntity.class);
                verify(repository).save(captor.capture());
                assertThat(captor.getValue().getFechaConsentimiento(), is(notNullValue()));
                assertThat(captor.getValue().getVersionConsentimiento(),
                                is(equalTo(ConsentimientoDeSalud.VERSION_ACTUAL)));
        }
}
