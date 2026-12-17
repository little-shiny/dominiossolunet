package com.dominiossolunet.repository;

import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.enums.Estado;
import com.dominiossolunet.model.enums.EstadoRenovacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DominioRepository extends JpaRepository<Dominio, Integer> {

    /**
     * Método que genera una lista con los dominios según el estado elegido y la fecha de expiración
     */
    List<Dominio> findByEstadoInAndFechaExpiracionLessThanEqual(List<Estado> estados, LocalDate fecha);

    boolean existsByNombreDominioIgnoreCase(String nombreDominio);

    // Dominios pendientes de renovación
    List<Dominio> findByEstadoRenovacionOrderByFechaExpiracionAsc(
            EstadoRenovacion estadoRenovacion
    );

    // Dominios próximos a expirar
    List<Dominio> findByFechaExpiracionBetweenOrderByFechaExpiracionAsc(
            LocalDate inicio,
            LocalDate fin
    );

}
