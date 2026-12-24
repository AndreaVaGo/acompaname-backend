package dev.andrea.acompaname_backend.demo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;
import jakarta.persistence.EntityManager;

// Reinicio NOCTURNO de la demostración (ACOM-309, parte 3).
// Las cuentas demo las comparte todo el que visita la web, así que cada noche se borra lo que hayan dejado los
// visitantes (solicitudes, mensajes, valoraciones, fichajes, sugerencias, bloques ocupados...) y se vuelven a crear
// las solicitudes y valoraciones de ejemplo. Las cuentas y los perfiles se conservan tal cual (sus acciones de cambio
// están bloqueadas), así que las sesiones abiertas siguen valiendo.
//
// Solo se borra lo que está ligado a una cuenta marcada con esDemo: nunca se toca a una persona real.
// Efecto a tener en cuenta: si una persona real hubiese enviado una solicitud a una persona cuidadora de la demo
// (o al revés), esa solicitud también se borra, porque una de las dos partes es de mentira.
// Solo existe si la demo está activa (DEMO_ACTIVO=true).
@Component
@ConditionalOnProperty(name = "demo.activo", havingValue = "true")
public class ReinicioDeLaDemo {

    private static final Logger log = LoggerFactory.getLogger(ReinicioDeLaDemo.class);

    private static final String USUARIOS_DEMO = "SELECT u.id FROM usuarios u WHERE u.es_demo = true";
    private static final String PERFILES_DEMO = "SELECT p.id FROM perfilcuidadores p "
            + "JOIN usuarios u ON u.id = p.usuario_id WHERE u.es_demo = true";
    // Las solicitudes en las que participa una cuenta demo (como familia o como persona cuidadora)
    private static final String CONDICION_SOLICITUDES = "familia_id IN (" + USUARIOS_DEMO + ") "
            + "OR cuidador_id IN (" + PERFILES_DEMO + ")";
    private static final String SOLICITUDES_DEMO = "SELECT id FROM solicitudes WHERE " + CONDICION_SOLICITUDES;

    private final EntityManager entityManager;
    private final UsuarioRepository usuarioRepository;
    private final PerfilCuidadorRepository perfilRepository;
    private final DemoInitializer inicializador;

    public ReinicioDeLaDemo(EntityManager entityManager, UsuarioRepository usuarioRepository,
            PerfilCuidadorRepository perfilRepository, DemoInitializer inicializador) {
        this.entityManager = entityManager;
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.inicializador = inicializador;
    }

    // Por defecto, cada noche a las 04:00. Se puede cambiar con la variable DEMO_REINICIO_CRON.
    // @Scheduled y @Transactional van en el mismo método para que todo el reinicio sea una sola transacción:
    // si algo falla, no se borra nada a medias.
    @Scheduled(cron = "${demo.reinicio-cron:0 0 4 * * *}")
    @Transactional
    public void reiniciar() {
        Optional<UsuarioEntity> familia = usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA);
        List<PerfilCuidadorEntity> perfiles = new ArrayList<>();
        for (int numero = 1; numero <= DemoInitializer.NUMERO_DE_PERSONAS_CUIDADORAS; numero++) {
            perfilRepository.findByUsuarioEmail("cuidador" + numero + DemoInitializer.DOMINIO_EMAIL)
                    .ifPresent(perfiles::add);
        }
        // Si faltan cuentas de la demo no se borra nada: se vuelven a crear completas al arrancar la aplicación
        if (familia.isEmpty() || perfiles.size() != DemoInitializer.NUMERO_DE_PERSONAS_CUIDADORAS) {
            log.warn("Reinicio de la demostración: faltan cuentas demo, no se hace nada");
            return;
        }

        entityManager.flush();
        borrar("DELETE FROM fichajes WHERE solicitud_id IN (" + SOLICITUDES_DEMO + ")");
        borrar("DELETE FROM mensajes WHERE solicitud_id IN (" + SOLICITUDES_DEMO + ")");
        borrar("DELETE FROM pagos WHERE solicitud_id IN (" + SOLICITUDES_DEMO + ")");
        borrar("DELETE FROM valoraciones WHERE solicitud_id IN (" + SOLICITUDES_DEMO + ")");
        borrar("DELETE FROM solicitud_personas WHERE solicitud_id IN (" + SOLICITUDES_DEMO + ")");
        borrar("DELETE FROM solicitudes WHERE " + CONDICION_SOLICITUDES);
        borrar("DELETE FROM bloques_ocupados WHERE cuidador_id IN (" + PERFILES_DEMO + ")");
        borrar("DELETE FROM suscripciones_calendario WHERE cuidador_id IN (" + PERFILES_DEMO + ")");
        borrar("DELETE FROM sugerencias WHERE usuario_id IN (" + USUARIOS_DEMO + ")");
        borrar("DELETE FROM codigos_login WHERE usuario_id IN (" + USUARIOS_DEMO + ")");
        borrar("DELETE FROM tokens_recuperacion_password WHERE usuario_id IN (" + USUARIOS_DEMO + ")");
        // Los borrados anteriores no pasan por JPA: se vacía su memoria para volver a leer los datos de la base
        entityManager.clear();

        UsuarioEntity familiaActual = usuarioRepository.findByEmail(DemoInitializer.EMAIL_FAMILIA).orElseThrow();
        List<PerfilCuidadorEntity> perfilesActuales = new ArrayList<>();
        for (int numero = 1; numero <= DemoInitializer.NUMERO_DE_PERSONAS_CUIDADORAS; numero++) {
            perfilesActuales.add(perfilRepository
                    .findByUsuarioEmail("cuidador" + numero + DemoInitializer.DOMINIO_EMAIL).orElseThrow());
        }
        inicializador.crearSolicitudesYValoraciones(familiaActual, perfilesActuales);
        log.info("Reinicio de la demostración: datos de ejemplo restablecidos");
    }

    private void borrar(String consulta) {
        entityManager.createNativeQuery(consulta).executeUpdate();
    }
}
