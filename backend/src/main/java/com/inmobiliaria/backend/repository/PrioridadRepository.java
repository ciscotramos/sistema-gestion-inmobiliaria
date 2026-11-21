package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Prioridad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JPA para la entidad Prioridad.
 * Acceso de solo lectura (catálogo estático).
 */
@Repository
public interface PrioridadRepository extends JpaRepository<Prioridad, Integer> {
}
