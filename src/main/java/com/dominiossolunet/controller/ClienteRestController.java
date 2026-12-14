package com.dominiossolunet.controller;

import com.dominiossolunet.dto.*;
import com.dominiossolunet.dto.request.CrearClienteRequest;
import com.dominiossolunet.model.Cliente;
import com.dominiossolunet.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.dominiossolunet.dto.ClienteDto;
import com.dominiossolunet.dto.response.ClienteCreadoResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
public class ClienteRestController {

    private final ClienteService clienteService;

    public ClienteRestController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping("/list")
    public List<ClienteResumenResponse> listarClientes() {
        return clienteService.obtenerResumenClientes()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @GetMapping("/{id:\\d+}")
    public ClienteDetalleResponse detalleCliente(@PathVariable int id) {
        var cliente = clienteService.obtenerCliente(id);
        var dominios = clienteService.obtenerDominiosCliente(id);

        var dominiosRespuesta = dominios.stream()
                .map(dominio -> new DominioClienteResponse(
                        dominio.getId(),
                        dominio.getNombreDominio(),
                        dominio.getFechaExpiracion(),
                        dominio.getEstado(),
                        dominio.getEstadoRenovacion(),
                        dominio.getRegistrador(),
                        dominio.getUltimoAviso()
                ))
                .toList();

        return new ClienteDetalleResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getEmail(),
                clienteService.contarDominios(dominios),
                clienteService.contarPendientesRenovacion(dominios),
                clienteService.contarRenovados(dominios),
                clienteService.contarRechazados(dominios),
                clienteService.contarPendientesFacturacion(dominios),
                dominiosRespuesta
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteCreadoResponse crearCliente(
            @RequestBody ClienteDto clienteDto
    ) {

        Cliente nuevoCliente = new Cliente();

        nuevoCliente.setNombre(clienteDto.nombre());
        nuevoCliente.setEmail(clienteDto.email());

        Cliente guardado = clienteService.crearCliente(nuevoCliente);

        return new ClienteCreadoResponse(
                guardado.getId(),
                guardado.getNombre(),
                guardado.getEmail()
        );
    }

    /**
     * Metodo Método para modificar clientes desde el front
     * @param id id del cliente a modificar
     * @param clienteDto Datos del cliente que se modifican
     * @return
     */
    @PutMapping("/{id:\\d+}")
    public ClienteCreadoResponse actualizarCliente(
            @PathVariable int id,
            @RequestBody ClienteDto clienteDto
    ) {

        Cliente actualizado = clienteService.actualizarCliente(id, clienteDto);

        return new ClienteCreadoResponse(
                actualizado.getId(),
                actualizado.getNombre(),
                actualizado.getEmail()
        );
    }


    private ClienteResumenResponse convertirARespuesta(ClienteResumen resumen) {
        Cliente cliente = resumen.getCliente();

        return new ClienteResumenResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getEmail(),
                resumen.getTotalDominios(),
                resumen.getPendientesRenovacion(),
                resumen.getRenovados(),
                resumen.getRechazados(),
                resumen.getPendientesFacturacion()
        );
    }
}