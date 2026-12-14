package com.dominiossolunet.service;

import com.dominiossolunet.dto.request.CrearDominioRequest;
import com.dominiossolunet.exception.RecursoNoEncontradoException;
import com.dominiossolunet.model.*;
import com.dominiossolunet.model.enums.EstadoAvisoRenovacion;
import com.dominiossolunet.model.enums.EstadoFacturacion;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.TipoEventoDominio;
import com.dominiossolunet.repository.*;
import jakarta.validation.Valid;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly=true)
public class GestionDominioService {

    private final DominioRepository dominioRepository;
    private final HistorialDominioRepository historialDominioRepository;
    private final TokenDominioRepository tokenDominioRepository;
    private final FacturacionRepository facturacionRepository;
    @Getter
    private final ClienteRepository clienteRepository;

    public GestionDominioService(DominioRepository dominioRepository, HistorialDominioRepository historialDominioRepository,
                                 TokenDominioRepository tokenDominioRepository, FacturacionRepository facturacionRepository, ClienteRepository clienteRepository) {

        this.dominioRepository = dominioRepository;
        this.historialDominioRepository = historialDominioRepository;
        this.tokenDominioRepository = tokenDominioRepository;
        this.facturacionRepository = facturacionRepository;
        this.clienteRepository = clienteRepository;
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
    public void marcarComoRenovado(int idDominio) {

        Dominio dominio = dominioRepository.findById(idDominio).orElseThrow(() -> new RecursoNoEncontradoException("Dominio no encontrado: " + idDominio));

        if (dominio.getEstadoRenovacion() == EstadoRenovacion.RENOVADO) {

            throw new IllegalStateException("El dominio ya está marcado como renovado: " + dominio.getNombreDominio());
        }

        if (dominio.getEstadoRenovacion() == EstadoRenovacion.RECHAZADO) {

            throw new IllegalStateException("El cliente ha rechazado la renovación del dominio: " + dominio.getNombreDominio());
        }

        TokenDominio ultimoTokenDominio = tokenDominioRepository.findFirstByDominioOrderByIdDesc(dominio).orElseThrow(() -> new IllegalStateException("El dominio no tiene ninguna respuesta de renovación: " + dominio.getNombreDominio()));

        if (ultimoTokenDominio.getEstadoAvisoRenovacion() != EstadoAvisoRenovacion.CONFIRMADO) {

            throw new IllegalStateException("El cliente no ha confirmado la renovación del dominio: " + dominio.getNombreDominio());
        }

        /*
         * La renovación se ha realizado realmente en el registrador.
         */
        dominio.setEstadoRenovacion(EstadoRenovacion.RENOVADO);

        /*
         * Guardamos explícitamente el dominio actualizado.
         */
        dominioRepository.save(dominio);

        /*
         * Registramos la operación en el historial.
         */
        HistorialDominio historial = new HistorialDominio();

        historial.setDominio(dominio);
        historial.setTipoEvento(TipoEventoDominio.RENOVACION_REALIZADA);
        historial.setFecha(LocalDateTime.now());
        historial.setDetalle("Renovación realizada en el registrador");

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

        Dominio dominioGuardado = dominioRepository.save(dominio);

        // Crear el registro inicial de facturación
        Facturacion facturacion = new Facturacion();

        facturacion.setDominio(dominioGuardado);
        facturacion.setEstadoFacturacion(
                EstadoFacturacion.PENDIENTE_FACTURAR
        );

        facturacionRepository.save(facturacion);

        return dominioGuardado;
    }

    @Transactional
    public Dominio actualizarDominio(int id, CrearDominioRequest request) {

        Dominio dominio = obtenerDominio(id);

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

        return dominioRepository.save(dominio);
    }
}
