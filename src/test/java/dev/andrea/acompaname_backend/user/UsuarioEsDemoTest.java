package dev.andrea.acompaname_backend.user;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.util.Set;

import org.junit.jupiter.api.Test;

// ACOM-309: una cuenta es normal salvo que se marque a propósito como cuenta de la demostración
public class UsuarioEsDemoTest {

    @Test
    void testUnaCuentaNuevaNoEsDemo() {
        UsuarioEntity usuario = new UsuarioEntity(null, "Ana", "ana@test.com", "600000000", "hash", Set.of());

        assertThat(usuario.isEsDemo(), is(false));
    }

    @Test
    void testElBuilderNoMarcaLaCuentaComoDemo() {
        UsuarioEntity usuario = UsuarioEntity.builder().nombre("Ana").email("ana@test.com").build();

        assertThat(usuario.isEsDemo(), is(false));
    }

    @Test
    void testSePuedeMarcarComoDemo() {
        UsuarioEntity usuario = UsuarioEntity.builder().nombre("Ana").email("ana@test.com").esDemo(true).build();

        assertThat(usuario.isEsDemo(), is(true));
    }

    @Test
    void testElConstructorAntiguoConTerminosTampocoLaMarca() {
        UsuarioEntity usuario = new UsuarioEntity(null, "Ana", "ana@test.com", "600000000", "hash", Set.of(), true,
                false, null, null, null, null);

        assertThat(usuario.isEsDemo(), is(false));
    }
}
