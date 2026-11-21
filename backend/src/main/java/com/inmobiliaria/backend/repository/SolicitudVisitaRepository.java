package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.SolicitudVisita;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface SolicitudVisitaRepository extends JpaRepository<SolicitudVisita, Integer>, JpaSpecificationExecutor<SolicitudVisita> {

    @EntityGraph(attributePaths = {"cliente", "propiedad", "agente"})
    Optional<SolicitudVisita> findById(Integer id);

    @EntityGraph(attributePaths = {"cliente", "propiedad", "agente"})
    Page<SolicitudVisita> findAll(Specification<SolicitudVisita> spec, Pageable pageable);

    List<SolicitudVisita> findByAgenteId(Integer agenteId);

    List<SolicitudVisita> findByPropiedadId(Integer propiedadId);

    List<SolicitudVisita> findByClienteId(Integer clienteId);

    long countByEstadoIgnoreCase(String estado);

    @Query("SELECT COUNT(v) FROM SolicitudVisita v WHERE v.agente.id = :agenteId AND v.estado = :estado")
    long countByAgenteIdAndEstado(@Param("agenteId") Integer agenteId, @Param("estado") String estado);

    @Query("SELECT v FROM SolicitudVisita v JOIN FETCH v.cliente JOIN FETCH v.propiedad LEFT JOIN FETCH v.agente WHERE v.estado IN ('Pendiente', 'Confirmada') ORDER BY v.fechaPreferida ASC")
    List<SolicitudVisita> findTopProximasVisitas(Pageable pageable);

    @Query("SELECT v FROM SolicitudVisita v JOIN FETCH v.cliente JOIN FETCH v.propiedad WHERE v.agente.id = :agenteId AND v.estado IN ('Pendiente', 'Confirmada') AND v.fechaPreferida >= CURRENT_DATE ORDER BY v.fechaPreferida ASC")
    List<SolicitudVisita> findTopProximasVisitasByAgenteId(@Param("agenteId") Integer agenteId, Pageable pageable);

    @Query("SELECT v FROM SolicitudVisita v JOIN FETCH v.cliente JOIN FETCH v.propiedad WHERE v.agente.id = :agenteId AND v.estado IN ('Pendiente', 'Confirmada') AND v.fechaPreferida < CURRENT_DATE ORDER BY v.fechaPreferida ASC")
    List<SolicitudVisita> findTopVisitasVencidasByAgenteId(@Param("agenteId") Integer agenteId, Pageable pageable);

    @Query("SELECT COUNT(v) FROM SolicitudVisita v WHERE v.agente.id = :agenteId AND v.estado IN ('Pendiente', 'Confirmada') AND v.fechaPreferida < CURRENT_DATE")
    long countVisitasVencidasByAgenteId(@Param("agenteId") Integer agenteId);
}
