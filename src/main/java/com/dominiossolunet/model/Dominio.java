package com.dominiossolunet.model;

import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import com.dominiossolunet.model.enums.Registrador;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Entity
public class Dominio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NotNull
    private int id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Estado estado;

    @Enumerated(EnumType.STRING)
    private EstadoRenovacion estadoRenovacion;

    private LocalDate fechaExpiracion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @NotNull
    private String nombreDominio;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Registrador registrador;

    // dice cuando fue el último envio y se usa para detectar si hay algún error en el cron.
    private LocalDate ultimoAviso;

    // evita reenviar un umbral mas de dos veces SOLO DEBUG
    private Integer ultimoUmbralAvisado;

    @OneToMany(mappedBy = "dominio", cascade = CascadeType.ALL)
    private List<Facturacion> facturaciones;

    public Dominio() {
    }

}
