package com.dominiossolunet.scheduler;
import com.dominiossolunet.service.AvisoRenovacionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Slf4j @Component
public class RenovacionScheduler {
 private final AvisoRenovacionService service;
 public RenovacionScheduler(AvisoRenovacionService service){this.service=service;}
 @Scheduled(cron="${renovacion.scheduler.cron}")
 public void ejecutarRenovaciones(){
  log.info("Inicio del scheduler de avisos de renovación");
  service.procesarAvisosAutomaticos();
  log.info("Fin del scheduler de avisos de renovación");
 }
}