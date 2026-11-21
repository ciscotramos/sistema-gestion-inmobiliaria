package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Alquiler;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AlquilerRepository extends JpaRepository<Alquiler, Integer>, JpaSpecificationExecutor<Alquiler> {

    @EntityGraph(attributePaths = {"cliente", "propiedad", "propiedad.agente"})
    Optional<Alquiler> findById(Integer id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT a FROM Alquiler a WHERE a.id = :id")
    Optional<Alquiler> findByIdWithLock(@Param("id") Integer id);

    @EntityGraph(attributePaths = {"cliente", "propiedad", "propiedad.agente"})
    Page<Alquiler> findAll(Specification<Alquiler> spec, Pageable pageable);

    @Query("SELECT COUNT(a) > 0 FROM Alquiler a WHERE a.propiedad.id = :propiedadId AND a.estado = 'Activo' " +
           "AND (:alquilerId IS NULL OR a.id != :alquilerId) " +
           "AND (a.fechaInicio <= :fechaFin AND a.fechaFin >= :fechaInicio)")
    boolean existsOverlappingActiveLease(
            @Param("propiedadId") Integer propiedadId,
            @Param("fechaInicio") LocalDate fechaInicio,
            @Param("fechaFin") LocalDate fechaFin,
            @Param("alquilerId") Integer alquilerId
    );

    List<Alquiler> findByPropiedadId(Integer propiedadId);

    List<Alquiler> findByClienteId(Integer clienteId);

    @Query("SELECT COUNT(a) FROM Alquiler a WHERE a.estado = 'Activo'")
    long countAlquileresActivos();

    @Query("SELECT COUNT(a) FROM Alquiler a WHERE a.estado = 'Activo' AND a.propiedad.agente.id = :agenteId")
    long countAlquileresActivosByAgente(@Param("agenteId") Integer agenteId);

    @Query("SELECT COALESCE(SUM(a.montoMensual), 0) FROM Alquiler a WHERE a.estado = 'Activo' AND a.moneda = :moneda")
    BigDecimal sumMRRByMoneda(@Param("moneda") String moneda);

    @Query("SELECT COALESCE(SUM(a.montoMensual), 0) FROM Alquiler a WHERE a.estado = 'Activo' AND a.moneda = :moneda AND a.propiedad.agente.id = :agenteId")
    BigDecimal sumMRRByMonedaAndAgente(@Param("moneda") String moneda, @Param("agenteId") Integer agenteId);

    @Query("SELECT a FROM Alquiler a JOIN FETCH a.propiedad JOIN FETCH a.propiedad.agente ORDER BY a.fechaInicio DESC")
    List<Alquiler> findTopRecentOrderByFechaInicioDesc(Pageable pageable);

    @Query("SELECT a FROM Alquiler a JOIN FETCH a.propiedad JOIN FETCH a.propiedad.agente WHERE a.propiedad.agente.id = :agenteId ORDER BY a.fechaInicio DESC")
    List<Alquiler> findTopRecentByAgenteIdOrderByFechaInicioDesc(@Param("agenteId") Integer agenteId, Pageable pageable);
}
