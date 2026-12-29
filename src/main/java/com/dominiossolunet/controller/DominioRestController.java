package com.dominiossolunet.controller;

import com.dominiossolunet.dto.request.RegistrarRenovacionRequest;
import com.dominiossolunet.dto.request.ActualizarEstadoDominioRequest;
import com.dominiossolunet.dto.request.CrearDominioRequest;
import com.dominiossolunet.dto.response.DominioDetalleResponse;
import com.dominiossolunet.dto.response.DominioResumenResponse;
import com.dominiossolunet.dto.response.FacturacionResponse;
import com.dominiossolunet.dto.response.HistorialDominioResponse;
import com.dominiossolunet.dto.response.HistorialCambioDominioResponse;
import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoFacturacion;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.Registrador;
import com.dominiossolunet.service.FacturacionService;
import com.dominiossolunet.service.GestionDominioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.dominiossolunet.dto.request.RegistrarFacturacionRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/dominios")
public class DominioRestController {

    private final GestionDominioService gestionDominioService;
    private final FacturacionService facturacionService;

    public DominioRestController(GestionDominioService gestionDominioService, FacturacionService facturacionService) {
        this.gestionDominioService = gestionDominioService;
        this.facturacionService = facturacionService;
    }

    @GetMapping
    public List<DominioResumenResponse> listarDominios(@RequestParam(required = false) String busqueda, @RequestParam(required = false) Integer clienteId, @RequestParam(required = false) Estado estado, @RequestParam(required = false) EstadoRenovacion estadoRenovacion, @RequestParam(required = false) Registrador registrador, @RequestParam(required = false) String expiracion) {
        LocalDate hoy = LocalDate.now();
        String texto = busqueda == null ? "" : busqueda.trim().toLowerCase(Locale.ROOT);

        return gestionDominioService.obtenerTodosLosDominios().stream().filter(d ->
                        texto.isBlank() || d.getNombreDominio().toLowerCase(Locale.ROOT).contains(texto) ||
                                d.getCliente().getNombre().toLowerCase(Locale.ROOT).contains(texto) ||
                                d.getCliente().getEmail().toLowerCase(Locale.ROOT).contains(texto))
                .filter(d -> clienteId == null || d.getCliente().getId() == clienteId)
                .filter(d -> estado == null || d.getEstado() == estado)
                .filter(d -> estadoRenovacion == null || d.getEstadoRenovacion() == estadoRenovacion)
                .filter(d -> registrador == null || d.getRegistrador() == registrador)
                .filter(d -> cumpleFiltroExpiracion(d, expiracion, hoy))
                .map(this::convertirARespuesta).toList();
    }

    @GetMapping("/{id}")
    public DominioDetalleResponse detalleDominio(@PathVariable int id) {
        Dominio dominio = gestionDominioService.obtenerDominio(id);

        List<FacturacionResponse> facturaciones =
                facturacionService.obtenerFacturaciones(id)
                        .stream()
                        .map(f -> {

                            Integer periodicidad = f.getPeriodicidadMeses();

                            LocalDate proxima = periodicidad != null && periodicidad > 0
                                    && f.getFechaFactura() != null
                                    ? f.getFechaFactura().plusMonths(periodicidad)
                                    : null;

                            return new FacturacionResponse(
                                    f.getId(),
                                    f.getFechaFactura(),
                                    periodicidad,
                                    proxima,
                                    f.getNota()
                            );
                        })
                        .toList();

        List<HistorialDominioResponse> historial = gestionDominioService.obtenerHistorial(id)
                .stream().map(evento -> new HistorialDominioResponse(
                        evento.getId(),
                        evento.getTipoEvento(), evento.getFecha(),
                        evento.getDetalle())).toList();

        return new DominioDetalleResponse(dominio.getId(), dominio.getNombreDominio(), dominio.getCliente().getId(), dominio.getCliente().getNombre(), dominio.getCliente().getEmail(), dominio.getFechaExpiracion(), dominio.getEstado(), dominio.getEstadoRenovacion(), dominio.getRegistrador(), dominio.getUltimoAviso(), facturaciones, gestionDominioService.puedeMarcarComoRenovado(id), historial);
    }

    @GetMapping("/{id}/historial-cambios")
    public List<HistorialCambioDominioResponse> historialCambios(@PathVariable int id) {
        return gestionDominioService.obtenerHistorialCambios(id);
    }

    @PostMapping("/{id}/renovar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarComoRenovado(
            @PathVariable int id,
            @Valid @RequestBody RegistrarRenovacionRequest request
    ) {
        gestionDominioService.marcarComoRenovado(id, request);
    }

    @PatchMapping("/{id}/estado")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarEstado(@PathVariable int id, @RequestBody ActualizarEstadoDominioRequest request) {
        if (request.estado() == null && request.estadoRenovacion() == null && request.estadoFacturacion() == null) {
            throw new IllegalArgumentException("Debes indicar al menos un estado");
        }
        gestionDominioService.actualizarEstado(id, request.estado(), request.estadoRenovacion(), request.estadoFacturacion());
    }

    @PostMapping("/{id}/facturar")
    public ResponseEntity<FacturacionResponse> registrarFacturacion(
            @PathVariable int id,
            @Valid @RequestBody RegistrarFacturacionRequest request
    ) {

        var facturacion = facturacionService.registrarFacturacion(id, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new FacturacionResponse(
                        facturacion.getId(),
                        facturacion.getFechaFactura(),
                        facturacion.getPeriodicidadMeses(),
                        facturacion.getFechaFactura().plusMonths(
                                facturacion.getPeriodicidadMeses()
                        ),
                        facturacion.getNota()
                )
        );
    }

    @GetMapping("/{id}/facturaciones")
    public List<FacturacionResponse> obtenerFacturaciones(
            @PathVariable int id
    ) {

        return facturacionService.obtenerFacturaciones(id)
                .stream()
                .map(f -> new FacturacionResponse(
                        f.getId(),
                        f.getFechaFactura(),
                        f.getPeriodicidadMeses(),
                        f.getFechaFactura().plusMonths(f.getPeriodicidadMeses()),
                        f.getNota()
                ))
                .toList();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarDominio(
            @PathVariable int id,
            @Valid @RequestBody CrearDominioRequest request
    ) {
        gestionDominioService.actualizarDominio(id, request);
    }

    private boolean cumpleFiltroExpiracion(
            Dominio dominio,
            String expiracion,
            LocalDate hoy
    ) {
        if (expiracion == null || expiracion.isBlank()) {
            return true;
        }

        LocalDate fecha = dominio.getFechaExpiracion();

        if (fecha == null) {
            return false;
        }

        return switch (expiracion) {
            case "7" -> !fecha.isBefore(hoy)
                    && !fecha.isAfter(hoy.plusDays(7));

            case "30" -> !fecha.isBefore(hoy)
                    && !fecha.isAfter(hoy.plusDays(30));

            case "expirados" -> fecha.isBefore(hoy);

            default -> true;
        };
    }

    private DominioResumenResponse convertirARespuesta(Dominio dominio) {

        List<FacturacionResponse> facturaciones =
                facturacionService.obtenerFacturaciones(dominio.getId())
                        .stream()
                        .map(f -> {
                            Integer periodicidad = f.getPeriodicidadMeses();

                            LocalDate proxima = periodicidad != null && periodicidad > 0
                                    && f.getFechaFactura() != null
                                    ? f.getFechaFactura().plusMonths(periodicidad)
                                    : null;

                            return new FacturacionResponse(
                                    f.getId(),
                                    f.getFechaFactura(),
                                    periodicidad,
                                    proxima,
                                    f.getNota()
                            );
                        })
                        .toList();

        // Última facturación
        var facturacionesEntidad =
                facturacionService.obtenerFacturaciones(dominio.getId());

        var ultima = facturacionesEntidad.stream()
                .findFirst()
                .orElse(null);

        LocalDate ultimaFacturacion = ultima != null
                ? ultima.getFechaFactura()
                : null;

        LocalDate proximaFacturacion = ultima != null
                && ultima.getPeriodicidadMeses() != null
                && ultima.getPeriodicidadMeses() > 0
                && ultima.getFechaFactura() != null
                ? ultima.getFechaFactura().plusMonths(ultima.getPeriodicidadMeses())
                : null;

        EstadoFacturacion estadoFacturacion = ultima != null
                ? ultima.getEstadoFacturacion()
                : null;

        boolean pendienteFacturacion = proximaFacturacion == null
                || !proximaFacturacion.isAfter(LocalDate.now());

        return new DominioResumenResponse(
                dominio.getId(),
                dominio.getNombreDominio(),
                dominio.getCliente().getId(),
                dominio.getCliente().getNombre(),
                dominio.getCliente().getEmail(),
                dominio.getFechaExpiracion(),
                dominio.getEstado(),
                dominio.getEstadoRenovacion(),
                dominio.getRegistrador(),
                dominio.getUltimoAviso(),
                gestionDominioService.puedeMarcarComoRenovado(dominio.getId()),
                ultimaFacturacion,
                proximaFacturacion,
                estadoFacturacion,
                pendienteFacturacion
        );
    }
}
