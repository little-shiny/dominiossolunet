package com.dominiossolunet.dto;

import com.dominiossolunet.model.Cliente;

public record ClienteResumen(Cliente cliente, long totalDominios, long pendientesRenovacion, long renovados,
                             long rechazados, long pendientesFacturacion) {

}