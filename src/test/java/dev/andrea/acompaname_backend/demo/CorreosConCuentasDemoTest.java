package dev.andrea.acompaname_backend.demo;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.chat.AvisosDeChat;
import dev.andrea.acompaname_backend.mail.ServicioDeCorreo;
import dev.andrea.acompaname_backend.payment.AvisosDePago;
import dev.andrea.acompaname_backend.payment.EstadoPago;
import dev.andrea.acompaname_backend.payment.PagoEntity;
import dev.andrea.acompaname_backend.servicerequest.AvisosDeSolicitud;
import dev.andrea.acompaname_backend.servicerequest.EstadoSolicitud;
import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.user.UsuarioEntity;

// Ningún aviso por correo sale de una cuenta demo ni llega a ella (ACOM-314)
@ExtendWith(MockitoExtension.class)
public class CorreosConCuentasDemoTest {

    private static final String URL_FRONT = "http://localhost:5173";

    @Mock
    private ServicioDeCorreo correo;

    private SolicitudEntity solicitud(boolean familiaDemo, boolean cuidadorDemo) {
        UsuarioEntity ana = UsuarioEntity.builder().id(1L).nombre("Ana").email("ana@test.com")
                .esDemo(familiaDemo).build();
        UsuarioEntity pepe = UsuarioEntity.builder().id(2L).nombre("Pepe").email("pepe@test.com")
                .esDemo(cuidadorDemo).build();
        PerfilCuidadorEntity perfilPepe = new PerfilCuidadorEntity();
        perfilPepe.setId(1L);
        perfilPepe.setUsuario(pepe);
        return SolicitudEntity.builder()
                .id(10L)
                .tipoCuidado("Acompañamiento")
                .fechaCuidado(LocalDate.of(2026, 12, 15))
                .estado(EstadoSolicitud.PENDIENTE)
                .familia(ana)
                .cuidador(perfilPepe)
                .build();
    }

    private PagoEntity pago(SolicitudEntity solicitud) {
        return PagoEntity.builder().id(5L).importe(new BigDecimal("58.00")).estado(EstadoPago.COMPLETADO)
                .fecha(LocalDate.of(2026, 12, 16)).solicitud(solicitud).build();
    }

    // ---------- solicitudes ----------

    @Test
    void testSolicitudNuevaConCuentaDemoNoMandaCorreo() {
        AvisosDeSolicitud avisos = new AvisosDeSolicitud(correo, URL_FRONT);

        avisos.avisarSolicitudNueva(solicitud(true, true));
        avisos.avisarSolicitudNueva(solicitud(true, false));
        avisos.avisarSolicitudNueva(solicitud(false, true));

        verifyNoInteractions(correo);
    }

    @Test
    void testSolicitudAceptadaRechazadaYCompletadaConCuentaDemoNoMandanCorreo() {
        AvisosDeSolicitud avisos = new AvisosDeSolicitud(correo, URL_FRONT);
        SolicitudEntity deDemo = solicitud(true, true);

        avisos.avisarSolicitudAceptada(deDemo);
        avisos.avisarSolicitudRechazada(deDemo);
        avisos.avisarServicioCompletado(deDemo, new BigDecimal("58.00"));

        verifyNoInteractions(correo);
    }

    @Test
    void testSolicitudNuevaEntreCuentasRealesSiMandaCorreo() {
        AvisosDeSolicitud avisos = new AvisosDeSolicitud(correo, URL_FRONT);

        avisos.avisarSolicitudNueva(solicitud(false, false));

        verify(correo).enviar(anyString(), anyString(), anyString());
    }

    // ---------- chat ----------

    @Test
    void testMensajeNuevoConCuentaDemoNoMandaCorreo() {
        AvisosDeChat avisos = new AvisosDeChat(correo, URL_FRONT);
        SolicitudEntity deDemo = solicitud(true, true);

        avisos.avisarMensajeNuevo(deDemo, deDemo.getFamilia());

        verifyNoInteractions(correo);
    }

    @Test
    void testMensajeNuevoEntreCuentasRealesSiMandaCorreo() {
        AvisosDeChat avisos = new AvisosDeChat(correo, URL_FRONT);
        SolicitudEntity real = solicitud(false, false);

        avisos.avisarMensajeNuevo(real, real.getFamilia());

        verify(correo).enviar(anyString(), anyString(), anyString());
    }

    // ---------- pagos ----------

    @Test
    void testPagoRecibidoConCuentaDemoNoMandaCorreo() {
        AvisosDePago avisos = new AvisosDePago(correo, URL_FRONT);

        avisos.avisarPagoRecibido(pago(solicitud(true, true)));

        verifyNoInteractions(correo);
    }

    @Test
    void testPagoRecibidoEntreCuentasRealesSiMandaCorreo() {
        AvisosDePago avisos = new AvisosDePago(correo, URL_FRONT);

        avisos.avisarPagoRecibido(pago(solicitud(false, false)));

        verify(correo).enviar(anyString(), anyString(), anyString());
    }
}
