package com.dominiossolunet.service;

import com.dominiossolunet.dto.request.RegistrarFacturacionRequest;
import com.dominiossolunet.exception.RecursoNoEncontradoException;
import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.Facturacion;
import com.dominiossolunet.model.HistorialDominio;
import com.dominiossolunet.model.enums.EstadoFacturacion;
import com.dominiossolunet.model.enums.TipoEventoDominio;
import com.dominiossolunet.repository.DominioRepository;
import com.dominiossolunet.repository.FacturacionRepository;
import com.dominiossolunet.repository.HistorialDominioRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class FacturacionService {

    private final DominioRepository dominioRepository;
    private final FacturacionRepository facturacionRepository;
    private final HistorialDominioRepository historialDominioRepository;

    public FacturacionService(DominioRepository dominioRepository, FacturacionRepository facturacionRepository, HistorialDominioRepository historialDominioRepository) {
        this.dominioRepository = dominioRepository;
        this.facturacionRepository = facturacionRepository;
        this.historialDominioRepository = historialDominioRepository;
    }

    @Transactional
    public Facturacion registrarFacturacion(int idDominio, RegistrarFacturacionRequest request) {

        Dominio dominio = dominioRepository.findById(idDominio).orElseThrow(() -> new RecursoNoEncontradoException("Dominio no encontrado: " + idDominio));

        Facturacion facturacion = new Facturacion();

        facturacion.setDominio(dominio);
        facturacion.setFechaFactura(request.fechaFactura());
        facturacion.setPeriodicidadMeses(request.periodicidadMeses());
        facturacion.setNota(request.nota());

        Facturacion guardada = facturacionRepository.save(facturacion);

        HistorialDominio historial = new HistorialDominio();
        historial.setDominio(dominio);
        historial.setTipoEvento(TipoEventoDominio.FACTURACION_REALIZADA);
        historial.setFecha(LocalDateTime.now());
        historial.setDetalle("Facturación registrada. Fecha: " + request.fechaFactura() + ". Periodicidad: " + request.periodicidadMeses() + " meses.");

        historialDominioRepository.save(historial);

        return guardada;
    }

    @Transactional(readOnly = true)
    public List<Facturacion> obtenerFacturaciones(int idDominio) {

        Dominio dominio = dominioRepository.findById(idDominio).orElseThrow(() -> new RecursoNoEncontradoException("Dominio no encontrado: " + idDominio));

        return facturacionRepository.findByDominioOrderByFechaFacturaDesc(dominio);
    }
}
