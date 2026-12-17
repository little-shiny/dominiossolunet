package com.dominiossolunet.dto.response;

import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.Registrador;

import java.time.LocalDate;
import java.util.List;

public record DominioDetalleResponse(
        int id,
        String nombreDominio,
        int clienteId,
        String clienteNombre,
        String clienteEmail,
        LocalDate fechaExpiracion,
        Estado estado,
        EstadoRenovacion estadoRenovacion,
        Registrador registrador,
        LocalDate ultimoAviso,
        List<FacturacionResponse> facturaciones,
        boolean puedeRenovar,
        List<HistorialDominioResponse> historial
) {
}