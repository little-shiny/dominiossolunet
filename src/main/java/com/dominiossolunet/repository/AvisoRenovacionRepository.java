package com.dominiossolunet.repository;
import com.dominiossolunet.model.AvisoRenovacion;
import com.dominiossolunet.model.enums.EstadoAviso;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
public interface AvisoRenovacionRepository extends JpaRepository<AvisoRenovacion,Integer> {
 Optional<AvisoRenovacion> findByTokenHash(String tokenHash);
 List<AvisoRenovacion> findAllByOrderByFechaCreacionDesc();
 List<AvisoRenovacion> findByFechaCreacionBetweenOrderByFechaCreacionDesc(LocalDateTime desde,LocalDateTime hasta);
 List<AvisoRenovacion> findByEstadoInOrderByFechaCreacionDesc(Collection<EstadoAviso> estados);
 List<AvisoRenovacion> findByClienteIdAndEstadoIn(Integer clienteId,Collection<EstadoAviso> estados);
}