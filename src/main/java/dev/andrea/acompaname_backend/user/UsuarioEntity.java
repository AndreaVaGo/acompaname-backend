package dev.andrea.acompaname_backend.user;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;

import dev.andrea.acompaname_backend.role.RoleEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    // Único también en la base de datos: la comprobación del servicio no frena dos registros simultáneos
    @Column(nullable = false, unique = true)
    private String email;
    private String telefono;
    private String password;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "roles_usuarios", joinColumns = @JoinColumn(name = "usuario_id"), inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<RoleEntity> roles;

    // Si es false, el usuario está bloqueado y no puede iniciar sesión.
    // El "default true" hace que los usuarios que ya existían en la base de datos queden activos
    @Builder.Default
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean activo = true;

    // Si es true, al iniciar sesión se pide también un código de 6 cifras que llega al correo.
    // El "default false" deja sin segundo paso a los usuarios que ya existían en la base de datos
    @Builder.Default
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean dosPasos = false;

    // Cuándo se creó la cuenta. Se rellena sola al guardar un usuario nuevo.
    // Los usuarios que ya existían antes de este campo la tienen vacía (no cuentan como nuevos)
    private LocalDateTime fechaAlta;

    // Los tokens emitidos ANTES de este momento ya no valen (ACOM-260). Se rellena al cambiar o restablecer
    // la contraseña, para que una sesión robada no siga abierta. Vacío: ningún token se ha invalidado
    private Instant sesionesValidasDesde;

    // Cuándo aceptó los términos y la política de privacidad, y qué versión (RGPD: poder demostrarlo).
    // Vacíos: la cuenta es anterior a la casilla de aceptación
    private LocalDateTime fechaAceptacionTerminos;
    private String versionTerminos;

    // Cuenta de la demostración pública (ACOM-309). Solo las crea DemoInitializer, nunca el registro.
    // Las restricciones y el reinicio nocturno de la demo se apoyan SOLO en esta marca, para no tocar nunca a una
    // persona real. El "default false" deja como normales a los usuarios que ya existían en la base de datos
    @Builder.Default
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean esDemo = false;

    // Si es false, la persona todavía no ha confirmado que el correo es suyo (ACOM-266) y no puede iniciar sesión.
    // Solo el registro crea cuentas con false; el resto (administrador, demostración, datos de ejemplo) nacen
    // confirmadas. El "default true" deja confirmadas las cuentas que ya existían en la base de datos
    @Builder.Default
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean emailVerificado = true;

    // Cierra todas las sesiones abiertas: los tokens emitidos hasta este momento dejan de valer.
    // Los tokens llevan la hora en segundos, así que se compara también en segundos
    public void cerrarSesiones() {
        this.sesionesValidasDesde = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    @PrePersist
    void asignarFechaAlta() {
        if (fechaAlta == null) {
            fechaAlta = LocalDateTime.now();
        }
        normalizarEmail();
    }

    @PreUpdate
    void alActualizar() {
        normalizarEmail();
    }

    // El correo se guarda siempre en minúsculas y sin espacios. MySQL trataba "Ana@x.com" y "ana@x.com" como el
    // mismo correo y PostgreSQL no; así dos personas no pueden registrarse con el mismo correo escrito distinto.
    // Las búsquedas (UsuarioRepository.findByEmail) también pasan el correo a minúsculas.
    private void normalizarEmail() {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }

    // Constructor sin emailVerificado (queda true: correo confirmado), para no romper el código que ya existía
    public UsuarioEntity(Long id, String nombre, String email, String telefono, String password,
            Set<RoleEntity> roles, boolean activo, boolean dosPasos, LocalDateTime fechaAlta,
            Instant sesionesValidasDesde, LocalDateTime fechaAceptacionTerminos, String versionTerminos,
            boolean esDemo) {
        this(id, nombre, email, telefono, password, roles, activo, dosPasos, fechaAlta, sesionesValidasDesde,
                fechaAceptacionTerminos, versionTerminos, esDemo, true);
    }

    // Constructor sin esDemo (queda false: cuenta normal), para no romper el código que ya existía
    public UsuarioEntity(Long id, String nombre, String email, String telefono, String password,
            Set<RoleEntity> roles, boolean activo, boolean dosPasos, LocalDateTime fechaAlta,
            Instant sesionesValidasDesde, LocalDateTime fechaAceptacionTerminos, String versionTerminos) {
        this(id, nombre, email, telefono, password, roles, activo, dosPasos, fechaAlta, sesionesValidasDesde,
                fechaAceptacionTerminos, versionTerminos, false);
    }

    // Constructor sin la aceptación de términos (queda vacía), para no romper el código que ya existía
    public UsuarioEntity(Long id, String nombre, String email, String telefono, String password,
            Set<RoleEntity> roles, boolean activo, boolean dosPasos, LocalDateTime fechaAlta,
            Instant sesionesValidasDesde) {
        this(id, nombre, email, telefono, password, roles, activo, dosPasos, fechaAlta, sesionesValidasDesde,
                null, null);
    }

    // Constructor sin fechaAlta (se rellena al guardar), para no romper el código que ya existía
    public UsuarioEntity(Long id, String nombre, String email, String telefono, String password,
            Set<RoleEntity> roles, boolean activo, boolean dosPasos) {
        this(id, nombre, email, telefono, password, roles, activo, dosPasos, null, null);
    }

    // Constructor sin dosPasos (queda desactivado), para no romper el código que ya existía
    public UsuarioEntity(Long id, String nombre, String email, String telefono, String password,
            Set<RoleEntity> roles, boolean activo) {
        this(id, nombre, email, telefono, password, roles, activo, false);
    }

    // Constructor sin activo (queda activo), para no romper el código que ya existía
    public UsuarioEntity(Long id, String nombre, String email, String telefono, String password,
            Set<RoleEntity> roles) {
        this(id, nombre, email, telefono, password, roles, true);
    }
}