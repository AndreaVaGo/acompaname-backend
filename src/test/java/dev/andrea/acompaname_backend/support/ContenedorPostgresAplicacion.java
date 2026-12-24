package dev.andrea.acompaname_backend.support;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

// Base de los tests @SpringBootTest (la aplicación completa) que necesitan un PostgreSQL de verdad.
// Es un contenedor DISTINTO al de los tests de repositorio a propósito: al arrancar, la aplicación
// crea los roles FAMILIA, CUIDADOR y ADMIN, y los tests de repositorio crean los suyos propios.
// Si compartieran base de datos se encontrarían roles repetidos.
// Se arranca una sola vez y se comparte entre las clases que extienden de esta.
public abstract class ContenedorPostgresAplicacion {

    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            // PostgreSQL admite 100 conexiones por defecto y los tests cargan muchas aplicaciones distintas (cada una
            // con su grupo de conexiones): se sube el límite para que no se agoten. fsync=off acelera los tests.
            .withCommand("postgres", "-c", "max_connections=500", "-c", "fsync=off");

    static {
        POSTGRES.start();
    }
}
