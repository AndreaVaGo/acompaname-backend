package dev.andrea.acompaname_backend.demo;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import dev.andrea.acompaname_backend.user.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Bloquea las acciones marcadas con @NoDisponibleEnDemo cuando las pide una cuenta de la demostración (ACOM-309).
// Se ejecuta antes del controlador y después de la seguridad, así que ya sabemos quién ha iniciado sesión.
// Solo mira a la base de datos cuando el endpoint está marcado: el resto de peticiones pasa sin ningún coste.
// Se apoya únicamente en la marca esDemo del usuario, así que nunca puede afectar a una persona real.
@Component
public class RestriccionesDemoInterceptor implements HandlerInterceptor {

    // ObjectProvider porque los tests de controladores con @WebMvcTest cargan este interceptor pero no los repositorios:
    // así el interceptor se crea igualmente y, sin repositorio, simplemente no bloquea nada.
    private final ObjectProvider<UsuarioRepository> usuarioRepository;

    public RestriccionesDemoInterceptor(ObjectProvider<UsuarioRepository> usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod metodo) || !metodo.hasMethodAnnotation(NoDisponibleEnDemo.class)) {
            return true;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            return true;
        }

        UsuarioRepository repositorio = usuarioRepository.getIfAvailable();
        if (repositorio == null) {
            return true;
        }

        boolean esDemo = repositorio.findByEmail(auth.getName())
                .map(usuario -> usuario.isEsDemo())
                .orElse(false);
        if (esDemo) {
            throw new AccionNoDisponibleEnDemoException();
        }
        return true;
    }
}
