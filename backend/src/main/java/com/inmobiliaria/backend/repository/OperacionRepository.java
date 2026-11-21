package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Operacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface OperacionRepository extends JpaRepository<Operacion, Integer>, JpaSpecificationExecutor<Operacion> {

    @EntityGraph(attributePaths = {"cliente", "propiedad", "agente"})
    Optional<Operacion> findById(Integer id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT o FROM Operacion o WHERE o.id = :id")
    Optional<Operacion> findByIdWithLock(@org.springframework.data.repository.query.Param("id") Integer id);

    @EntityGraph(attributePaths = {"cliente", "propiedad", "agente"})
    Page<Operacion> findAll(Specification<Operacion> spec, Pageable pageable);

    boolean existsByPropiedadIdAndEstadoIn(Integer propiedadId, Collection<String> estados);

    boolean existsByPropiedadIdAndEstadoInAndIdNot(Integer propiedadId, Collection<String> estados, Integer id);

    List<Operacion> findByAgenteId(Integer agenteId);

    List<Operacion> findByPropiedadId(Integer propiedadId);

    List<Operacion> findByClienteId(Integer clienteId);

    @Query("SELECT COUNT(o) FROM Operacion o WHERE o.tipo = 'Venta' AND o.estado = 'Concretada'")
    long countVentasConcretadas();

    @Query("SELECT COUNT(o) FROM Operacion o WHERE o.tipo = 'Venta' AND o.estado = 'Concretada' AND o.agente.id = :agenteId")
    long countVentasConcretadasByAgente(@Param("agenteId") Integer agenteId);

    @Query("SELECT COUNT(o) FROM Operacion o WHERE o.tipo = 'Venta' AND o.estado IN ('En negociación', 'Reservada')")
    long countVentasPipeline();

    @Query("SELECT COALESCE(SUM(o.monto), 0) FROM Operacion o WHERE o.tipo = 'Venta' AND o.estado = 'Concretada' AND o.moneda = :moneda")
    BigDecimal sumVentasConcretadasByMoneda(@Param("moneda") String moneda);

    @Query("SELECT COALESCE(SUM(o.monto), 0) FROM Operacion o WHERE o.tipo = 'Venta' AND o.estado = 'Concretada' AND o.moneda = :moneda AND o.agente.id = :agenteId")
    BigDecimal sumVentasConcretadasByMonedaAndAgente(@Param("moneda") String moneda, @Param("agenteId") Integer agenteId);

    @Query("SELECT o FROM Operacion o JOIN FETCH o.propiedad JOIN FETCH o.agente ORDER BY o.fecha DESC")
    List<Operacion> findTopRecentOrderByFechaDesc(Pageable pageable);

    @Query("SELECT COUNT(o) FROM Operacion o WHERE o.tipo = 'Venta' AND o.estado IN ('En negociación', 'Reservada') AND o.agente.id = :agenteId")
    long countVentasPipelineByAgente(@Param("agenteId") Integer agenteId);

    @Query("SELECT o FROM Operacion o JOIN FETCH o.propiedad JOIN FETCH o.agente WHERE o.agente.id = :agenteId ORDER BY o.fecha DESC")
    List<Operacion> findTopRecentByAgenteIdOrderByFechaDesc(@Param("agenteId") Integer agenteId, Pageable pageable);
}
