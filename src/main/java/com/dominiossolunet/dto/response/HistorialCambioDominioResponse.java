package com.dominiossolunet.dto.response;

import java.time.LocalDateTime;

public record HistorialCambioDominioResponse(
        Long id,
        String campo,
        String valorAnterior,
        String valorNuevo,
        LocalDateTime fecha,
        String usuario
) {}
