package dev.andrea.acompaname_backend.demo;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Marca un endpoint que NO pueden usar las cuentas de la demostración pública (ACOM-309).
// Una cuenta de demostración la comparten muchas personas a la vez, así que no se les deja hacer lo que molestaría
// a las demás (cambiar la contraseña, cerrar sesiones...) ni lo que expondría datos personales (subir documentos,
// vincular calendarios...). La comprobación la hace RestriccionesDemoInterceptor antes de llegar al controlador.
// Basta con poner esta marca en el método: un endpoint nuevo que no deba usarse en la demo solo necesita esta línea.
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface NoDisponibleEnDemo {
}
