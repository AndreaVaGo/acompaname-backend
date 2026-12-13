package dev.andrea.acompaname_backend.review.mappers;

import java.time.LocalDate;

import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.review.ValoracionEntity;
import dev.andrea.acompaname_backend.review.dtos.ValoracionDTORequest;
import dev.andrea.acompaname_backend.review.dtos.ValoracionDTOResponse;
import dev.andrea.acompaname_backend.review.dtos.ValoracionPublicaDTOResponse;

public class ValoracionMapper {

    public static ValoracionEntity toEntity(ValoracionDTORequest dto, SolicitudEntity solicitud) {
        ValoracionEntity valoracion = new ValoracionEntity();
        valoracion.setPuntuacion(dto.puntuacion());
        // La fecha la pone el servidor (hoy), no la persona que valora
        valoracion.setFecha(LocalDate.now());
        valoracion.setSolicitud(solicitud);
        return valoracion;
    }

    public static ValoracionDTOResponse toDTO(ValoracionEntity entity) {
        ValoracionDTOResponse dtoResponse = new ValoracionDTOResponse(
                entity.getId(),
                entity.getPuntuacion(),
                entity.getFecha(),
                entity.getSolicitud().getId());
        return dtoResponse;
    }

    public static ValoracionPublicaDTOResponse toPublicaDTO(ValoracionEntity entity) {
        return new ValoracionPublicaDTOResponse(
                entity.getPuntuacion(),
                entity.getFecha());
    }
}