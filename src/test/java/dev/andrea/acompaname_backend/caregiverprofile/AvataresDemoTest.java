package dev.andrea.acompaname_backend.caregiverprofile;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;

import org.junit.jupiter.api.Test;

// ACOM-303: las fotos de ejemplo de la demo tienen que valer para el back,
// es decir, pasar el mismo validador que cualquier foto que suba una persona cuidadora
class AvataresDemoTest {

    private static final int MAXIMO_DE_BYTES = 300000;
    private static final int NUMERO_DE_AVATARES = 6;

    private final FotoValidador validador = new FotoValidador(MAXIMO_DE_BYTES);

    private byte[] leerAvatar(int numero) throws IOException {
        String ruta = String.format("/demo/avatares/avatar-%02d.png", numero);
        try (InputStream entrada = getClass().getResourceAsStream(ruta)) {
            assertTrue(entrada != null, "No existe " + ruta);
            return entrada.readAllBytes();
        }
    }

    @Test
    void existenLosSeisAvatares() throws IOException {
        for (int i = 1; i <= NUMERO_DE_AVATARES; i++) {
            assertTrue(leerAvatar(i).length > 0);
        }
    }

    @Test
    void todosLosAvataresPasanElValidadorDeFotos() throws IOException {
        for (int i = 1; i <= NUMERO_DE_AVATARES; i++) {
            String foto = "data:image/png;base64," + Base64.getEncoder().encodeToString(leerAvatar(i));
            final int numero = i;
            assertDoesNotThrow(() -> validador.comprobar(foto), "avatar-0" + numero);
        }
    }

    @Test
    void ningunAvatarSuperaLaMitadDelMaximoPermitido() throws IOException {
        for (int i = 1; i <= NUMERO_DE_AVATARES; i++) {
            assertTrue(leerAvatar(i).length < MAXIMO_DE_BYTES / 2, "avatar-0" + i + " pesa demasiado");
        }
    }

    @Test
    void losAvataresSonTodosDistintos() throws IOException {
        long distintos = java.util.stream.IntStream.rangeClosed(1, NUMERO_DE_AVATARES)
                .mapToObj(i -> {
                    try {
                        return Base64.getEncoder().encodeToString(leerAvatar(i));
                    } catch (IOException error) {
                        throw new IllegalStateException(error);
                    }
                })
                .distinct()
                .count();

        assertEquals(NUMERO_DE_AVATARES, distintos);
    }
}
