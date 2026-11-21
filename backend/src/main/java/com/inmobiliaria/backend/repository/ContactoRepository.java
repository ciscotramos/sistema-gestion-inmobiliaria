package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Contacto;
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
public interface ContactoRepository extends JpaRepository<Contacto, Integer>, JpaSpecificationExecutor<Contacto> {

    @EntityGraph(attributePaths = {"cliente", "propiedad", "agente"})
    Optional<Contacto> findById(Integer id);

    @EntityGraph(attributePaths = {"cliente", "propiedad", "agente"})
    Page<Contacto> findAll(Specification<Contacto> spec, Pageable pageable);

    List<Contacto> findByAgenteId(Integer agenteId);

    List<Contacto> findByClienteId(Integer clienteId);

    long countByEstadoIgnoreCase(String estado);

    @Query("SELECT COUNT(c) FROM Contacto c WHERE c.agente.id = :agenteId AND c.estado = :estado")
    long countByAgenteIdAndEstado(@Param("agenteId") Integer agenteId, @Param("estado") String estado);

    @Query("SELECT c FROM Contacto c JOIN FETCH c.cliente LEFT JOIN FETCH c.propiedad WHERE c.agente.id = :agenteId AND c.estado = 'Pendiente' ORDER BY c.creadoEn DESC")
    List<Contacto> findTopRecentPendientesByAgenteId(@Param("agenteId") Integer agenteId, Pageable pageable);

    @Query("SELECT COUNT(c) FROM Contacto c WHERE c.agente.id = :agenteId")
    long countByAgenteId(@Param("agenteId") Integer agenteId);
}
