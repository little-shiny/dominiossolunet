package com.dominiossolunet.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record RegistrarRenovacionRequest(

        @NotNull(message = "La fecha de renovación es obligatoria")
        LocalDate fechaRenovacion,

        @NotNull(message = "La nueva fecha de expiración es obligatoria")
        LocalDate nuevaFechaExpiracion,

        String nota,

        boolean confirmarRenovacionRechazada

) {}