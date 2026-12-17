package com.dominiossolunet.dto;

import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.Facturacion;

public record DominioGestionDto(Dominio dominio, Facturacion facturacion, boolean puedeRenovar, boolean puedeFacturar) {

}