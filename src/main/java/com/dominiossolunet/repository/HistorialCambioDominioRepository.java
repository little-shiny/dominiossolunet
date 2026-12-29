package com.dominiossolunet.repository;

import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.HistorialCambioDominio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialCambioDominioRepository extends JpaRepository<HistorialCambioDominio, Long> {
    List<HistorialCambioDominio> findByDominioOrderByFechaDescIdDesc(Dominio dominio);
}
