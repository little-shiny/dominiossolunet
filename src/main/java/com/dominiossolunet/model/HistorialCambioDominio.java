package com.dominiossolunet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "historial_cambio_dominio", indexes = {
        @Index(name = "idx_historial_cambio_dominio_fecha", columnList = "dominio_id, fecha")
})
public class HistorialCambioDominio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dominio_id", nullable = false)
    private Dominio dominio;

    @Column(nullable = false, length = 100)
    private String campo;

    @Column(name = "valor_anterior", length = 2000)
    private String valorAnterior;

    @Column(name = "valor_nuevo", length = 2000)
    private String valorNuevo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 150)
    private String usuario;
}
