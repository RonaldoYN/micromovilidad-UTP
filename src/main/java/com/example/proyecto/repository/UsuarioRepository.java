package com.example.proyecto.repository;

import com.example.proyecto.model.Usuario;
import com.example.proyecto.enums.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByDocumentoIgnoreCase(String documento);

    boolean existsByDocumentoIgnoreCaseAndIdNot(String documento, Long id);

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    Optional<Usuario> findByDocumentoIgnoreCase(String documento);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    long countByActivoTrue();

    long countByActivoFalse();

    @Query("""
            SELECT u FROM Usuario u
            WHERE (
                :buscar = ''
                OR LOWER(CONCAT(CONCAT(u.nombres, ' '), u.apellidos))
                    LIKE LOWER(CONCAT('%', :buscar, '%'))
                OR LOWER(u.correo)
                    LIKE LOWER(CONCAT('%', :buscar, '%'))
                OR LOWER(u.username)
                    LIKE LOWER(CONCAT('%', :buscar, '%'))
            )
            AND (:activo IS NULL OR u.activo = :activo)
            AND (:rol IS NULL OR u.rol = :rol)
            """)
    Page<Usuario> buscarUsuarios(
            @Param("buscar") String buscar,
            @Param("activo") Boolean activo,
            @Param("rol") Rol rol,
            Pageable pageable);
}
