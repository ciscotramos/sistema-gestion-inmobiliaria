package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio JPA para la entidad Ticket.
 * Extiende JpaRepository para operaciones CRUD básicas.
 */
@Repository
public interface TicketRepository extends JpaRepository<Ticket, Integer> {

    /** Buscar por código único (INC-AAAA-XXXX). */
    Optional<Ticket> findByCodigo(String codigo);

    /** Listar tickets por usuario que los reportó (para AGENTE — ve solo los suyos). */
    Page<Ticket> findByUsuarioReportaId(Integer usuarioId, Pageable pageable);

    /** Contar tickets para generar el próximo código secuencial del año. */
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.codigo LIKE :prefijo%")
    long contarPorPrefijo(@Param("prefijo") String prefijo);

    /** Verificar si existe un ticket con ese código (para evitar duplicados). */
    boolean existsByCodigo(String codigo);

    /** Contar tickets abiertos en el sistema (estado no terminal). */
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.estado.esTerminal = false")
    long countTicketsAbiertos();

    /** Contar tickets abiertos reportados por un usuario específico. */
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.usuarioReporta.id = :usuarioId AND t.estado.esTerminal = false")
    long countTicketsAbiertosByUsuarioReportaId(@Param("usuarioId") Integer usuarioId);
}
