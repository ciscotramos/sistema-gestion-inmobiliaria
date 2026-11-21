package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Cliente;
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
public interface ClienteRepository extends JpaRepository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

    @EntityGraph(attributePaths = {"propiedadInteres", "agente"})
    Optional<Cliente> findById(Integer id);

    @EntityGraph(attributePaths = {"propiedadInteres", "agente"})
    Page<Cliente> findAll(Specification<Cliente> spec, Pageable pageable);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    Optional<Cliente> findByEmailIgnoreCase(String email);

    Optional<Cliente> findByTelefono(String telefono);

    List<Cliente> findByAgenteId(Integer agenteId);

    long countByEstadoIgnoreCase(String estado);

    @Query("SELECT COUNT(c) FROM Cliente c WHERE c.estado = 'Activo' AND c.agente IS NULL")
    long countActivosSinAsignar();

    @Query("SELECT COUNT(c) FROM Cliente c WHERE c.estado = 'Activo' AND c.agente.id = :agenteId")
    long countActivosByAgente(@Param("agenteId") Integer agenteId);
}
