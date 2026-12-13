package dev.andrea.acompaname_backend.security;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.junit.jupiter.api.Test;

// Tests del bloqueo de cuenta, sin Spring: se crea con el máximo y los minutos que queramos
// y se le dice la hora en cada llamada, para probar el paso del tiempo sin esperar
public class BloqueoDeCuentaTest {

    private static final Instant INICIO = Instant.parse("2026-12-13T10:00:00Z");

    // Hace que ese correo falle varias veces seguidas
    private void fallar(BloqueoDeCuenta bloqueo, String email, int veces, Instant momento) {
        for (int i = 0; i < veces; i++) {
            bloqueo.registrarFallo(email, momento);
        }
    }

    @Test
    void testConMenosFallosQueElMaximoNoSeBloquea() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);

        fallar(bloqueo, "ana@test.com", 2, INICIO);

        assertDoesNotThrow(() -> bloqueo.comprobar("ana@test.com", INICIO));
    }

    @Test
    void testAlLlegarAlMaximoDeFallosSeBloquea() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);

        fallar(bloqueo, "ana@test.com", 3, INICIO);

        DemasiadasPeticionesException error = assertThrows(DemasiadasPeticionesException.class,
                () -> bloqueo.comprobar("ana@test.com", INICIO.plusSeconds(1)));
        assertThat(error.getMessage(), containsString("Demasiados intentos fallidos"));
        assertThat(error.getMessage(), containsString("15 minutos"));
    }

    @Test
    void testPasadoElTiempoDeBloqueoLaCuentaVuelveAFuncionar() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);
        fallar(bloqueo, "ana@test.com", 3, INICIO);

        // Justo antes de los 15 minutos sigue bloqueada
        assertThrows(DemasiadasPeticionesException.class,
                () -> bloqueo.comprobar("ana@test.com", INICIO.plusSeconds(14 * 60 + 59)));
        // A los 15 minutos ya no
        assertDoesNotThrow(() -> bloqueo.comprobar("ana@test.com", INICIO.plusSeconds(15 * 60)));
    }

    @Test
    void testTrasDesbloquearseEmpiezaDeCeroLaCuentaDeFallos() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);
        fallar(bloqueo, "ana@test.com", 3, INICIO);
        Instant despues = INICIO.plusSeconds(16 * 60);
        bloqueo.comprobar("ana@test.com", despues);

        // Dos fallos nuevos no bastan para bloquear otra vez (el máximo es 3)
        fallar(bloqueo, "ana@test.com", 2, despues);

        assertDoesNotThrow(() -> bloqueo.comprobar("ana@test.com", despues));
    }

    @Test
    void testUnaContrasenaCorrectaOlvidaLosFallosAnteriores() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);
        fallar(bloqueo, "ana@test.com", 2, INICIO);

        bloqueo.reiniciar("ana@test.com");
        fallar(bloqueo, "ana@test.com", 2, INICIO);

        // Si no se hubiera reiniciado, el tercer fallo habría bloqueado la cuenta
        assertDoesNotThrow(() -> bloqueo.comprobar("ana@test.com", INICIO));
    }

    @Test
    void testLosFallosAntiguosYaNoCuentan() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);
        fallar(bloqueo, "ana@test.com", 2, INICIO);

        // Veinte minutos después, un nuevo fallo es el primero de la cuenta, no el tercero
        bloqueo.registrarFallo("ana@test.com", INICIO.plusSeconds(20 * 60));

        assertDoesNotThrow(() -> bloqueo.comprobar("ana@test.com", INICIO.plusSeconds(20 * 60)));
    }

    @Test
    void testCadaCuentaTieneSuPropiaCuenta() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);

        fallar(bloqueo, "ana@test.com", 3, INICIO);

        assertDoesNotThrow(() -> bloqueo.comprobar("pepe@test.com", INICIO));
    }

    @Test
    void testElCorreoSeCuentaSinDistinguirMayusculasNiEspacios() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);

        bloqueo.registrarFallo("ana@test.com", INICIO);
        bloqueo.registrarFallo("ANA@test.com", INICIO);
        bloqueo.registrarFallo("  ana@test.com ", INICIO);

        assertThrows(DemasiadasPeticionesException.class,
                () -> bloqueo.comprobar("Ana@Test.com", INICIO));
    }

    @Test
    void testUnCorreoInventadoSeBloqueaIgualQueUnoReal() {
        // El bloqueo no mira la base de datos, así que no revela qué correos existen
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);

        fallar(bloqueo, "no-existe@test.com", 3, INICIO);

        DemasiadasPeticionesException error = assertThrows(DemasiadasPeticionesException.class,
                () -> bloqueo.comprobar("no-existe@test.com", INICIO));
        assertThat(error.getMessage(), containsString("Demasiados intentos fallidos"));
    }

    @Test
    void testConUnMaximoDeCeroQuedaDesactivado() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(0, 15);

        fallar(bloqueo, "ana@test.com", 50, INICIO);

        assertDoesNotThrow(() -> bloqueo.comprobar("ana@test.com", INICIO));
        assertThat(bloqueo.numeroDeCorreos(), equalTo(0));
    }

    @Test
    void testSeBorranLosCorreosCuyosFallosYaHanCaducado() {
        BloqueoDeCuenta bloqueo = new BloqueoDeCuenta(3, 15);
        bloqueo.registrarFallo("ana@test.com", INICIO);
        bloqueo.registrarFallo("pepe@test.com", INICIO);
        assertThat(bloqueo.numeroDeCorreos(), equalTo(2));

        // Mucho más tarde, otra persona falla y la limpieza borra los correos antiguos
        bloqueo.registrarFallo("luis@test.com", INICIO.plusSeconds(60 * 60));

        assertThat(bloqueo.numeroDeCorreos(), equalTo(1));
    }
}
