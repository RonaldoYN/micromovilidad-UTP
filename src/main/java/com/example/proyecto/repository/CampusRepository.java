package com.example.proyecto.repository;

import com.example.proyecto.model.Campus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampusRepository extends JpaRepository<Campus, Long> {

    List<Campus> findAllByOrderByNombreAsc();

    List<Campus> findByActivoTrueOrderByNombreAsc();

    Optional<Campus> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
