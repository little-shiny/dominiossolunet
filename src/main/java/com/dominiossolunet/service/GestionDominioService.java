package com.dominiossolunet.service;

import com.dominiossolunet.dto.request.CrearDominioRequest;
import com.dominiossolunet.dto.request.RegistrarRenovacionRequest;
import com.dominiossolunet.dto.response.HistorialCambioDominioResponse;
import com.dominiossolunet.exception.RecursoNoEncontradoException;
import com.dominiossolunet.model.*;
import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoFacturacion;
import com.dominiossolunet.model.enums.EstadoAvisoRenovacion;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.TipoEventoDominio;
import com.dominiossolunet.repository.*;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class GestionDominioService {

    private final DominioRepository dominioRepository;
    private final HistorialDominioRepository historialDominioRepository;
    private final TokenDominioRepository tokenDominioRepository;
    private final FacturacionRepository facturacionRepository;
    private final HistorialCambioDominioService historialCambioDominioService;
    @Getter
    private final ClienteRepository clienteRepository;

    public GestionDominioService(DominioRepository dominioRepository, HistorialDominioRepository historialDominioRepository,
                                 TokenDominioRepository tokenDominioRepository, FacturacionRepository facturacionRepository,
                                 ClienteRepository clienteRepository, HistorialCambioDominioService historialCambioDominioService) {

        this.dominioRepository = dominioRepository;
        this.historialDominioRepository = historialDominioRepository;
        this.tokenDominioRepository = tokenDominioRepository;
        this.facturacionRepository = facturacionRepository;
        this.clienteRepository = clienteRepository;
        this.historialCambioDominioService = historialCambioDominioService;
    }

    /**
     * Marca un dominio como renovado en el registrador.
     * <p>
     * Para poder realizar la renovación:
     * - el dominio debe existir
     * - no debe estar ya renovado
     * - no debe estar rechazado
     * - el cliente debe haber confirmado la renovación
     * <p>
     * La renovación se registra en estadoRenovacion y
     * se añade una entrada al historial.
     */
    @Transactional
    public void marcarComoRenovado(
            int idDominio,
            RegistrarRenovacionRequest request
    ) {
        Dominio dominio = dominioRepository.findById(idDominio)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Dominio no encontrado: " + idDominio
                ));
        var datosAnteriores = historialCambioDominioService.capturar(dominio);

        if (dominio.getEstadoRenovacion() == EstadoRenovacion.RENOVADO) {
            throw new IllegalStateException(
                    "El dominio ya está marcado como renovado: " + dominio.getNombreDominio()
            );
        }

        if (dominio.getEstadoRenovacion() == EstadoRenovacion.RECHAZADO && !request.confirmarRenovacionRechazada()
        ) {
            throw new IllegalStateException(
                    "El cliente ha rechazado la renovación. Se necesita confirmación administrativa."
            );
        }

        if (request.nuevaFechaExpiracion().isBefore(request.fechaRenovacion())) {
            throw new IllegalArgumentException(
                    "La nueva fecha de expiración debe ser posterior a la fecha de renovación"
            );
        }

        // Actualizar los datos del dominio
        dominio.setFechaExpiracion(request.nuevaFechaExpiracion());
        dominio.setEstadoRenovacion(EstadoRenovacion.RENOVADO);
        dominio.setEstado(Estado.ACTIVO);

        // Reiniciar el ciclo de avisos
        dominio.setUltimoUmbralAvisado(null);

        dominioRepository.save(dominio);
        historialCambioDominioService.registrarCambios(dominio, datosAnteriores);

        // Registrar el evento en el historial
        HistorialDominio historial = new HistorialDominio();
        historial.setDominio(dominio);
        historial.setTipoEvento(TipoEventoDominio.RENOVACION_REALIZADA);
        historial.setFecha(LocalDateTime.now());

        String detalle = "Renovación realizada en el registrador. Fecha de renovación: "
                + request.fechaRenovacion()
                + ". Nueva fecha de expiración: "
                + request.nuevaFechaExpiracion();

        if (request.nota() != null && !request.nota().isBlank()) {
            detalle += ". Nota: " + request.nota().trim();
        }

        historial.setDetalle(detalle);
        historialDominioRepository.save(historial);
    }

    public List<Dominio> obtenerTodosLosDominios() {
        return dominioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Dominio obtenerDominio(int idDominio) {
        return dominioRepository.findById(idDominio).orElseThrow(() -> new RecursoNoEncontradoException("Dominio no encontrado: " + idDominio));
    }

    @Transactional(readOnly = true)
    public List<HistorialDominio> obtenerHistorial(int idDominio) {

        Dominio dominio = obtenerDominio(idDominio);

        return historialDominioRepository.findByDominioOrderByFechaDesc(dominio);
    }

    @Transactional(readOnly = true)
    public List<HistorialCambioDominioResponse> obtenerHistorialCambios(int idDominio) {
        return historialCambioDominioService.listar(obtenerDominio(idDominio));
    }

    @Transactional(readOnly = true)
    public Optional<Facturacion> obtenerFacturacion(int idDominio) {

        Dominio dominio = obtenerDominio(idDominio);

        return facturacionRepository.findByDominio(dominio);
    }

    @Transactional(readOnly = true)
    public boolean puedeMarcarComoRenovado(int idDominio) {

        Dominio dominio = dominioRepository.findById(idDominio).orElseThrow(() -> new RecursoNoEncontradoException("Dominio no encontrado: " + idDominio));

        if (dominio.getEstadoRenovacion() == EstadoRenovacion.RENOVADO) {
            return false;
        }

        if (dominio.getEstadoRenovacion() == EstadoRenovacion.RECHAZADO) {
            return false;
        }

        Optional<TokenDominio> ultimoToken = tokenDominioRepository.findFirstByDominioOrderByIdDesc(dominio);

        return ultimoToken.isPresent() && ultimoToken.get().getEstadoAvisoRenovacion() == EstadoAvisoRenovacion.CONFIRMADO;
    }

    @Transactional
    public Dominio crearDominio(CrearDominioRequest request) {

        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Cliente no encontrado: " + request.clienteId()
                        )
                );

        String nombreDominio = request.nombreDominio()
                .trim()
                .toLowerCase();

        if (dominioRepository.existsByNombreDominioIgnoreCase(nombreDominio)) {
            throw new IllegalArgumentException(
                    "Este dominio ya está registrado"
            );
        }

        Dominio dominio = new Dominio();

        dominio.setNombreDominio(nombreDominio);

        dominio.setCliente(cliente);
        dominio.setEstado(request.estado());
        dominio.setEstadoRenovacion(
                request.estadoRenovacion() != null
                        ? request.estadoRenovacion()
                        : EstadoRenovacion.SIN_RENOVACION
        );
        dominio.setFechaExpiracion(request.fechaExpiracion());
        dominio.setRegistrador(request.registrador());

        Dominio creado = dominioRepository.save(dominio);
        historialCambioDominioService.registrarCambios(creado, java.util.Map.of());
        return creado;
    }

    @Transactional
    public Dominio actualizarDominio(int id, CrearDominioRequest request) {

        Dominio dominio = obtenerDominio(id);
        var datosAnteriores = historialCambioDominioService.capturar(dominio);

        String nombreDominio = request.nombreDominio()
                .trim()
                .toLowerCase();

        boolean nombreDuplicado = dominioRepository.findAll()
                .stream()
                .anyMatch(d ->
                        d.getId() != id &&
                                d.getNombreDominio().equalsIgnoreCase(nombreDominio)
                );

        if (nombreDuplicado) {
            throw new IllegalArgumentException(
                    "Este dominio ya está registrado"
            );
        }

        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Cliente no encontrado: " + request.clienteId()
                        )
                );

        dominio.setNombreDominio(nombreDominio);
        dominio.setCliente(cliente);
        dominio.setEstado(request.estado());
        dominio.setEstadoRenovacion(request.estadoRenovacion());
        dominio.setFechaExpiracion(request.fechaExpiracion());
        dominio.setRegistrador(request.registrador());

        Dominio actualizado = dominioRepository.save(dominio);
        historialCambioDominioService.registrarCambios(actualizado, datosAnteriores);
        return actualizado;
    }

    @Transactional
    public void actualizarEstado(int id, Estado estado, EstadoRenovacion estadoRenovacion,
                                 EstadoFacturacion estadoFacturacion) {
        Dominio dominio = obtenerDominio(id);
        var datosAnteriores = historialCambioDominioService.capturar(dominio);
        if (estado != null) dominio.setEstado(estado);
        if (estadoRenovacion != null) dominio.setEstadoRenovacion(estadoRenovacion);
        if (estadoFacturacion != null) {
            Facturacion ultima = facturacionRepository
                    .findFirstByDominioOrderByFechaFacturaDescIdDesc(dominio)
                    .orElseThrow(() -> new IllegalStateException("El dominio no tiene facturaciones registradas"));
            var estadoFacturacionAnterior = ultima.getEstadoFacturacion();
            ultima.setEstadoFacturacion(estadoFacturacion);
            facturacionRepository.save(ultima);
            historialCambioDominioService.registrarCambio(dominio, "estadoFacturacion", estadoFacturacionAnterior, estadoFacturacion);
        }
        dominioRepository.save(dominio);
        historialCambioDominioService.registrarCambios(dominio, datosAnteriores);
    }
}
