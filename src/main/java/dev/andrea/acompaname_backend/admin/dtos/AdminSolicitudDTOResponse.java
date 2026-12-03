package dev.andrea.acompaname_backend.admin.dtos;

import java.time.LocalDate;

import dev.andrea.acompaname_backend.servicerequest.EstadoSolicitud;

// Una solicitud tal como la ve el administrador en el panel.
// No incluye ningún dato de la persona cuidada (ni nombre, ni dirección, ni notas, ni
// necesidades): son datos de salud y el equipo administrador no los necesita (ACOM-277).
public record AdminSolicitudDTOResponse(
        Long id,
        String tipoCuidado,
        LocalDate fechaCuidado,
        EstadoSolicitud estado,
        String nombreFamilia,
        String nombreCuidador) {

}