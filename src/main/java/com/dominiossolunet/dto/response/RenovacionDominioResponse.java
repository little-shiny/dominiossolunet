package com.dominiossolunet.dto.response;

import java.time.LocalDate;

public record RenovacionDominioResponse(
        int id,
        String nombreDominio,
        LocalDate fechaExpiracion
) {
}