package com.example.proyecto.repository;

import com.example.proyecto.model.Zona;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ZonaRepository extends JpaRepository<Zona, Long> {

    List<Zona> findByCampusIdOrderByNombreAsc(Long campusId);

    List<Zona> findByActivoTrueAndCampusActivoTrueOrderByCampusNombreAscNombreAsc();

    Optional<Zona> findByCampusIdAndNombreIgnoreCase(Long campusId, String nombre);

    boolean existsByCampusIdAndNombreIgnoreCase(Long campusId, String nombre);

    boolean existsByCampusIdAndNombreIgnoreCaseAndIdNot(
            Long campusId,
            String nombre,
            Long id);

    long countByCampusId(Long campusId);
}
