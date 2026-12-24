package dev.andrea.acompaname_backend.user;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import dev.andrea.acompaname_backend.support.ContenedorPostgresRepositorios;

// ACOM-311: PostgreSQL distingue mayúsculas y MySQL no. Los correos se guardan siempre en minúsculas
// y se buscan en minúsculas, para que "Ana@Test.com" y "ana@test.com" sean la misma cuenta.
// Cada test se deshace al terminar (rollback).
@DataJpaTest
public class UsuarioEmailMinusculasIntegrationTest extends ContenedorPostgresRepositorios {

    @Autowired
    private UsuarioRepository repository;

    private UsuarioEntity guardar(String email) {
        return repository.saveAndFlush(UsuarioEntity.builder()
                .nombre("Ana")
                .email(email)
                .telefono("600111222")
                .password("cifrada")
                .build());
    }

    @Test
    void testElCorreoSeGuardaEnMinusculas() {
        UsuarioEntity guardado = guardar("Ana.Mayus@TEST.com");

        assertThat(guardado.getEmail(), is(equalTo("ana.mayus@test.com")));
    }

    @Test
    void testElCorreoSeGuardaSinEspaciosALosLados() {
        UsuarioEntity guardado = guardar("  espacios@test.com  ");

        assertThat(guardado.getEmail(), is(equalTo("espacios@test.com")));
    }

    @Test
    void testSeEncuentraConCualquierCombinacionDeMayusculas() {
        guardar("busqueda@test.com");

        assertThat(repository.findByEmail("busqueda@test.com").isPresent(), is(true));
        assertThat(repository.findByEmail("Busqueda@Test.com").isPresent(), is(true));
        assertThat(repository.findByEmail("BUSQUEDA@TEST.COM").isPresent(), is(true));
    }

    @Test
    void testSeEncuentraAunqueSeGuardaraConMayusculas() {
        guardar("Guardado.Con.Mayus@Test.com");

        assertThat(repository.findByEmail("guardado.con.mayus@test.com").isPresent(), is(true));
        assertThat(repository.findByEmail("GUARDADO.CON.MAYUS@TEST.COM").isPresent(), is(true));
    }

    @Test
    void testAlCambiarElCorreoTambienSeGuardaEnMinusculas() {
        UsuarioEntity usuario = guardar("cambio@test.com");

        usuario.setEmail("NUEVO.Correo@Test.com");
        repository.saveAndFlush(usuario);

        assertThat(usuario.getEmail(), is(equalTo("nuevo.correo@test.com")));
        assertThat(repository.findByEmail("Nuevo.Correo@Test.com").isPresent(), is(true));
    }

    @Test
    void testUnCorreoQueNoExisteNoSeEncuentra() {
        guardar("existe@test.com");

        assertThat(repository.findByEmail("OTRO@test.com").isPresent(), is(false));
    }
}
