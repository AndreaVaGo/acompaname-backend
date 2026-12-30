package dev.andrea.acompaname_backend.demo;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.Test;

import dev.andrea.acompaname_backend.user.UsuarioEntity;

// Reglas de separación entre cuentas reales y de demostración (ACOM-314)
public class SeparacionDemoTest {

    private UsuarioEntity real() {
        return UsuarioEntity.builder().id(1L).nombre("Ana").email("ana@test.com").build();
    }

    private UsuarioEntity demo() {
        return UsuarioEntity.builder().id(2L).nombre("Demo").email("demo@test.com").esDemo(true).build();
    }

    @Test
    void testUnaRealYUnaDemoSonDeMundosDistintos() {
        assertThat(SeparacionDemo.sonDeMundosDistintos(real(), demo()), is(true));
        assertThat(SeparacionDemo.sonDeMundosDistintos(demo(), real()), is(true));
    }

    @Test
    void testDosRealesOdosDemoSonDelMismoMundo() {
        assertThat(SeparacionDemo.sonDeMundosDistintos(real(), real()), is(false));
        assertThat(SeparacionDemo.sonDeMundosDistintos(demo(), demo()), is(false));
    }

    @Test
    void testAlgunaEsDemoSoloSiAlMenosUnaLoEs() {
        assertThat(SeparacionDemo.algunaEsDemo(real(), real()), is(false));
        assertThat(SeparacionDemo.algunaEsDemo(real(), demo()), is(true));
        assertThat(SeparacionDemo.algunaEsDemo(demo(), demo()), is(true));
    }
}
