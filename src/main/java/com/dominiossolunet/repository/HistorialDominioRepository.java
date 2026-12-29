package com.dominiossolunet.repository;

import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.HistorialDominio;
import com.dominiossolunet.model.enums.TipoEventoDominio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface HistorialDominioRepository
        extends JpaRepository<HistorialDominio, Integer> {

    List<HistorialDominio> findByDominioOrderByFechaDesc(Dominio dominio);

    long countByTipoEventoAndFechaGreaterThanEqualAndFechaLessThan(
            TipoEventoDominio tipoEvento, LocalDateTime desde, LocalDateTime hasta);
}
