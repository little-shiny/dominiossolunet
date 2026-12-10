package com.dominiossolunet.controller;

import com.dominiossolunet.dto.*;
import com.dominiossolunet.dto.request.CrearClienteRequest;
import com.dominiossolunet.model.Cliente;
import com.dominiossolunet.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

//    @GetMapping("/create")
//    public void crearCliente(String nombre, String email){
//        Cliente nuevoCliente = new Cliente();
//
//        nuevoCliente.setNombre(nombre);
//        nuevoCliente.setEmail(email);
//
//        clienteService.crearCliente(nuevoCliente);
//    }

    @PostMapping
    public ResponseEntity<Integer> crearCliente(
            @Valid @RequestBody CrearClienteRequest request) {

        Cliente cliente = clienteService.crearCliente(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(cliente.getId());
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