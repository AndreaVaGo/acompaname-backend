package dev.andrea.acompaname_backend.admin;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.andrea.acompaname_backend.admin.dtos.AdminSolicitudDTOResponse;

// El equipo administrador no ve datos de la persona cuidada (ACOM-277)
public class AdminSolicitudDTOResponseTest {

    private List<String> campos() {
        List<String> nombres = new ArrayList<>();
        for (RecordComponent componente : AdminSolicitudDTOResponse.class.getRecordComponents()) {
            nombres.add(componente.getName());
        }
        return nombres;
    }

    @Test
    void noIncluyeNingunDatoDeLaPersonaCuidada() {
        List<String> campos = campos();

        assertThat(campos, not(hasItem("nombrePaciente")));
        assertThat(campos, not(hasItem("direccion")));
        assertThat(campos, not(hasItem("notas")));
        assertThat(campos, not(hasItem("necesidades")));
        assertThat(campos, not(hasItem("personas")));
    }

    @Test
    void siguenEstandoLosDatosQueNecesitaElPanel() {
        assertThat(campos(), hasItems("id", "tipoCuidado", "fechaCuidado", "estado", "nombreFamilia",
                "nombreCuidador"));
    }
}
