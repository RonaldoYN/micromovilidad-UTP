package com.example.proyecto.repository;

import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Espacio;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EspacioRepository extends JpaRepository<Espacio, Long> {

    List<Espacio> findByZonaIdOrderByCodigoAsc(Long zonaId);

    Optional<Espacio> findByZonaIdAndCodigoIgnoreCase(
            Long zonaId,
            String codigo);

    boolean existsByZonaIdAndCodigoIgnoreCase(Long zonaId, String codigo);

    boolean existsByZonaIdAndCodigoIgnoreCaseAndIdNot(
            Long zonaId,
            String codigo,
            Long id);

    long countByZonaIdAndEstado(Long zonaId, EstadoEspacio estado);

    long countByZonaId(Long zonaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Espacio e WHERE e.id = :id")
    Optional<Espacio> buscarPorIdConBloqueo(@Param("id") Long id);

    /**
     * Bloquea el primer espacio libre de la zona. Con el bloqueo, dos
     * ingresos simultáneos no pueden ocupar el mismo espacio.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e FROM Espacio e
            WHERE e.zona.id = :zonaId
              AND e.estado = :estado
            ORDER BY e.codigo ASC
            """)
    List<Espacio> buscarPorEstadoConBloqueo(
            @Param("zonaId") Long zonaId,
            @Param("estado") EstadoEspacio estado,
            Pageable pageable);

    @Query("""
            SELECT e FROM Espacio e
            JOIN FETCH e.zona z
            JOIN FETCH z.campus c
            WHERE (:campusId IS NULL OR c.id = :campusId)
              AND (:zonaId IS NULL OR z.id = :zonaId)
              AND (:tipo IS NULL OR z.tipoVehiculo = :tipo)
            ORDER BY c.nombre ASC, z.nombre ASC, e.codigo ASC
            """)
    List<Espacio> buscar(
            @Param("campusId") Long campusId,
            @Param("zonaId") Long zonaId,
            @Param("tipo") TipoVehiculo tipo);

    @Query("""
            SELECT e.estado, COUNT(e)
            FROM Espacio e
            WHERE (:campusId IS NULL OR e.zona.campus.id = :campusId)
              AND (:zonaId IS NULL OR e.zona.id = :zonaId)
              AND (:tipo IS NULL OR e.zona.tipoVehiculo = :tipo)
              AND e.zona.activo = true
              AND e.zona.campus.activo = true
            GROUP BY e.estado
            """)
    List<Object[]> contarPorEstado(
            @Param("campusId") Long campusId,
            @Param("zonaId") Long zonaId,
            @Param("tipo") TipoVehiculo tipo);
}
