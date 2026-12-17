package dev.andrea.acompaname_backend.user;

import dev.andrea.acompaname_backend.demo.NoDisponibleEnDemo;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.andrea.acompaname_backend.captcha.VerificadorCaptcha;
import dev.andrea.acompaname_backend.security.LimitadorDePeticiones;
import dev.andrea.acompaname_backend.user.dtos.ActualizarContactoDTO;
import dev.andrea.acompaname_backend.user.dtos.CambiarPasswordDTO;
import dev.andrea.acompaname_backend.user.dtos.MisDatosDTO;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTORequest;
import dev.andrea.acompaname_backend.user.dtos.UsuarioDTOResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping(path = "${api-endpoint}/usuarios")
public class UsuarioController {

    private final UsuarioService service;
    private final LimitadorDePeticiones limitador;
    private final VerificadorCaptcha verificadorCaptcha;

    public UsuarioController(UsuarioService service, LimitadorDePeticiones limitador,
            VerificadorCaptcha verificadorCaptcha) {
        this.service = service;
        this.limitador = limitador;
        this.verificadorCaptcha = verificadorCaptcha;
    }

    @GetMapping("")
    public List<UsuarioDTOResponse> index() {
        return service.getEntities();
    }

    @GetMapping("{id}")
    public UsuarioDTOResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping("")
    public ResponseEntity<UsuarioDTOResponse> store(@Valid @RequestBody UsuarioDTORequest dto,
            HttpServletRequest peticion) {
        // Primero se mira el límite de registros desde esta IP; si se pasa, da 429
        limitador.comprobar("registro:" + peticion.getRemoteAddr());
        // Después, el CAPTCHA (si está activado)
        verificadorCaptcha.verificar(dto.captchaToken(), peticion.getRemoteAddr());
        UsuarioDTOResponse dtoResponse = service.storeEntity(dto);
        return ResponseEntity.status(201).body(dtoResponse);
    }

    @NoDisponibleEnDemo
    @DeleteMapping("{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @NoDisponibleEnDemo
    @PatchMapping("{id}/password")
    public ResponseEntity<Void> cambiarPassword(@PathVariable Long id,
            @Valid @RequestBody CambiarPasswordDTO dto) {
        service.cambiarPassword(id, dto);
        return ResponseEntity.noContent().build();
    }

    @NoDisponibleEnDemo
    @PostMapping("{id}/cerrar-sesiones")
    public ResponseEntity<Void> cerrarSesiones(@PathVariable Long id) {
        service.cerrarSesiones(id);
        return ResponseEntity.noContent().build();
    }

    // Descarga de todos los datos de la propia cuenta (ACOM-267). El Content-Disposition hace que el navegador
    // lo guarde como un archivo
    @GetMapping("{id}/mis-datos")
    public ResponseEntity<MisDatosDTO> exportarDatos(@PathVariable Long id) {
        MisDatosDTO datos = service.exportarDatos(id);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"mis-datos-acompaname.json\"")
                .body(datos);
    }

    @NoDisponibleEnDemo
    @PatchMapping("{id}/contacto")
    public ResponseEntity<UsuarioDTOResponse> actualizarContacto(@PathVariable Long id,
            @Valid @RequestBody ActualizarContactoDTO dto) {
        UsuarioDTOResponse dtoResponse = service.actualizarContacto(id, dto);
        return ResponseEntity.status(200).body(dtoResponse);
    }

}