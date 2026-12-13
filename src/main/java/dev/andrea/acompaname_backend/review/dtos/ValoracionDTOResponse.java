package dev.andrea.acompaname_backend.review.dtos;

import java.time.LocalDate;

public record ValoracionDTOResponse(Long id, Integer puntuacion, LocalDate fecha, Long solicitudId) {

}
