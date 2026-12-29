package com.dominiossolunet.dto.response;
public record ResumenRenovacionesResponse(long enviadosHoy, long erroresHoy, long pendientesRespuesta,
                                          long aceptados, long rechazados, long renovacionesRealizadasHoy) {}
