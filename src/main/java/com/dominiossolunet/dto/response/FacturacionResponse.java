package com.dominiossolunet.dto.response;

import java.time.LocalDate;

public record FacturacionResponse(
        int id,
        LocalDate fechaFactura,
        Integer periodicidadMeses,
        LocalDate proximaFacturacion,
        String nota
) {
}