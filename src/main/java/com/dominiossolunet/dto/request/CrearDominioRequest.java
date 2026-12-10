
package com.dominiossolunet.dto.request;

import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.Registrador;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CrearDominioRequest(

        @NotBlank(message = "El nombre del dominio es obligatorio")
        @Size(max = 255)
        String nombreDominio,

        @NotNull(message = "Debes seleccionar un cliente")
        Integer clienteId,

        @NotNull(message = "El estado es obligatorio")
        Estado estado,

        EstadoRenovacion estadoRenovacion,

        LocalDate fechaExpiracion,

        @NotNull(message = "Debes seleccionar un registrador")
        Registrador registrador

) {}
