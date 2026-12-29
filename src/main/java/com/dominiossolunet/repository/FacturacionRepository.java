package com.dominiossolunet.repository;

import com.dominiossolunet.model.Dominio;
import com.dominiossolunet.model.Facturacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacturacionRepository extends JpaRepository<Facturacion, Integer> {

    List<Facturacion> findByDominioOrderByFechaFacturaDesc(Dominio dominio);

    Optional<Facturacion> findByDominio(Dominio dominio);

    Optional<Facturacion> findFirstByDominioOrderByFechaFacturaDescIdDesc(Dominio dominio);
}
