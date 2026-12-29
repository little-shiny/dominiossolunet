package com.dominiossolunet.service;

import com.dominiossolunet.dto.response.*;
import com.dominiossolunet.model.*;
import com.dominiossolunet.model.enums.*;
import com.dominiossolunet.repository.*;
import com.dominiossolunet.utils.RenovacionUrlBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AvisoRenovacionService {
 private final AvisoRenovacionRepository avisos;
 private final ClienteRepository clientes;
 private final DominioRepository dominios;
 private final EmailService email;
 private final RenovacionUrlBuilder urlBuilder;
 private final HistorialDominioRepository historial;
 private final HistorialCambioDominioService historialCambios;
 private final SecureRandom random=new SecureRandom();
 @Value("${token.dias-expiracion:15}") private int diasExpiracion;
 @Value("${renovacion.umbrales:45,30,15,5,1}") private List<Integer> umbrales;

 public AvisoRenovacionService(AvisoRenovacionRepository avisos,ClienteRepository clientes,DominioRepository dominios,
  EmailService email,RenovacionUrlBuilder urlBuilder,HistorialDominioRepository historial,
  HistorialCambioDominioService historialCambios){
  this.avisos=avisos;this.clientes=clientes;this.dominios=dominios;this.email=email;this.urlBuilder=urlBuilder;this.historial=historial;
  this.historialCambios=historialCambios;
 }

 public record ResultadoEnvio(Integer avisoId,boolean enviado,String mensaje){}

 @Transactional
 public ResultadoEnvio crearYEnviar(Integer clienteId,List<Integer> ids,Integer umbral,TipoAviso tipo){
  Cliente cliente=clientes.findById(clienteId).orElseThrow(()->new IllegalArgumentException("Cliente no encontrado"));
  List<Dominio> seleccionados=dominios.findAllById(ids==null?List.of():ids);
  if(seleccionados.isEmpty() || seleccionados.size()!=(ids==null?0:new HashSet<>(ids).size())) throw new IllegalArgumentException("Selecciona al menos un dominio válido");
  if(seleccionados.stream().anyMatch(d->d.getCliente().getId()!=clienteId)) throw new IllegalArgumentException("Todos los dominios deben pertenecer al cliente seleccionado");
  return enviar(cliente,seleccionados,umbral,tipo);
 }

 @Transactional
 public ResultadoEnvio reenviar(Integer avisoId){
  AvisoRenovacion anterior=avisos.findById(avisoId)
   .orElseThrow(()->new IllegalArgumentException("Aviso de renovación no encontrado"));
  if(!List.of(EstadoAviso.ENVIADO,EstadoAviso.ERROR,EstadoAviso.RESPONDIDO,EstadoAviso.EXPIRADO).contains(anterior.getEstado()))
   throw new IllegalArgumentException("Este aviso no se puede reenviar en su estado actual");
  if(anterior.getDominios().isEmpty())throw new IllegalArgumentException("El aviso no tiene dominios para reenviar");
  List<Dominio> seleccionados=anterior.getDominios().stream().map(AvisoRenovacionDominio::getDominio).toList();
  return enviar(anterior.getCliente(),seleccionados,anterior.getUmbral(),TipoAviso.REENVIO);
 }

 @Transactional
 public ResultadoEnvio enviar(Cliente cliente,List<Dominio> seleccionados,Integer umbral,TipoAviso tipo){
  byte[] bytes=new byte[32];random.nextBytes(bytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  List<Dominio> lote=new ArrayList<>(seleccionados);
  Set<Integer> ids=lote.stream().map(Dominio::getId).collect(Collectors.toSet());
  List<AvisoRenovacion> avisosActivos=avisos.findByClienteIdAndEstadoIn(cliente.getId(),List.of(EstadoAviso.PENDIENTE_ENVIO,EstadoAviso.ENVIADO));
  for(AvisoRenovacion anterior:avisosActivos){
   boolean solapa=anterior.getDominios().stream().anyMatch(ad->ids.contains(ad.getDominio().getId()));
   if(solapa) for(AvisoRenovacionDominio ad:anterior.getDominios()) if(ids.add(ad.getDominio().getId())) lote.add(ad.getDominio());
  }
  List<AvisoRenovacion> aSustituir=avisosActivos.stream()
   .filter(a->a.getDominios().stream().anyMatch(ad->ids.contains(ad.getDominio().getId()))).toList();
  AvisoRenovacion aviso=new AvisoRenovacion();
  LocalDateTime ahora=LocalDateTime.now();
  aviso.setCliente(cliente);aviso.setEmailDestino(cliente.getEmail());aviso.setTokenHash(hash(token));
  aviso.setFechaCreacion(ahora);aviso.setFechaExpiracionToken(ahora.plusDays(diasExpiracion));
  aviso.setUmbral(umbral);aviso.setTipo(tipo);aviso.setEstado(EstadoAviso.PENDIENTE_ENVIO);
  for(Dominio d:lote){AvisoRenovacionDominio ad=new AvisoRenovacionDominio();ad.setAviso(aviso);ad.setDominio(d);ad.setUmbral(tipo==TipoAviso.AUTOMATICO?calcularUmbral(d):(tipo==TipoAviso.REENVIO?d.getUltimoUmbralAvisado():umbral));aviso.getDominios().add(ad);}
  avisos.saveAndFlush(aviso);
  var resultado=email.enviarAvisoRenovacion(cliente,lote,urlBuilder.construirUrlConfirmacion(token));
  aviso.setEstado(resultado.enviado()?EstadoAviso.ENVIADO:EstadoAviso.ERROR);
  aviso.setFechaEnvio(resultado.enviado()?LocalDateTime.now():null);
  aviso.setMensajeError(resultado.enviado()?null:truncar(resultado.mensajeError()));
  if(resultado.enviado()){
   aSustituir.forEach(a->a.setEstado(EstadoAviso.SUSTITUIDO));
   for(Dominio d:lote){
    var datosAnteriores=historialCambios.capturar(d);
    d.setEstado(Estado.AVISO_ENVIADO);d.setUltimoAviso(LocalDate.now());
    if(tipo==TipoAviso.AUTOMATICO){Integer umbralDominio=calcularUmbral(d);if(umbralDominio!=null)d.setUltimoUmbralAvisado(umbralDominio);}
    historialCambios.registrarCambios(d,datosAnteriores);
    HistorialDominio h=new HistorialDominio();h.setDominio(d);h.setFecha(LocalDateTime.now());
    h.setTipoEvento(TipoEventoDominio.AVISO_RENOVACION_ENVIADO);h.setDetalle("Aviso de renovación enviado a "+cliente.getEmail());historial.save(h);
   }
  }
  return new ResultadoEnvio(aviso.getId(),resultado.enviado(),resultado.mensajeError());
 }

 @Transactional
 public void procesarAvisosAutomaticos(){
  LocalDateTime ahora=LocalDateTime.now();
  avisos.findByEstadoInOrderByFechaCreacionDesc(List.of(EstadoAviso.ENVIADO)).stream()
   .filter(a->a.getFechaExpiracionToken().isBefore(ahora)).forEach(a->a.setEstado(EstadoAviso.EXPIRADO));
  LocalDate hoy=LocalDate.now();
  int max=umbrales.stream().max(Integer::compareTo).orElse(45);
  List<Dominio> candidatos=dominios.findByEstadoInAndFechaExpiracionLessThanEqual(List.of(Estado.ACTIVO,Estado.AVISO_ENVIADO),hoy.plusDays(max));
  Map<Cliente,List<Dominio>> porCliente=candidatos.stream().filter(d->d.getFechaExpiracion()!=null&&!d.getFechaExpiracion().isBefore(hoy))
   .filter(d->d.getEstadoRenovacion()==null||d.getEstadoRenovacion()==EstadoRenovacion.SIN_RENOVACION)
   .filter(d->{int dias=(int)ChronoUnit.DAYS.between(hoy,d.getFechaExpiracion());Integer u=umbrales.stream().filter(x->x>=dias).min(Integer::compareTo).orElse(null);return u!=null&&!u.equals(d.getUltimoUmbralAvisado());})
   .collect(Collectors.groupingBy(Dominio::getCliente));
  for(var entry:porCliente.entrySet()){
   List<Dominio> lote=entry.getValue();
   Integer umbral=lote.stream().map(d->{int dias=(int)ChronoUnit.DAYS.between(hoy,d.getFechaExpiracion());return umbrales.stream().filter(x->x>=dias).min(Integer::compareTo).orElse(null);}).filter(Objects::nonNull).min(Integer::compareTo).orElse(null);
   enviar(entry.getKey(),lote,umbral,TipoAviso.AUTOMATICO);
  }
 }

 @Transactional(readOnly=true)
 public ValidacionAvisoResponse validar(String token){
  Optional<AvisoRenovacion> opt=avisos.findByTokenHash(hash(token));
  if(opt.isEmpty())return new ValidacionAvisoResponse("NO_ENCONTRADO",null,List.of());
  AvisoRenovacion a=opt.get();
  if(a.getEstado()==EstadoAviso.SUSTITUIDO||a.getEstado()==EstadoAviso.RESPONDIDO)return new ValidacionAvisoResponse("USADO",null,List.of());
  if(!a.getFechaExpiracionToken().isAfter(LocalDateTime.now())||a.getEstado()==EstadoAviso.EXPIRADO)return new ValidacionAvisoResponse("EXPIRADO",null,List.of());
  if(a.getEstado()!=EstadoAviso.ENVIADO)return new ValidacionAvisoResponse("NO_ENCONTRADO",null,List.of());
  return new ValidacionAvisoResponse("VALIDO",a.getCliente().getNombre(),a.getDominios().stream()
   .map(x->new ValidacionAvisoResponse.Dominio(x.getDominio().getId(),x.getDominio().getNombreDominio(),x.getDominio().getFechaExpiracion())).toList());
 }

 @Transactional
 public void confirmar(String token,List<Integer> seleccion){
  AvisoRenovacion a=avisos.findByTokenHash(hash(token)).orElseThrow(()->new IllegalArgumentException("Enlace no válido"));
  if(a.getEstado()!=EstadoAviso.ENVIADO||!a.getFechaExpiracionToken().isAfter(LocalDateTime.now()))throw new IllegalArgumentException("El enlace ha caducado o ya se ha utilizado");
  Set<Integer> elegidos=seleccion==null?Set.of():new HashSet<>(seleccion);
  Set<Integer> ids=a.getDominios().stream().map(x->x.getDominio().getId()).collect(Collectors.toSet());
  if(!ids.containsAll(elegidos))throw new IllegalArgumentException("La selección contiene dominios ajenos al aviso");
  LocalDateTime ahora=LocalDateTime.now();
  for(AvisoRenovacionDominio ad:a.getDominios()){
   boolean acepta=elegidos.contains(ad.getDominio().getId());
   ad.setRespuesta(acepta?EstadoRespuestaAviso.ACEPTA:EstadoRespuestaAviso.RECHAZA);ad.setFechaRespuesta(ahora);
   Dominio d=ad.getDominio();var datosAnteriores=historialCambios.capturar(d);
   d.setEstadoRenovacion(acepta?EstadoRenovacion.PENDIENTE_RENOVACION:EstadoRenovacion.RECHAZADO);
   historialCambios.registrarCambios(d,datosAnteriores);
   HistorialDominio h=new HistorialDominio();h.setDominio(d);h.setFecha(ahora);
   h.setTipoEvento(acepta?TipoEventoDominio.CLIENTE_ACEPTA_RENOVACION:TipoEventoDominio.CLIENTE_RECHAZA_RENOVACION);
   h.setDetalle(acepta?"El cliente acepta la renovación":"El cliente rechaza la renovación");historial.save(h);
  }
  a.setFechaRespuesta(ahora);a.setEstado(EstadoAviso.RESPONDIDO);
 }

 @Transactional(readOnly=true)
 public List<AvisoRenovacionAdminResponse> listar(LocalDate desde,LocalDate hasta,Integer clienteId,String estado){
  if(desde!=null&&hasta!=null&&desde.isAfter(hasta))throw new IllegalArgumentException("La fecha desde no puede ser posterior a la fecha hasta");
  List<AvisoRenovacion> lista=avisos.findAllByOrderByFechaCreacionDesc();
  return lista.stream().filter(a->clienteId==null||a.getCliente().getId()==clienteId)
   .filter(a->desde==null||!a.getFechaCreacion().toLocalDate().isBefore(desde))
   .filter(a->hasta==null||!a.getFechaCreacion().toLocalDate().isAfter(hasta))
   .filter(a->estado==null||estado.isBlank()||a.getEstado().name().equalsIgnoreCase(estado)).map(this::dto).toList();
 }
 @Transactional(readOnly=true)
 public List<AvisoRenovacionAdminResponse> pendientes(){return avisos.findByEstadoInOrderByFechaCreacionDesc(List.of(EstadoAviso.ENVIADO)).stream().map(this::dto).toList();}
 @Transactional(readOnly=true)
 public ResumenRenovacionesResponse resumen(){
  List<AvisoRenovacion> all=avisos.findAll();LocalDate hoy=LocalDate.now();LocalDateTime ini=hoy.atStartOfDay(),fin=hoy.plusDays(1).atStartOfDay();
  long enviados=all.stream().filter(a->a.getFechaEnvio()!=null&&!a.getFechaEnvio().isBefore(ini)&&a.getFechaEnvio().isBefore(fin)).count();
  long errores=all.stream().filter(a->a.getEstado()==EstadoAviso.ERROR&&!a.getFechaCreacion().isBefore(ini)&&a.getFechaCreacion().isBefore(fin)).count();
  long pendientes=all.stream().filter(a->a.getEstado()==EstadoAviso.ENVIADO&&a.getFechaExpiracionToken().isAfter(LocalDateTime.now())).count();
  long acepta=all.stream().flatMap(a->a.getDominios().stream()).filter(d->d.getRespuesta()==EstadoRespuestaAviso.ACEPTA).count();
  long rechaza=all.stream().flatMap(a->a.getDominios().stream()).filter(d->d.getRespuesta()==EstadoRespuestaAviso.RECHAZA).count();
  long renovadas=historial.countByTipoEventoAndFechaGreaterThanEqualAndFechaLessThan(TipoEventoDominio.RENOVACION_REALIZADA,ini,fin);
  return new ResumenRenovacionesResponse(enviados,errores,pendientes,acepta,rechaza,renovadas);
 }
 private AvisoRenovacionAdminResponse dto(AvisoRenovacion a){
  long ac=a.getDominios().stream().filter(d->d.getRespuesta()==EstadoRespuestaAviso.ACEPTA).count();
  long re=a.getDominios().stream().filter(d->d.getRespuesta()==EstadoRespuestaAviso.RECHAZA).count();
  long pe=a.getDominios().stream().filter(d->d.getRespuesta()==EstadoRespuestaAviso.PENDIENTE).count();
  return new AvisoRenovacionAdminResponse(a.getId(),a.getCliente().getId(),a.getCliente().getNombre(),a.getEmailDestino(),a.getFechaCreacion(),a.getFechaEnvio(),a.getFechaExpiracionToken(),a.getFechaRespuesta(),a.getUmbral(),a.getTipo().name(),a.getEstado().name(),a.getMensajeError(),a.getDominios().size(),ac,re,pe,a.getDominios().stream().map(d->new AvisoRenovacionAdminResponse.DominioAviso(d.getDominio().getId(),d.getDominio().getNombreDominio(),d.getDominio().getFechaExpiracion(),d.getRespuesta().name(),d.getUmbral())).toList());
 }
 private Integer calcularUmbral(Dominio d){
  if(d.getFechaExpiracion()==null)return null;
  long dias=ChronoUnit.DAYS.between(LocalDate.now(),d.getFechaExpiracion());
  return umbrales.stream().filter(u->u>=dias).min(Integer::compareTo).orElse(null);
 }
 private static String hash(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 private static String truncar(String s){return s==null?null:s.substring(0,Math.min(2000,s.length()));}
}
