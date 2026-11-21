package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.SeguimientoContacto;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeguimientoContactoRepository extends JpaRepository<SeguimientoContacto, Integer> {

    @EntityGraph(attributePaths = {"agente"})
    List<SeguimientoContacto> findByContactoIdOrderByCreadoEnDesc(Integer contactoId);

    List<SeguimientoContacto> findByAgenteId(Integer agenteId);

    long countByContactoId(Integer contactoId);
}
