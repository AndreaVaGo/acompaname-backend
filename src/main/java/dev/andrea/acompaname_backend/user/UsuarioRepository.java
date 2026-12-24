package dev.andrea.acompaname_backend.user;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface UsuarioRepository extends JpaRepository<UsuarioEntity, Long> {
    
    // El correo se busca sin distinguir mayúsculas: se guarda siempre en minúsculas (ver UsuarioEntity)
    // y aquí se pasa también a minúsculas, así que usa el índice del correo único
    @Query("SELECT u FROM UsuarioEntity u WHERE u.email = LOWER(:email)")
    Optional<UsuarioEntity> findByEmail(@Param("email") String email);

    // Cuántos usuarios tienen un rol (por ejemplo "FAMILIA" o "CUIDADOR")
    long countByRolesName(String nombreRol);

    // Cuántas cuentas se han creado después de esa fecha (las antiguas, sin fecha de alta, no cuentan)
    long countByFechaAltaAfter(LocalDateTime fecha);
}
