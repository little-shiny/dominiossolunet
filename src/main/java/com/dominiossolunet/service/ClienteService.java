package com.dominiossolunet.service;

import com.dominiossolunet.dto.ClienteDto;
import com.dominiossolunet.dto.ClienteResumen;
import com.dominiossolunet.exception.RecursoNoEncontradoException;
import com.dominiossolunet.model.Cliente;
import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.Facturacion;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.repository.ClienteRepository;
import com.dominiossolunet.repository.DominioRepository;
import com.dominiossolunet.repository.FacturacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final DominioRepository dominioRepository;
    private final FacturacionRepository facturacionRepository;

    public ClienteService(
            ClienteRepository clienteRepository,
            DominioRepository dominioRepository,
            FacturacionRepository facturacionRepository) {

        this.clienteRepository = clienteRepository;
        this.dominioRepository = dominioRepository;
        this.facturacionRepository = facturacionRepository;
    }


    @Transactional
    public Cliente crearCliente(Cliente clienteNuevo) {

        if (clienteNuevo.getNombre() == null ||
                clienteNuevo.getNombre().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del cliente es obligatorio"
            );
        }

        if (clienteNuevo.getEmail() == null ||
                clienteNuevo.getEmail().isBlank()) {
            throw new IllegalArgumentException(
                    "El email del cliente es obligatorio"
            );
        }

        Cliente cliente = new Cliente();

        cliente.setNombre(
                clienteNuevo.getNombre().trim().toUpperCase()
        );

        cliente.setEmail(
                clienteNuevo.getEmail().trim().toLowerCase()
        );

        return clienteRepository.save(cliente);
    }


    /**
     * Obtiene todos los clientes junto con las estadísticas
     * necesarias para la pantalla de gestión
     * No utiliza cliente.getDominios(), evitando depender
     * de la carga LAZY de la relación.
     */
    @Transactional(readOnly = true)
    public List<ClienteResumen> obtenerResumenClientes() {

        List<Cliente> clientes = clienteRepository.findAll();
        List<Dominio> dominios = dominioRepository.findAll();
        List<Facturacion> facturaciones = facturacionRepository.findAll();

        return clientes.stream()
                .map(cliente -> crearResumen(
                        cliente,
                        dominios,
                        facturaciones))
                .toList();
    }

    /**
     * Actualiza un cliente existente
     * @param id id del cliente
     * @param clienteDto datos a modificar del cliente
     * @return cliente con cambiso realizados
     */
    @Transactional
    public Cliente actualizarCliente(int id, ClienteDto clienteDto) {

        Cliente cliente = obtenerCliente(id);

        if (clienteDto.nombre() == null || clienteDto.nombre().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del cliente es obligatorio"
            );
        }

        if (clienteDto.email() == null || clienteDto.email().isBlank()) {
            throw new IllegalArgumentException(
                    "El email del cliente es obligatorio"
            );
        }

        cliente.setNombre(
                clienteDto.nombre().trim().toUpperCase()
        );

        cliente.setEmail(
                clienteDto.email().trim().toLowerCase()
        );

        return clienteRepository.save(cliente);
    }

    private ClienteResumen crearResumen(
            Cliente cliente,
            List<Dominio> dominios,
            List<Facturacion> facturaciones) {

        List<Dominio> dominiosCliente = dominios.stream()
                .filter(dominio ->
                        dominio.getCliente() != null
                                && dominio.getCliente().getId() == cliente.getId())
                .toList();

        long totalDominios = dominiosCliente.size();

        long pendientesRenovacion = dominiosCliente.stream()
                .filter(dominio ->
                        dominio.getEstadoRenovacion()
                                == EstadoRenovacion.PENDIENTE_RENOVACION)
                .count();

        long renovados = dominiosCliente.stream()
                .filter(dominio ->
                        dominio.getEstadoRenovacion()
                                == EstadoRenovacion.RENOVADO)
                .count();

        long rechazados = dominiosCliente.stream()
                .filter(dominio ->
                        dominio.getEstadoRenovacion()
                                == EstadoRenovacion.RECHAZADO)
                .count();

        long pendientesFacturacion = dominiosCliente.stream()
                .filter(dominio ->
                        tieneFacturacionPendiente(
                                dominio,
                                facturaciones))
                .count();

        return new ClienteResumen(
                cliente,
                totalDominios,
                pendientesRenovacion,
                renovados,
                rechazados,
                pendientesFacturacion);
    }

    private boolean tieneFacturacionPendiente(
            Dominio dominio,
            List<Facturacion> facturaciones) {

        // Obtener las facturaciones válidas del dominio
        List<Facturacion> facturacionesDominio = facturaciones.stream()
                .filter(f -> f.getDominio() != null)
                .filter(f -> f.getDominio().getId() == dominio.getId())
                .filter(f -> f.getFechaFactura() != null)
                .toList();

        // Si nunca se ha facturado, está pendiente
        if (facturacionesDominio.isEmpty()) {
            return true;
        }

        // Obtener la última facturación
        Facturacion ultimaFacturacion = facturacionesDominio.stream()
                .max(Comparator.comparing(Facturacion::getFechaFactura))
                .orElseThrow();

        Integer periodicidad = ultimaFacturacion.getPeriodicidadMeses();

        // Sin periodicidad válida no podemos calcular la siguiente factura
        if (periodicidad == null || periodicidad <= 0) {
            return false;
        }

        // Calcular siguiente facturación
        LocalDate proximaFacturacion = ultimaFacturacion
                .getFechaFactura()
                .plusMonths(periodicidad);

        return !proximaFacturacion.isAfter(LocalDate.now());
    }

    @Transactional(readOnly = true)
    public Cliente obtenerCliente(int idCliente) {

        return clienteRepository.findById(idCliente)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Cliente no encontrado: " + idCliente));
    }

    @Transactional(readOnly = true)
    public List<Dominio> obtenerDominiosCliente(int idCliente) {

        return dominioRepository.findAll()
                .stream()
                .filter(dominio ->
                        dominio.getCliente() != null
                                && dominio.getCliente().getId() == idCliente)
                .toList();
    }

    public long contarDominios(List<Dominio> dominios) {
        return dominios.size();
    }

    public long contarPendientesRenovacion(List<Dominio> dominios) {
        return dominios.stream()
                .filter(dominio ->
                        dominio.getEstadoRenovacion()
                                == EstadoRenovacion.PENDIENTE_RENOVACION)
                .count();
    }

    public long contarRenovados(List<Dominio> dominios) {
        return dominios.stream()
                .filter(dominio ->
                        dominio.getEstadoRenovacion()
                                == EstadoRenovacion.RENOVADO)
                .count();
    }

    public long contarRechazados(List<Dominio> dominios) {
        return dominios.stream()
                .filter(dominio ->
                        dominio.getEstadoRenovacion()
                                == EstadoRenovacion.RECHAZADO)
                .count();
    }

    @Transactional(readOnly = true)
    public long contarPendientesFacturacion(
            List<Dominio> dominios) {

        List<Facturacion> facturaciones =
                facturacionRepository.findAll();

        return dominios.stream()
                .filter(dominio ->
                        tieneFacturacionPendiente(
                                dominio,
                                facturaciones))
                .count();
    }
}