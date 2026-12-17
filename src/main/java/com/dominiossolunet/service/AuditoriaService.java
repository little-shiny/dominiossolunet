package com.dominiossolunet.service;

import com.dominiossolunet.model.Usuario;
import com.dominiossolunet.model.enums.TipoAccion;
import com.dominiossolunet.model.enums.TipoEntidad;
import com.dominiossolunet.model.Auditoria;
import com.dominiossolunet.repository.AuditoriaRepository;
import com.dominiossolunet.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final ObjectMapper objectMapper;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public void registrar(
            TipoEntidad entidad,
            Object entidadId,
            TipoAccion accion,
            Object datosAnteriores,
            Object datosNuevos,
            String descripcion
    ) {

        Auditoria auditoria = new Auditoria();

        auditoria.setEntidad(entidad.name());
        auditoria.setEntidadId(String.valueOf(entidadId));
        auditoria.setAccion(accion.name());
        auditoria.setFecha(LocalDateTime.now());

        Usuario usuarioActual = obtenerUsuario();
        if (usuarioActual != null) {

            auditoria.setUsuarioId(usuarioActual.getId().toString());
            auditoria.setUsuario(usuarioActual.getUsername());

        } else {

            auditoria.setUsuario("SISTEMA");
        }

        JsonNode anterior = convertirJson(datosAnteriores);
        JsonNode nuevo = convertirJson(datosNuevos);

        auditoria.setDatosAnteriores(anterior);
        auditoria.setDatosNuevos(nuevo);

        auditoria.setCambios(
                obtenerCambios(anterior, nuevo)
        );

        auditoria.setDescripcion(descripcion);

        auditoriaRepository.save(auditoria);
    }

    private Usuario obtenerUsuario() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {

            return null;
        }

        return usuarioRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No se ha encontrado el usuario autenticado en la base de datos"
                        )
                );
    }

    private String obtenerIp(HttpServletRequest request) {

        if (request == null) {
            return null;
        }

        String realIp = request.getHeader("X-Real-IP");

        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }

        return request.getRemoteAddr();
    }

    private JsonNode convertirJson(Object objeto) {

        if (objeto == null) {
            return null;
        }

        return objectMapper.valueToTree(objeto);
    }

    private JsonNode obtenerCambios(
            JsonNode anterior,
            JsonNode nuevo
    ) {

        ObjectNode cambios = objectMapper.createObjectNode();

        JsonNode datosAnteriores = anterior != null
                ? anterior
                : objectMapper.createObjectNode();

        JsonNode datosNuevos = nuevo != null
                ? nuevo
                : objectMapper.createObjectNode();

        Set<String> campos = new LinkedHashSet<>();

        datosAnteriores.fieldNames().forEachRemaining(campos::add);
        datosNuevos.fieldNames().forEachRemaining(campos::add);

        for (String campo : campos) {

            JsonNode valorAnterior = datosAnteriores.path(campo);
            JsonNode valorNuevo = datosNuevos.path(campo);

            if (!valorAnterior.equals(valorNuevo)) {

                ObjectNode cambio = objectMapper.createObjectNode();

                cambio.set("anterior", valorAnterior);
                cambio.set("nuevo", valorNuevo);

                cambios.set(campo, cambio);
            }
        }

        return cambios;
    }
}
