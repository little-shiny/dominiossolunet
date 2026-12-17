package com.dominiossolunet.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import java.time.LocalDate;

public record RegistrarFacturacionRequest(

        @NotNull
        LocalDate fechaFactura,

        @NotNull
        @Min(1)
        @Max(120)
        Integer periodicidadMeses,

        String nota

) {
}