package com.dominiossolunet.dto.response;

import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoFacturacion;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.Registrador;

import java.time.LocalDate;

public record DominioResumenResponse(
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
        boolean puedeRenovar,
        LocalDate ultimaFacturacion,
        LocalDate proximaFacturacion,
        EstadoFacturacion estadoFacturacion,
        boolean pendienteFacturacion
) {
}
