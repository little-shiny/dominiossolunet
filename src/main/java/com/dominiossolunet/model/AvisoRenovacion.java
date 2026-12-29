package com.dominiossolunet.model;

import com.dominiossolunet.model.enums.EstadoAviso;
import com.dominiossolunet.model.enums.TipoAviso;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity @Getter @Setter
@Table(name="avisos_renovacion", indexes={
 @Index(name="idx_aviso_token_hash", columnList="token_hash", unique=true),
 @Index(name="idx_aviso_cliente_fecha", columnList="cliente_id,fecha_creacion")
})
public class AvisoRenovacion {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Integer id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="cliente_id",nullable=false) private Cliente cliente;
 @Column(name="email_destino",nullable=false,length=320) private String emailDestino;
 @Column(name="token_hash",nullable=false,unique=true,length=64) private String tokenHash;
 @Column(name="fecha_creacion",nullable=false) private LocalDateTime fechaCreacion;
 @Column(name="fecha_envio") private LocalDateTime fechaEnvio;
 @Column(name="fecha_expiracion_token",nullable=false) private LocalDateTime fechaExpiracionToken;
 @Column(name="fecha_respuesta") private LocalDateTime fechaRespuesta;
 private Integer umbral;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private TipoAviso tipo=TipoAviso.AUTOMATICO;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private EstadoAviso estado=EstadoAviso.PENDIENTE_ENVIO;
 @Column(name="mensaje_error",length=2000) private String mensajeError;
 @OneToMany(mappedBy="aviso",cascade=CascadeType.ALL,orphanRemoval=true) private List<AvisoRenovacionDominio> dominios=new ArrayList<>();
}