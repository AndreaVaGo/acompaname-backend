package dev.andrea.acompaname_backend.user.validation;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Comprueba que la contraseña no sea una de las más usadas.
 *
 * La lista es pequeña a propósito: solo recoge contraseñas muy conocidas que,
 * además, cumplen la regla de mayúscula, minúscula, número y símbolo (por eso
 * un atacante las probaría primero). No se consulta ningún servicio externo.
 * La comparación no distingue mayúsculas de minúsculas.
 */
public class PasswordSeguraValidator implements ConstraintValidator<PasswordSegura, String> {

    // Todas en minúsculas, porque la contraseña también se pasa a minúsculas antes de comparar
    private static final Set<String> COMUNES = new HashSet<>(List.of(
            "password1!", "password12!", "password123!", "password1234!", "password123$",
            "passw0rd!", "p@ssw0rd", "p@ssword1", "p@ssword123", "p@ssw0rd1",
            "qwerty123!", "qwerty1234!", "qwerty123$", "qwerty12345!", "qwertyui1!",
            "abc12345!", "abcd1234!", "abcd12345!", "abc123456!",
            "admin123!", "admin1234!", "admin12345!", "administrador1!",
            "welcome1!", "welcome123!", "letmein1!", "iloveyou1!", "monkey123!",
            "dragon123!", "football1!", "contraseña1!", "contraseña12!", "contraseña123!",
            "contraseña1234!", "clave123!", "clave1234!", "clave12345!", "hola1234!",
            "hola12345!", "bienvenido1!", "bienvenido123!", "acompaname1!", "acompaname123!", "xuntinos1!", "xuntinos123!",
            "acompañame1!", "acompañame123!", "12345678a!", "1q2w3e4r!", "1qaz2wsx!"));

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        // Una contraseña nula pasa esta regla; para exigirla se combina con @NotBlank
        if (password == null) {
            return true;
        }
        return !COMUNES.contains(password.toLowerCase(Locale.ROOT));
    }
}
