package com.dominiossolunet.dto.auditoria;

import com.dominiossolunet.model.Cliente;
import lombok.Data;

@Data
public class ClienteAuditoriaDTO {

    private int id;

    private  String nombre;

    private String email;

    public static ClienteAuditoriaDTO desdeEntidad(Cliente cliente) {

        if (cliente == null) {
            return null;
        }

        ClienteAuditoriaDTO dto = new ClienteAuditoriaDTO();

        dto.setId(cliente.getId());
        dto.setNombre(cliente.getNombre());
        dto.setEmail(cliente.getEmail());

        return dto;
    }
}
