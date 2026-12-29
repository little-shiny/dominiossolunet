package com.dominiossolunet.dto.response;
import java.time.LocalDate;
import java.util.List;
public record ValidacionAvisoResponse(String resultado,String clienteNombre,List<Dominio> dominios) {
 public record Dominio(Integer id,String nombreDominio,LocalDate fechaExpiracion) {}
}