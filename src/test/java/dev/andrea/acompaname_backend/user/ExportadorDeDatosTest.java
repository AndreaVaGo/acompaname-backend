package dev.andrea.acompaname_backend.user;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.chat.MensajeEntity;
import dev.andrea.acompaname_backend.chat.MensajeRepository;
import dev.andrea.acompaname_backend.fichaje.FichajeEntity;
import dev.andrea.acompaname_backend.fichaje.FichajeRepository;
import dev.andrea.acompaname_backend.fichaje.ResultadoUbicacion;
import dev.andrea.acompaname_backend.fichaje.TipoFichaje;
import dev.andrea.acompaname_backend.payment.EstadoPago;
import dev.andrea.acompaname_backend.payment.PagoEntity;
import dev.andrea.acompaname_backend.payment.PagoRepository;
import dev.andrea.acompaname_backend.review.ValoracionEntity;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.role.RoleEntity;
import dev.andrea.acompaname_backend.schedule.BloqueOcupadoRepository;
import dev.andrea.acompaname_backend.schedule.SuscripcionCalendarioEntity;
import dev.andrea.acompaname_backend.schedule.SuscripcionCalendarioRepository;
import dev.andrea.acompaname_backend.servicerequest.EstadoSolicitud;
import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.servicerequest.SolicitudRepository;
import dev.andrea.acompaname_backend.suggestion.SugerenciaEntity;
import dev.andrea.acompaname_backend.suggestion.SugerenciaRepository;
import dev.andrea.acompaname_backend.user.dtos.MisDatosDTO;
import dev.andrea.acompaname_backend.verificacion.VerificacionRepository;

// ACOM-267: descargar todos mis datos. Lo importante: que salga lo mío y que NO salga lo que no debe
@ExtendWith(MockitoExtension.class)
public class ExportadorDeDatosTest {

    @Mock
    private PerfilCuidadorRepository perfilCuidadorRepository;
    @Mock
    private SolicitudRepository solicitudRepository;
    @Mock
    private ValoracionRepository valoracionRepository;
    @Mock
    private PagoRepository pagoRepository;
    @Mock
    private FichajeRepository fichajeRepository;
    @Mock
    private MensajeRepository mensajeRepository;
    @Mock
    private SugerenciaRepository sugerenciaRepository;
    @Mock
    private VerificacionRepository verificacionRepository;
    @Mock
    private BloqueOcupadoRepository bloqueOcupadoRepository;
    @Mock
    private SuscripcionCalendarioRepository suscripcionCalendarioRepository;

    private ExportadorDeDatos exportador;

    @BeforeEach
    void setUp() {
        exportador = new ExportadorDeDatos(perfilCuidadorRepository, solicitudRepository, valoracionRepository,
                pagoRepository, fichajeRepository, mensajeRepository, sugerenciaRepository,
                verificacionRepository, bloqueOcupadoRepository, suscripcionCalendarioRepository);
    }

    private UsuarioEntity usuario(Long id, String nombre, String email, String rol) {
        RoleEntity role = new RoleEntity();
        role.setName(rol);
        return new UsuarioEntity(id, nombre, email, "600111222", "hash-secreto", Set.of(role), true, true);
    }

    private PerfilCuidadorEntity perfil(UsuarioEntity usuario) {
        return PerfilCuidadorEntity.builder().id(3L).especialidad("Geriatría").anosExperiencia(4)
                .tarifaHora(new BigDecimal("18.00")).bio("Llevo años cuidando").usuario(usuario)
                .foto("data:image/png;base64,AAAA").ciudad("Oviedo").build();
    }

    private SolicitudEntity solicitud(Long id, UsuarioEntity familia, PerfilCuidadorEntity cuidador) {
        return SolicitudEntity.builder().id(id).tipoCuidado("domicilio").nombrePaciente("Abuela Rosa")
                .edadPaciente(88).direccion("Calle Mayor 1").notas("Tiene miedo a los perros")
                .necesidades("Movilidad reducida").fechaCuidado(LocalDate.of(2026, 12, 1))
                .estado(EstadoSolicitud.ACEPTADA).familia(familia).cuidador(cuidador).build();
    }

    @Test
    void laCuentaIncluyeLosDatosDeContactoPeroNuncaLaContrasena() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        when(perfilCuidadorRepository.findByUsuarioEmail("ana@test.com")).thenReturn(Optional.empty());
        when(solicitudRepository.findByParticipante("ana@test.com")).thenReturn(List.of());

        MisDatosDTO datos = exportador.exportar(ana);

        assertThat(datos.cuenta().nombre(), is(equalTo("Ana")));
        assertThat(datos.cuenta().email(), is(equalTo("ana@test.com")));
        assertThat(datos.cuenta().telefono(), is(equalTo("600111222")));
        assertThat(datos.cuenta().roles(), contains("FAMILIA"));
        assertThat(datos.generadoEn(), is(notNullValue()));
        // La contraseña no es un campo del resultado: si alguien lo añade, este toString lo delataría
        assertThat(datos.toString().contains("hash-secreto"), is(false));
    }

    @Test
    void siNoEsCuidadoraNoHayPerfil() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        when(perfilCuidadorRepository.findByUsuarioEmail("ana@test.com")).thenReturn(Optional.empty());
        when(solicitudRepository.findByParticipante("ana@test.com")).thenReturn(List.of());

        MisDatosDTO datos = exportador.exportar(ana);

        assertThat(datos.perfilCuidador(), is(nullValue()));
        assertThat(datos.solicitudes(), is(empty()));
        assertThat(datos.valoraciones(), is(empty()));
        assertThat(datos.pagos(), is(empty()));
    }

    @Test
    void laFamiliaVeLosDatosDeSuPacienteYSusFichajes() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        UsuarioEntity luis = usuario(8L, "Luis", "luis@test.com", "CUIDADOR");
        SolicitudEntity solicitud = solicitud(10L, ana, perfil(luis));
        when(perfilCuidadorRepository.findByUsuarioEmail("ana@test.com")).thenReturn(Optional.empty());
        when(solicitudRepository.findByParticipante("ana@test.com")).thenReturn(List.of(solicitud));
        when(fichajeRepository.findBySolicitudIdOrderByMomentoAsc(10L)).thenReturn(List.of(FichajeEntity.builder()
                .solicitud(solicitud).tipo(TipoFichaje.INICIO).momento(LocalDateTime.of(2026, 12, 1, 9, 0))
                .ubicacion(ResultadoUbicacion.EN_EL_LUGAR).build()));

        MisDatosDTO datos = exportador.exportar(ana);

        MisDatosDTO.Solicitud s = datos.solicitudes().get(0);
        assertThat(s.rol(), is(equalTo("FAMILIA")));
        assertThat(s.nombrePaciente(), is(equalTo("Abuela Rosa")));
        assertThat(s.direccion(), is(equalTo("Calle Mayor 1")));
        assertThat(s.estado(), is(equalTo("ACEPTADA")));
        assertThat(s.fichajes(), hasSize(1));
        assertThat(s.fichajes().get(0).tipo(), is(equalTo("INICIO")));
    }

    // El consentimiento que dio la familia forma parte de sus datos; la cuidadora no lo recibe
    @Test
    void laFamiliaRecibeSuConsentimientoYLaCuidadoraNo() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        UsuarioEntity luis = usuario(8L, "Luis", "luis@test.com", "CUIDADOR");
        PerfilCuidadorEntity perfilLuis = perfil(luis);
        SolicitudEntity solicitud = solicitud(10L, ana, perfilLuis);
        solicitud.setFechaConsentimiento(LocalDateTime.of(2026, 12, 1, 9, 30));
        solicitud.setVersionConsentimiento("2026-12");
        when(perfilCuidadorRepository.findByUsuarioEmail("ana@test.com")).thenReturn(Optional.empty());
        when(perfilCuidadorRepository.findByUsuarioEmail("luis@test.com")).thenReturn(Optional.of(perfilLuis));
        when(solicitudRepository.findByParticipante("ana@test.com")).thenReturn(List.of(solicitud));
        when(solicitudRepository.findByParticipante("luis@test.com")).thenReturn(List.of(solicitud));
        when(fichajeRepository.findBySolicitudIdOrderByMomentoAsc(10L)).thenReturn(List.of());

        MisDatosDTO deAna = exportador.exportar(ana);
        MisDatosDTO deLuis = exportador.exportar(luis);

        assertThat(deAna.solicitudes().get(0).fechaConsentimiento(), is(equalTo(LocalDateTime.of(2026, 12, 1, 9, 30))));
        assertThat(deAna.solicitudes().get(0).versionConsentimiento(), is(equalTo("2026-12")));
        assertThat(deLuis.solicitudes().get(0).fechaConsentimiento(), is(nullValue()));
        assertThat(deLuis.solicitudes().get(0).versionConsentimiento(), is(nullValue()));
    }

    // Los datos del paciente son de la familia: la persona cuidadora no se los lleva en su descarga
    @Test
    void laCuidadoraNoRecibeLosDatosDelPacienteDeLaFamilia() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        UsuarioEntity luis = usuario(8L, "Luis", "luis@test.com", "CUIDADOR");
        PerfilCuidadorEntity perfilLuis = perfil(luis);
        SolicitudEntity solicitud = solicitud(10L, ana, perfilLuis);
        when(perfilCuidadorRepository.findByUsuarioEmail("luis@test.com")).thenReturn(Optional.of(perfilLuis));
        when(solicitudRepository.findByParticipante("luis@test.com")).thenReturn(List.of(solicitud));
        when(fichajeRepository.findBySolicitudIdOrderByMomentoAsc(10L)).thenReturn(List.of());

        MisDatosDTO datos = exportador.exportar(luis);

        MisDatosDTO.Solicitud s = datos.solicitudes().get(0);
        assertThat(s.rol(), is(equalTo("CUIDADOR")));
        assertThat(s.tipoCuidado(), is(equalTo("domicilio")));
        assertThat(s.nombrePaciente(), is(nullValue()));
        assertThat(s.edadPaciente(), is(nullValue()));
        assertThat(s.direccion(), is(nullValue()));
        assertThat(s.notas(), is(nullValue()));
        assertThat(s.necesidades(), is(nullValue()));
        assertThat(s.personas(), is(empty()));
    }

    @Test
    void elPerfilDeCuidadoraNoIncluyeLaFotoNiLaDireccionDelCalendario() {
        UsuarioEntity luis = usuario(8L, "Luis", "luis@test.com", "CUIDADOR");
        PerfilCuidadorEntity perfilLuis = perfil(luis);
        when(perfilCuidadorRepository.findByUsuarioEmail("luis@test.com")).thenReturn(Optional.of(perfilLuis));
        when(solicitudRepository.findByParticipante("luis@test.com")).thenReturn(List.of());
        when(verificacionRepository.findByCuidadorId(3L)).thenReturn(List.of());
        when(bloqueOcupadoRepository.findByCuidadorIdOrderByFechaAscHoraInicioAsc(3L)).thenReturn(List.of());
        SuscripcionCalendarioEntity suscripcion = new SuscripcionCalendarioEntity();
        suscripcion.setUrl("enc:v1:SECRETO-DEL-CALENDARIO");
        when(suscripcionCalendarioRepository.findByCuidadorId(3L)).thenReturn(Optional.of(suscripcion));

        MisDatosDTO datos = exportador.exportar(luis);

        MisDatosDTO.PerfilCuidador perfil = datos.perfilCuidador();
        assertThat(perfil.especialidad(), is(equalTo("Geriatría")));
        assertThat(perfil.ciudad(), is(equalTo("Oviedo")));
        assertThat(perfil.tieneFoto(), is(true));
        assertThat(perfil.calendarioExternoVinculado(), is(true));
        assertThat(datos.toString().contains("SECRETO-DEL-CALENDARIO"), is(false));
        assertThat(datos.toString().contains("base64"), is(false));
    }

    @Test
    void lasValoracionesDicenSiLasEscribioOLasRecibio() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        SolicitudEntity solicitud = solicitud(10L, ana, perfil(usuario(8L, "Luis", "luis@test.com", "CUIDADOR")));
        when(perfilCuidadorRepository.findByUsuarioEmail("ana@test.com")).thenReturn(Optional.empty());
        when(solicitudRepository.findByParticipante("ana@test.com")).thenReturn(List.of());
        when(valoracionRepository.findBySolicitudFamiliaEmail("ana@test.com")).thenReturn(List.of(
                ValoracionEntity.builder().solicitud(solicitud).puntuacion(5).comentario("Genial")
                        .fecha(LocalDate.of(2026, 12, 2)).build()));
        when(valoracionRepository.findBySolicitudCuidadorUsuarioEmail("ana@test.com")).thenReturn(List.of());

        MisDatosDTO datos = exportador.exportar(ana);

        assertThat(datos.valoraciones(), hasSize(1));
        assertThat(datos.valoraciones().get(0).rol(), is(equalTo("FAMILIA")));
        assertThat(datos.valoraciones().get(0).puntuacion(), is(equalTo(5)));
        assertThat(datos.valoraciones().get(0).solicitudId(), is(equalTo(10L)));
    }

    @Test
    void incluyePagosMensajesEscritosPorEllaYSugerencias() {
        UsuarioEntity ana = usuario(7L, "Ana", "ana@test.com", "FAMILIA");
        SolicitudEntity solicitud = solicitud(10L, ana, perfil(usuario(8L, "Luis", "luis@test.com", "CUIDADOR")));
        when(perfilCuidadorRepository.findByUsuarioEmail("ana@test.com")).thenReturn(Optional.empty());
        when(solicitudRepository.findByParticipante("ana@test.com")).thenReturn(List.of());
        when(pagoRepository.findByParticipante("ana@test.com")).thenReturn(List.of(PagoEntity.builder()
                .solicitud(solicitud).importe(new BigDecimal("72.00")).estado(EstadoPago.PENDIENTE)
                .fecha(LocalDate.of(2026, 12, 1)).build()));
        when(mensajeRepository.findByEmisorIdOrderByIdAsc(7L)).thenReturn(List.of(MensajeEntity.builder()
                .solicitud(solicitud).emisor(ana).texto("Hola, ¿a qué hora llegas?")
                .fecha(LocalDateTime.of(2026, 11, 30, 18, 0)).build()));
        when(sugerenciaRepository.findByUsuarioIdOrderByFechaAscIdAsc(7L)).thenReturn(List.of(
                SugerenciaEntity.builder().usuario(ana).texto("Añadir modo oscuro")
                        .fecha(LocalDateTime.of(2026, 11, 20, 10, 0)).build()));

        MisDatosDTO datos = exportador.exportar(ana);

        assertThat(datos.pagos().get(0).importe(), is(equalTo(new BigDecimal("72.00"))));
        assertThat(datos.pagos().get(0).estado(), is(equalTo("PENDIENTE")));
        assertThat(datos.mensajesEnviados().get(0).texto(), is(equalTo("Hola, ¿a qué hora llegas?")));
        assertThat(datos.mensajesEnviados().get(0).solicitudId(), is(equalTo(10L)));
        assertThat(datos.sugerencias().get(0).texto(), is(equalTo("Añadir modo oscuro")));
    }
}
