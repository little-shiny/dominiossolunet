package com.dominiossolunet.service;

import com.dominiossolunet.dto.response.HistorialCambioDominioResponse;
import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.HistorialCambioDominio;
import com.dominiossolunet.repository.HistorialCambioDominioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class HistorialCambioDominioService {

    private final HistorialCambioDominioRepository repository;

    public HistorialCambioDominioService(HistorialCambioDominioRepository repository) {
        this.repository = repository;
    }

    public Map<String, String> capturar(Dominio dominio) {
        Map<String, String> valores = new LinkedHashMap<>();
        valores.put("nombreDominio", dominio.getNombreDominio());
        valores.put("cliente", dominio.getCliente() == null ? null : dominio.getCliente().getId() + " - " + dominio.getCliente().getNombre());
        valores.put("estado", texto(dominio.getEstado()));
        valores.put("estadoRenovacion", texto(dominio.getEstadoRenovacion()));
        valores.put("fechaExpiracion", texto(dominio.getFechaExpiracion()));
        valores.put("registrador", texto(dominio.getRegistrador()));
        valores.put("ultimoAviso", texto(dominio.getUltimoAviso()));
        valores.put("ultimoUmbralAvisado", texto(dominio.getUltimoUmbralAvisado()));
        return valores;
    }

    @Transactional
    public void registrarCambios(Dominio dominio, Map<String, String> anteriores) {
        Map<String, String> actuales = capturar(dominio);
        LocalDateTime fecha = LocalDateTime.now();
        String usuario = usuarioActual();
        List<HistorialCambioDominio> cambios = actuales.entrySet().stream()
                .filter(entrada -> !Objects.equals(anteriores.get(entrada.getKey()), entrada.getValue()))
                .map(entrada -> crearCambio(dominio, entrada.getKey(), anteriores.get(entrada.getKey()), entrada.getValue(), fecha, usuario))
                .toList();
        if (!cambios.isEmpty()) repository.saveAll(cambios);
    }

    @Transactional
    public void registrarCambio(Dominio dominio, String campo, Object anterior, Object nuevo) {
        String valorAnterior = texto(anterior);
        String valorNuevo = texto(nuevo);
        if (Objects.equals(valorAnterior, valorNuevo)) return;
        repository.save(crearCambio(dominio, campo, valorAnterior, valorNuevo, LocalDateTime.now(), usuarioActual()));
    }

    @Transactional(readOnly = true)
    public List<HistorialCambioDominioResponse> listar(Dominio dominio) {
        return repository.findByDominioOrderByFechaDescIdDesc(dominio).stream()
                .map(cambio -> new HistorialCambioDominioResponse(cambio.getId(), cambio.getCampo(),
                        cambio.getValorAnterior(), cambio.getValorNuevo(), cambio.getFecha(), cambio.getUsuario()))
                .toList();
    }

    private HistorialCambioDominio crearCambio(Dominio dominio, String campo, String anterior, String nuevo,
                                                LocalDateTime fecha, String usuario) {
        HistorialCambioDominio cambio = new HistorialCambioDominio();
        cambio.setDominio(dominio);
        cambio.setCampo(campo);
        cambio.setValorAnterior(anterior);
        cambio.setValorNuevo(nuevo);
        cambio.setFecha(fecha);
        cambio.setUsuario(usuario);
        return cambio;
    }

    private String usuarioActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())
                ? "sistema" : authentication.getName();
    }

    private String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }
}
