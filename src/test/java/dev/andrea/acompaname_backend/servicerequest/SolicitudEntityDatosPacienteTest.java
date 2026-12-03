package dev.andrea.acompaname_backend.servicerequest;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

// Borrar los datos de la persona cuidada de una solicitud (ACOM-275)
public class SolicitudEntityDatosPacienteTest {

    private SolicitudEntity solicitudConDatos() {
        List<PersonaCuidada> personas = new ArrayList<>();
        personas.add(new PersonaCuidada("Antonio Serrano", 81));
        personas.add(new PersonaCuidada("Rosa Serrano", 79));
        return SolicitudEntity.builder()
                .tipoCuidado("domicilio")
                .estado(EstadoSolicitud.ACEPTADA)
                .fechaCuidado(LocalDate.of(2026, 11, 20))
                .nombrePaciente("Antonio Serrano")
                .edadPaciente(81)
                .direccion("Calle Uría 10, Oviedo")
                .notas("Tiene miedo a los perros")
                .necesidades("movilidad")
                .personas(personas)
                .build();
    }

    @Test
    void vaciarDatosDelPacienteBorraNombreDireccionNotasYNecesidades() {
        SolicitudEntity solicitud = solicitudConDatos();

        solicitud.vaciarDatosDelPaciente();

        assertThat(solicitud.getNombrePaciente(), is(equalTo(SolicitudEntity.NOMBRE_ANONIMO)));
        assertThat(solicitud.getDireccion(), is(nullValue()));
        assertThat(solicitud.getNotas(), is(nullValue()));
        assertThat(solicitud.getNecesidades(), is(nullValue()));
    }

    @Test
    void vaciarDatosDelPacienteCambiaElNombreDeTodasLasPersonas() {
        SolicitudEntity solicitud = solicitudConDatos();

        solicitud.vaciarDatosDelPaciente();

        assertThat(solicitud.getPersonas().get(0).getNombre(), is(equalTo("Persona cuidada")));
        assertThat(solicitud.getPersonas().get(1).getNombre(), is(equalTo("Persona cuidada")));
        // La edad se queda
        assertThat(solicitud.getPersonas().get(1).getEdad(), is(equalTo(79)));
    }

    @Test
    void vaciarDatosDelPacienteConservaLoQueNecesitaElHistorial() {
        SolicitudEntity solicitud = solicitudConDatos();

        solicitud.vaciarDatosDelPaciente();

        assertThat(solicitud.getTipoCuidado(), is(equalTo("domicilio")));
        assertThat(solicitud.getEstado(), is(equalTo(EstadoSolicitud.ACEPTADA)));
        assertThat(solicitud.getFechaCuidado(), is(equalTo(LocalDate.of(2026, 11, 20))));
        assertThat(solicitud.getEdadPaciente(), is(equalTo(81)));
    }

    @Test
    void vaciarDatosDelPacienteFuncionaEnUnaSolicitudAntiguaSinPersonas() {
        SolicitudEntity solicitud = SolicitudEntity.builder().nombrePaciente("Manuel").build();
        solicitud.setPersonas(null);

        solicitud.vaciarDatosDelPaciente();

        assertThat(solicitud.getNombrePaciente(), is(equalTo("Persona cuidada")));
    }
}
