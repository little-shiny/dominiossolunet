package com.dominiossolunet.dto.response;

import com.dominiossolunet.model.enums.EstadoFacturacion;

import java.time.LocalDate;

public record FacturacionResponse(
        EstadoFacturacion estadoFacturacion,
        LocalDate fechaUltimaFactura,
        String nota
) {
}