package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Propiedad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PropiedadRepository extends JpaRepository<Propiedad, Integer>, JpaSpecificationExecutor<Propiedad> {

    @EntityGraph(attributePaths = {"distrito", "agente"})
    Optional<Propiedad> findById(Integer id);

    @EntityGraph(attributePaths = {"distrito", "agente"})
    Page<Propiedad> findAll(Specification<Propiedad> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"distrito", "agente"})
    Page<Propiedad> findByAgenteId(Integer agenteId, Pageable pageable);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT p FROM Propiedad p WHERE p.id = :id")
    Optional<Propiedad> findByIdWithLock(@org.springframework.data.repository.query.Param("id") Integer id);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(p) FROM Propiedad p WHERE p.estado = :estado")
    long countByEstado(@org.springframework.data.repository.query.Param("estado") String estado);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(p) FROM Propiedad p")
    long countTotal();

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(p) FROM Propiedad p WHERE p.agente.id = :agenteId")
    long countByAgenteId(@org.springframework.data.repository.query.Param("agenteId") Integer agenteId);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(p) FROM Propiedad p WHERE p.agente.id = :agenteId AND p.estado = :estado")
    long countByAgenteIdAndEstado(@org.springframework.data.repository.query.Param("agenteId") Integer agenteId, @org.springframework.data.repository.query.Param("estado") String estado);
}

