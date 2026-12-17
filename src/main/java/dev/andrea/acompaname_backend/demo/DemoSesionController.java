package dev.andrea.acompaname_backend.demo;

import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.andrea.acompaname_backend.auth.AuthDTOResponse;
import dev.andrea.acompaname_backend.security.JwtService;
import dev.andrea.acompaname_backend.security.LimitadorDePeticiones;
import dev.andrea.acompaname_backend.user.UsuarioEntity;
import dev.andrea.acompaname_backend.user.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

// Entrar a la demostración con un solo clic (ACOM-309, parte 4).
// El front pide una sesión "como familia" o "como persona cuidadora" y recibe lo mismo que en un login normal
// (id, correo, rol y token), pero sin que la contraseña de la demo salga nunca del servidor: ni se envía ni se
// muestra en la web.
//
// Solo existe si la demo está activa (DEMO_ACTIVO=true); si no, la ruta no existe.
// Solo entrega sesión de cuentas marcadas con esDemo: nunca puede dar acceso a una persona real.
// Como cualquier otro endpoint público, tiene límite de peticiones por dirección IP.
@RestController
@RequestMapping(path = "${api-endpoint}/demo")
@ConditionalOnProperty(name = "demo.activo", havingValue = "true")
public class DemoSesionController {

    // La persona cuidadora que se enseña: la 2.ª tiene una solicitud aceptada y otra completada con valoración
    public static final String EMAIL_CUIDADOR = "cuidador2" + DemoInitializer.DOMINIO_EMAIL;

    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;
    private final LimitadorDePeticiones limitador;

    public DemoSesionController(UsuarioRepository usuarioRepository, JwtService jwtService,
            LimitadorDePeticiones limitador) {
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
        this.limitador = limitador;
    }

    @PostMapping("/sesion")
    public ResponseEntity<AuthDTOResponse> iniciarSesion(@Valid @RequestBody DemoSesionDTORequest request,
            HttpServletRequest peticion) {
        limitador.comprobar("demo:" + peticion.getRemoteAddr());

        String email = request.tipo() == TipoCuentaDemo.FAMILIA ? DemoInitializer.EMAIL_FAMILIA : EMAIL_CUIDADOR;

        // Doble seguro: aunque el correo fuese de otra persona, sin la marca esDemo (o si está bloqueada) no se da sesión
        Optional<UsuarioEntity> cuenta = usuarioRepository.findByEmail(email)
                .filter(UsuarioEntity::isEsDemo)
                .filter(UsuarioEntity::isActivo);
        if (cuenta.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        UsuarioEntity usuario = cuenta.get();
        String rol = usuario.getRoles().iterator().next().getName();
        String token = jwtService.crearToken(usuario);
        return ResponseEntity.ok(new AuthDTOResponse(usuario.getId(), "Logged", usuario.getEmail(), rol, token));
    }
}
