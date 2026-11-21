package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Comision;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface ComisionRepository extends JpaRepository<Comision, Integer>, JpaSpecificationExecutor<Comision> {

    @EntityGraph(attributePaths = {
            "operacion", "alquiler", "agente",
            "operacion.cliente", "operacion.propiedad",
            "alquiler.cliente", "alquiler.propiedad"
    })
    Optional<Comision> findById(Integer id);

    @EntityGraph(attributePaths = {
            "operacion", "alquiler", "agente",
            "operacion.cliente", "operacion.propiedad",
            "alquiler.cliente", "alquiler.propiedad"
    })
    Page<Comision> findAll(Specification<Comision> spec, Pageable pageable);

    Optional<Comision> findByOperacionId(Integer operacionId);

    Optional<Comision> findByAlquilerId(Integer alquilerId);

    boolean existsByOperacionId(Integer operacionId);

    boolean existsByAlquilerId(Integer alquilerId);

    List<Comision> findByAgenteId(Integer agenteId);

    @Query("SELECT COALESCE(SUM(c.montoComision), 0) FROM Comision c WHERE c.estado = :estado AND c.moneda = :moneda")
    BigDecimal sumByEstadoAndMoneda(@Param("estado") String estado, @Param("moneda") String moneda);

    @Query("SELECT COALESCE(SUM(c.montoComision), 0) FROM Comision c WHERE c.estado = :estado AND c.moneda = :moneda AND c.agente.id = :agenteId")
    BigDecimal sumByEstadoAndMonedaAndAgente(@Param("estado") String estado, @Param("moneda") String moneda, @Param("agenteId") Integer agenteId);

    @Query("SELECT COALESCE(SUM(c.montoComision), 0) FROM Comision c WHERE c.estado != 'Cancelada' AND c.moneda = :moneda AND c.agente.id = :agenteId")
    BigDecimal sumGeneradasByMonedaAndAgente(@Param("moneda") String moneda, @Param("agenteId") Integer agenteId);

    @Query("SELECT c FROM Comision c JOIN FETCH c.agente LEFT JOIN FETCH c.operacion LEFT JOIN FETCH c.alquiler WHERE c.agente.id = :agenteId ORDER BY c.fechaCalculo DESC")
    List<Comision> findTopRecentByAgenteIdOrderByFechaCalculoDesc(@Param("agenteId") Integer agenteId, Pageable pageable);
}
