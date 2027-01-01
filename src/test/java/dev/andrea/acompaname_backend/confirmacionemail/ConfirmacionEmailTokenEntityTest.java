package dev.andrea.acompaname_backend.confirmacionemail;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

public class ConfirmacionEmailTokenEntityTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2027, 1, 10, 12, 0);

    @Test
    void unTokenConLaHoraYaPasadaEstaCaducado() {
        ConfirmacionEmailTokenEntity token = ConfirmacionEmailTokenEntity.builder()
                .expiraEn(AHORA.minusMinutes(1)).build();

        assertThat(token.estaCaducado(AHORA), is(true));
    }

    @Test
    void unTokenConLaHoraPorLlegarNoEstaCaducado() {
        ConfirmacionEmailTokenEntity token = ConfirmacionEmailTokenEntity.builder()
                .expiraEn(AHORA.plusMinutes(1)).build();

        assertThat(token.estaCaducado(AHORA), is(false));
    }
}
