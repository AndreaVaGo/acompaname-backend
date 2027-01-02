package dev.andrea.acompaname_backend.security;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

// ACOM-307: cada entorno tiene su archivo de configuración.
// Lo común no lleva claves de desarrollo, y producción no lleva valores por defecto para lo delicado.
public class PerfilesConfiguracionTest {

    private Properties cargar(String fichero) throws IOException {
        Properties propiedades = new Properties();
        try (InputStream entrada = new ClassPathResource(fichero).getInputStream()) {
            propiedades.load(entrada);
        }
        return propiedades;
    }

    @Test
    void testSiNoSeIndicaPerfilSeUsaDev() throws IOException {
        Properties comun = cargar("application.properties");

        assertThat(comun.getProperty("spring.profiles.default"), is(equalTo("dev")));
    }

    @Test
    void testLaConfiguracionComunNoLlevaClavesDeDesarrollo() throws IOException {
        Properties comun = cargar("application.properties");

        for (String nombre : comun.stringPropertyNames()) {
            String valor = comun.getProperty(nombre);
            assertThat(nombre, valor.contains("acompaname_pass"), is(false));
            assertThat(nombre, valor.contains("clave-solo-para-desarrollo"), is(false));
            assertThat(nombre, valor.contains("clave-calendario-solo-para-desarrollo"), is(false));
        }
    }

    @Test
    void testLaConfiguracionComunNoDefineLoQueCadaPerfilDebeDefinir() throws IOException {
        Properties comun = cargar("application.properties");

        assertThat(comun.getProperty("jwt.secret"), is(nullValue()));
        assertThat(comun.getProperty("spring.datasource.url"), is(nullValue()));
        assertThat(comun.getProperty("spring.datasource.password"), is(nullValue()));
        assertThat(comun.getProperty("cors.allowed-origins"), is(nullValue()));
        assertThat(comun.getProperty("calendario.clave"), is(nullValue()));
    }

    @Test
    void testDevTieneLosValoresPorDefectoParaArrancarEnLocal() throws IOException {
        Properties dev = cargar("application-dev.properties");

        assertThat(dev.getProperty("jwt.secret"), is(not(nullValue())));
        assertThat(dev.getProperty("spring.datasource.url"), is(not(nullValue())));
        assertThat(dev.getProperty("cors.allowed-origins"), is(equalTo("${CORS_ORIGINS:http://localhost:5173}")));
        assertThat(dev.getProperty("spring.jpa.hibernate.ddl-auto"), is(equalTo("${JPA_DDL_AUTO:update}")));
    }

    @Test
    void testDevNoEnviaCorreosNiPideCaptchaPorDefecto() throws IOException {
        Properties dev = cargar("application-dev.properties");

        assertThat(dev.getProperty("mail.enabled"), is(equalTo("${MAIL_ENABLED:false}")));
        assertThat(dev.getProperty("captcha.enabled"), is(equalTo("${CAPTCHA_ENABLED:false}")));
    }

    @Test
    void testProduccionNoTieneDireccionNiOrigenesPorDefecto() throws IOException {
        Properties prod = cargar("application-prod.properties");

        assertThat(prod.getProperty("spring.datasource.url"),
                is(equalTo("jdbc:postgresql://${DB_HOST}:${DB_PORT:5432}/${DB_NAME:xuntinos_db}${DB_PARAMS:}")));
        assertThat(prod.getProperty("cors.allowed-origins"), is(equalTo("${CORS_ORIGINS}")));
    }

    // ---- Demostración pública (ACOM-309) ----

    @Test
    void testLaDemostracionEstaApagadaPorDefecto() throws IOException {
        Properties comun = cargar("application.properties");

        assertThat(comun.getProperty("demo.activo"), is(equalTo("${DEMO_ACTIVO:false}")));
    }

    @Test
    void testLaContrasenaDeLaDemostracionNoTieneValorPorDefecto() throws IOException {
        Properties comun = cargar("application.properties");

        // Vacía por defecto: con la demostración activa y sin contraseña, la aplicación no arranca
        assertThat(comun.getProperty("demo.password"), is(equalTo("${DEMO_PASSWORD:}")));
    }

    @Test
    void testProduccionNoCambiaElPerfilPorDefecto() throws IOException {
        Properties prod = cargar("application-prod.properties");

        assertThat(prod.getProperty("spring.profiles.default"), is(nullValue()));
    }

    @Test
    void testProduccionLeeElPuertoDeLaVariablePortYPorDefectoUsa8080() throws IOException {
        Properties prod = cargar("application-prod.properties");

        assertThat(prod.getProperty("server.port"), is(equalTo("${PORT:8080}")));
    }
}
