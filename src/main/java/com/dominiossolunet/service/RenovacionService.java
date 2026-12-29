package com.dominiossolunet.service;

import com.dominiossolunet.dto.ErrorEnvioEmail;
import com.dominiossolunet.dto.ResultadoEnvioEmail;
import com.dominiossolunet.model.Cliente;
import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.HistorialDominio;
import com.dominiossolunet.model.TokenCliente;
import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.TipoEventoDominio;
import com.dominiossolunet.repository.DominioRepository;
import com.dominiossolunet.repository.HistorialDominioRepository;
import com.dominiossolunet.utils.RenovacionUrlBuilder;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Procesa los avisos de renovación de los dominios próximos a expirar.
 * <p>
 * El proceso:
 * 1. Busca los dominios dentro del mayor umbral configurado.
 * 2. Ignora los dominios ya expirados.
 * 3. Determina el umbral correspondiente a cada dominio.
 * 4. Evita volver a procesar un dominio para el mismo umbral.
 * 5. Agrupa los dominios por cliente.
 * 6. Genera un único TokenCliente por cliente.
 * 7. Envía el aviso de renovación al cliente.
 * 8. Si el envío es correcto, actualiza el estado del dominio
 *    y registra el evento en el historial.
 * 9. Informa al administrador de los posibles errores de envío.
 */

@Slf4j
@Service
public class RenovacionService {
    private final DominioRepository dominioRepository; // Es final porque va en el constructor
    private final TokenService tokenService;  //idem
    private final EmailService emailService;

    private final HistorialDominioRepository historialDominioRepository;
    private final HistorialCambioDominioService historialCambioDominioService;


    private final RenovacionUrlBuilder renovacionUrlBuilder;
    @Value("${renovacion.umbrales}")
    private List<Integer> umbrales;
    private int umbralMaximo;

    //Constructor
    public RenovacionService(DominioRepository dominioRepository, TokenService tokenService, EmailService emailService,
                             RenovacionUrlBuilder renovacionUrlBuilder, HistorialDominioRepository historialDominioRepository,
                             HistorialCambioDominioService historialCambioDominioService) {
        this.dominioRepository = dominioRepository;
        this.tokenService = tokenService;
        this.emailService = emailService;
        this.renovacionUrlBuilder = renovacionUrlBuilder;
        this.historialDominioRepository = historialDominioRepository;
        this.historialCambioDominioService = historialCambioDominioService;
    }

    /**
     * Calcula el mayor umbral configurado una vez que Spring * ha inyectado la propiedad renovacion.umbrales.
     */
    @PostConstruct
    private void calcularUmbralMaximo() {
        if (umbrales == null || umbrales.isEmpty()) {
            throw new IllegalStateException("Debe existir al menos un umbral de renovación configurado");
        }
        umbralMaximo = Collections.max(umbrales);
    }

    /**
     * Procesa los avisos de renovación de los dominios próximos a expirar.
     * El proceso:
     * 1. Busca los dominios dentro del mayor umbral configurado.
     * 2. Ignora los dominios ya expirados.
     * 3. Determina el umbral correspondiente a cada dominio.
     * 4. Evita volver a procesar un dominio para el mismo umbral.
     * 5. Agrupa los dominios por cliente.
     * 6. Genera un único TokenCliente por cliente.
     * 7. Envía el aviso de renovación al cliente.
     * 8. Si el envío es correcto, actualiza el estado del dominio
     *    y registra el evento en el historial.
     * 9. Informa al administrador de los posibles errores de envío.
     */

    @Transactional
    public void procesarAvisos() {
        log.info("Inicio del proceso de avisos");

        List<ErrorEnvioEmail> erroresEnvio = new ArrayList<>();

        LocalDate hoy = LocalDate.now();
        LocalDateTime ahora = LocalDateTime.now();

        List<Estado> estadosValidos = List.of(Estado.ACTIVO, Estado.AVISO_ENVIADO);

        List<Dominio> candidatos = dominioRepository.findByEstadoInAndFechaExpiracionLessThanEqual(estadosValidos, hoy.plusDays(umbralMaximo));

        Map<Cliente, List<Dominio>> dominiosPorCliente = candidatos.stream()
                // No se procesan dominios que ya han expirado
                .filter(dominio -> !dominio.getFechaExpiracion().isBefore(hoy))

                //Solo se procesan los dominios que necesitan un nuevo aviso
                .filter(dominio -> necesitaAviso(dominio, hoy))

                // Se agrupan los dominios que necesitan un aviso por cliente
                .collect(Collectors.groupingBy(Dominio::getCliente));

        log.info("Clientes con dominios por avisar: {}", dominiosPorCliente.size());

        /* Se genera un único token por cliente
         * De esta forma si un cliente tiene varios dominios próximos a expirar recibirá un aviso único con todos ellos
         */
        for (Map.Entry<Cliente, List<Dominio>> entrada : dominiosPorCliente.entrySet()) {

            Cliente cliente = entrada.getKey();
            List<Dominio> dominios = entrada.getValue();

            log.info("Procesando cliente {} con {} dominios pendientes", cliente.getNombre(), dominios.size());

            TokenCliente token = tokenService.generarToken(cliente, dominios);

            log.info("Token generado para el cliente {}", cliente.getNombre());

            // Creación de la url de la renovación
            String urlRenovacion = renovacionUrlBuilder.construirUrlConfirmacion(token.getToken());

            ResultadoEnvioEmail resultado = emailService.enviarAvisoRenovacion(cliente, dominios, urlRenovacion);

            if (resultado.enviado()) {

                marcarComoAvisado(dominios, hoy, ahora);

            } else {

                log.error(
                        "No se pudo enviar el aviso de renovación al cliente {}: {}",
                        cliente.getEmail(),
                        resultado.mensajeError()
                );

                erroresEnvio.add(
                        new ErrorEnvioEmail(
                                cliente,
                                dominios,
                                resultado.mensajeError()
                        )
                );
            }
        }

        ResultadoEnvioEmail resultadoInforme = emailService.enviarInformeRenovacion(erroresEnvio);

        if (resultadoInforme.enviado()) {
            log.info("Informe de renovación enviado correctamente al administrador");
        } else {
            log.error("No se pudo enviar el informe al administrador - {}", resultadoInforme.mensajeError());
        }
    }

    /**
     * Determina si un dominio necesita recibir un nuevo aviso
     * <p>
     * Un dominio necesita un aviso cuando:
     * - Se encuentra dentro de alguno de los umbrales configurados.
     * - El umbral correspondiente es diferente al ultimo umbral que ya se notificó
     */
    private boolean necesitaAviso(Dominio dominio, LocalDate hoy) {
        Integer umbral = determinarUmbral(dominio, hoy);

        if (umbral == null) {
            return false;
        }

        return !umbral.equals(dominio.getUltimoUmbralAvisado());
    }

    /**
     * Determina el umbral correspondiente a los días restantes
     * <p>
     * Se selecciona el menor umbral que sea mayor o igual a los días restantes a la expiración
     * <p>
     * Ejemplo con umbrales [30, 15, 5, 1]
     * 27 días -> 30
     * 14 días -> 15
     * 4 días -> 5 ...
     */
    private Integer determinarUmbral(Dominio dominio, LocalDate hoy) {

        long diasRestantes = ChronoUnit.DAYS.between(hoy, dominio.getFechaExpiracion());

        return umbrales.stream().filter(umbral -> umbral >= diasRestantes).min(Integer::compareTo).orElse(null);
    }

    /**
     * Marcar como avisado un dominio
     * Recorre la lista de dominios por parametro , guarda su umbral, cambia el estado a aviso como enviado y guarda
     *
     */
    private void marcarComoAvisado(
            List<Dominio> dominios,
            LocalDate fechaActual,
            LocalDateTime fechaHoraActual) {

        for (Dominio dominio : dominios) {

            var datosAnteriores = historialCambioDominioService.capturar(dominio);

            Integer umbral = determinarUmbral(dominio, fechaActual);

            dominio.setEstado(Estado.AVISO_ENVIADO);
            dominio.setUltimoUmbralAvisado(umbral);
            dominio.setUltimoAviso(fechaActual);
            historialCambioDominioService.registrarCambios(dominio, datosAnteriores);

            HistorialDominio historial = new HistorialDominio();

            historial.setDominio(dominio);
            historial.setTipoEvento(
                    TipoEventoDominio.AVISO_RENOVACION_ENVIADO
            );
            historial.setFecha(fechaHoraActual);
            historial.setDetalle(
                    "Aviso de renovación enviado al cliente"
            );

            historialDominioRepository.save(historial);
        }
    }
}
