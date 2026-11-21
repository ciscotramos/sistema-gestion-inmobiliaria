package com.inmobiliaria.backend.repository;

import com.inmobiliaria.backend.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Usuario> findByRol(String rol);

    @Query("SELECT COUNT(u) FROM Usuario u WHERE u.rol = 'AGENTE' AND u.estado = 'Activo'")
    long countAgentesActivos();

    List<Usuario> findByRolAndEstado(String rol, String estado);
}
