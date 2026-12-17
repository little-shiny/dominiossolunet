package com.dominiossolunet.model;


import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Model Class that represents logs
 */

@Entity
@Table(
        name = "auditoria",
        indexes = {
                @Index(
                        name = "idx_auditoria_entidad",
                        columnList = "entidad, entidad_id"
                ),
                @Index(
                        name = "idx_auditoria_usuario",
                        columnList = "usuario_id"
                ),
                @Index(
                        name = "idx_auditoria_fecha",
                        columnList = "fecha"
                ),
                @Index(
                        name = "idx_auditoria_accion",
                        columnList = "accion"
                )
        }
)
@Getter
@Setter
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String entidad;

    @Column(name = "entidad_id", nullable = false, length = 100)
    private String entidadId;

    @Column(nullable = false, length = 30)
    private String accion;

    @Column(name = "usuario_id", length = 100)
    private String usuarioId;

    @Column(nullable = false, length = 150)
    private String usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "datos_anteriores", columnDefinition = "json")
    private JsonNode datosAnteriores;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "datos_nuevos", columnDefinition = "json")
    private JsonNode datosNuevos;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 45)
    private String ip;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cambios", columnDefinition = "json")
    private JsonNode cambios;
}