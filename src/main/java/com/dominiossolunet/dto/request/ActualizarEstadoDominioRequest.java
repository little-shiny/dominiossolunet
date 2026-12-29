package com.dominiossolunet.dto.request;

import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoFacturacion;
import com.dominiossolunet.model.enums.EstadoRenovacion;

public record ActualizarEstadoDominioRequest(
        Estado estado,
        EstadoRenovacion estadoRenovacion,
        EstadoFacturacion estadoFacturacion
) {}
