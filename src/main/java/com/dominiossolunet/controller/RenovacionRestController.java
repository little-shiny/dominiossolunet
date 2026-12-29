package com.dominiossolunet.controller;

import com.dominiossolunet.dto.ConfirmacionRenovacionRequest;
import com.dominiossolunet.dto.response.*;
import com.dominiossolunet.model.enums.TipoAviso;
import com.dominiossolunet.service.AvisoRenovacionService;
import com.dominiossolunet.service.AvisoRenovacionService.ResultadoEnvio;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/renovaciones")
public class RenovacionRestController {
 private final AvisoRenovacionService service;
 public RenovacionRestController(AvisoRenovacionService service){this.service=service;}

 @GetMapping("/validar")
 public ValidacionAvisoResponse validarToken(@RequestParam String token){return service.validar(token);}

 @PostMapping("/confirmar")
 @ResponseStatus(HttpStatus.NO_CONTENT)
 public void confirmarRenovacion(@RequestBody ConfirmacionRenovacionRequest request){service.confirmar(request.token(),request.dominios());}

 @GetMapping("/admin/resumen")
 public ResumenRenovacionesResponse resumen(){return service.resumen();}

 @GetMapping("/admin/avisos")
 public List<AvisoRenovacionAdminResponse> avisos(
  @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,
  @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta,
  @RequestParam(required=false) Integer clienteId,@RequestParam(required=false) String estado){
  return service.listar(desde,hasta,clienteId,estado);
 }

 @GetMapping("/admin/pendientes")
 public List<AvisoRenovacionAdminResponse> pendientes(){return service.pendientes();}

 @PostMapping("/admin/avisos/{id}/reenviar")
 public ResultadoEnvio reenviar(@PathVariable Integer id){return service.reenviar(id);}

 @PostMapping("/admin/enviar")
 public ResultadoEnvio enviar(@RequestBody EnvioAvisoRequest request){
  TipoAviso tipo=request.tipo()==null?TipoAviso.MANUAL:TipoAviso.valueOf(request.tipo().toUpperCase());
  return service.crearYEnviar(request.clienteId(),request.dominios(),request.umbral(),tipo);
 }

 public record EnvioAvisoRequest(Integer clienteId,List<Integer> dominios,Integer umbral,String tipo){}
}
