package dev.andrea.acompaname_backend.support;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

// Base de los tests @DataJpaTest que necesitan un PostgreSQL de verdad.
// Antes cada clase arrancaba su propio contenedor (unos 15 segundos cada una).
// Ahora el contenedor se arranca UNA sola vez y lo comparten todas las clases que extienden de esta.
// No se para a mano: Testcontainers lo apaga solo cuando acaba la ejecución de los tests.
// Estos tests dejan la base limpia porque cada test se deshace al terminar (rollback).
public abstract class ContenedorPostgresRepositorios {

    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            // PostgreSQL admite 100 conexiones por defecto y los tests cargan muchas aplicaciones distintas (cada una
            // con su grupo de conexiones): se sube el límite para que no se agoten. fsync=off acelera los tests.
            .withCommand("postgres", "-c", "max_connections=500", "-c", "fsync=off");

    static {
        POSTGRES.start();
    }
}
