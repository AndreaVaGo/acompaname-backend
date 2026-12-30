package dev.andrea.acompaname_backend.demo;

import dev.andrea.acompaname_backend.user.UsuarioEntity;

// Reglas de separación entre cuentas reales y cuentas de la demostración (ACOM-314).
// Se apoyan SOLO en la marca esDemo de cada usuario: si no hay cuentas demo, todo el mundo es "real"
// y nada cambia. Así nunca llega un aviso ni una solicitud de una persona real a una cuenta de prueba.
public final class SeparacionDemo {

    private SeparacionDemo() {
    }

    // Una es demo y la otra real: no pueden contactar entre sí
    public static boolean sonDeMundosDistintos(UsuarioEntity una, UsuarioEntity otra) {
        return una.isEsDemo() != otra.isEsDemo();
    }

    // Si alguna de las dos es demo, no se manda ningún correo (las cuentas demo no tienen buzón real)
    public static boolean algunaEsDemo(UsuarioEntity una, UsuarioEntity otra) {
        return una.isEsDemo() || otra.isEsDemo();
    }
}
