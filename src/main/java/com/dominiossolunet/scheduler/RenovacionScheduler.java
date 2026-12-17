package com.dominiossolunet.scheduler;

import com.dominiossolunet.service.RenovacionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RenovacionScheduler {

    private final RenovacionService renovacionService;

    public RenovacionScheduler(RenovacionService renovacionService){
        this.renovacionService = renovacionService;
    }

    @Scheduled(cron = "${renovacion.scheduler.cron}")
    public void ejecutarRenovaciones(){

        log.info("Inicio del scheduler de las renovaciones");
        renovacionService.procesarAvisos();

        log.info("Fin del scheduler de renovaciones");
    }
}
