package com.dominiossolunet.model;

import com.dominiossolunet.model.enums.EstadoRespuestaAviso;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Getter @Setter
@Table(name="avisos_renovacion_dominios",uniqueConstraints=@UniqueConstraint(name="uk_aviso_dominio",columnNames={"aviso_id","dominio_id"}))
public class AvisoRenovacionDominio {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Integer id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="aviso_id",nullable=false) private AvisoRenovacion aviso;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="dominio_id",nullable=false) private Dominio dominio;
 private Integer umbral;\n @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private EstadoRespuestaAviso respuesta=EstadoRespuestaAviso.PENDIENTE;
 @Column(name="fecha_respuesta") private LocalDateTime fechaRespuesta;
}