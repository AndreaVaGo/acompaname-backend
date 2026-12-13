package dev.andrea.acompaname_backend.security;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Cuenta los fallos de contraseña de cada correo y, si llegan al máximo, bloquea el acceso
// unos minutos. Se suma al límite por dirección IP (LimitadorDePeticiones): ese no frena a
// quien ataca una sola cuenta desde muchas direcciones distintas.
//
// - Cuenta por correo (sin distinguir mayúsculas), exista o no en la base de datos, así que
//   el aviso es el mismo para un correo real y para uno inventado y no se revela cuál existe.
// - El bloqueo es temporal: pasado el tiempo, la cuenta vuelve a funcionar sola.
// - Se configura en application.properties (login.*). Con un máximo de 0 queda desactivado.
@Component
public class BloqueoDeCuenta {

    private final int maximoDeFallos;
    private final long minutosDeBloqueo;

    // Para cada correo, cuándo fueron sus últimos fallos de contraseña
    private final Map<String, List<Instant>> fallos = new HashMap<>();

    // Para cada correo bloqueado, hasta cuándo dura el bloqueo
    private final Map<String, Instant> bloqueos = new HashMap<>();

    // Cuándo se borraron por última vez los correos que ya no tienen fallos recientes
    // (empieza en el pasado lejano para que la primera comprobación haga la limpieza)
    private Instant ultimaLimpieza = Instant.MIN;

    public BloqueoDeCuenta(@Value("${login.max-failed-attempts}") int maximoDeFallos,
            @Value("${login.lockout-minutes}") long minutosDeBloqueo) {
        this.maximoDeFallos = maximoDeFallos;
        this.minutosDeBloqueo = minutosDeBloqueo;
    }

    // Se llama antes de comprobar la contraseña: si ese correo está bloqueado, lanza el error
    public void comprobar(String email) {
        comprobar(email, Instant.now());
    }

    // Se llama cuando la contraseña es incorrecta: suma un fallo y bloquea si llega al máximo
    public void registrarFallo(String email) {
        registrarFallo(email, Instant.now());
    }

    // Se llama cuando la contraseña es correcta: se olvidan los fallos de ese correo
    public synchronized void reiniciar(String email) {
        String clave = normalizar(email);
        fallos.remove(clave);
        bloqueos.remove(clave);
    }

    // Las versiones con "ahora" existen para poder probar el paso del tiempo en los tests
    synchronized void comprobar(String email, Instant ahora) {
        if (desactivado()) {
            return;
        }
        limpiar(ahora);

        String clave = normalizar(email);
        Instant hasta = bloqueos.get(clave);
        if (hasta == null) {
            return;
        }
        if (ahora.isBefore(hasta)) {
            throw new DemasiadasPeticionesException("Demasiados intentos fallidos con esta cuenta. Espera "
                    + minutosDeBloqueo + " minutos y vuelve a intentarlo.");
        }
        // El bloqueo ya ha terminado: se empieza de cero
        bloqueos.remove(clave);
        fallos.remove(clave);
    }

    synchronized void registrarFallo(String email, Instant ahora) {
        if (desactivado()) {
            return;
        }
        limpiar(ahora);

        String clave = normalizar(email);
        Instant limite = ahora.minusSeconds(minutosDeBloqueo * 60);

        // Solo cuentan los fallos recientes: los antiguos ya no
        List<Instant> recientes = new ArrayList<>();
        List<Instant> anteriores = fallos.get(clave);
        if (anteriores != null) {
            for (Instant momento : anteriores) {
                if (momento.isAfter(limite)) {
                    recientes.add(momento);
                }
            }
        }
        recientes.add(ahora);

        if (recientes.size() >= maximoDeFallos) {
            bloqueos.put(clave, ahora.plusSeconds(minutosDeBloqueo * 60));
            fallos.remove(clave);
        } else {
            fallos.put(clave, recientes);
        }
    }

    private boolean desactivado() {
        return maximoDeFallos <= 0 || minutosDeBloqueo <= 0;
    }

    // El correo se guarda sin espacios y en minúsculas: "Ana@x.com" y "ana@x.com " son la misma cuenta
    private String normalizar(String email) {
        if (email == null) {
            return "";
        }
        return email.trim().toLowerCase();
    }

    // Borra los correos cuyos fallos y bloqueos ya han caducado, para que los mapas no crezcan
    // sin límite. Se hace como mucho una vez por periodo de bloqueo, no en cada intento
    private void limpiar(Instant ahora) {
        Instant limite = ahora.minusSeconds(minutosDeBloqueo * 60);
        if (ultimaLimpieza.isAfter(limite)) {
            return;
        }
        bloqueos.values().removeIf(hasta -> !ahora.isBefore(hasta));
        fallos.values().removeIf(lista -> lista.stream().noneMatch(momento -> momento.isAfter(limite)));
        ultimaLimpieza = ahora;
    }

    // Cuántos correos hay guardados ahora mismo (para los tests)
    synchronized int numeroDeCorreos() {
        return fallos.size() + bloqueos.size();
    }
}
