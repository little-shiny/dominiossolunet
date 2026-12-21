package com.dominiossolunet.dto.response;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
public record AvisoRenovacionAdminResponse(Integer id,Integer clienteId,String clienteNombre,String emailDestino,
 LocalDateTime fechaCreacion,LocalDateTime fechaEnvio,LocalDateTime fechaExpiracionToken,LocalDateTime fechaRespuesta,
 Integer umbral,String tipo,String estado,String mensajeError,int totalDominios,long aceptados,long rechazados,long pendientes,
 List<DominioAviso> dominios) {
 public record DominioAviso(Integer id,String nombreDominio,LocalDate fechaExpiracion,String respuesta,Integer umbral) {}
}