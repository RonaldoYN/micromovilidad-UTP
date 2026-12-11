package com.example.proyecto.repository;

import com.example.proyecto.model.Vehiculo;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    List<Vehiculo> findAllByOrderBySeriePlacaAsc();

    List<Vehiculo> findByVerificadoFalseOrderBySeriePlacaAsc();

    List<Vehiculo> findByPropietarioIdOrderBySeriePlacaAsc(Long propietarioId);

    List<Vehiculo> findBySeriePlacaContainingIgnoreCase(String seriePlaca);

    List<Vehiculo> findByPropietarioDocumentoIgnoreCase(String documento);

    Optional<Vehiculo> findBySeriePlacaIgnoreCase(String seriePlaca);

    Optional<Vehiculo> findByCodigoQr(String codigoQr);

    boolean existsBySeriePlacaIgnoreCase(String seriePlaca);

    boolean existsBySeriePlacaIgnoreCaseAndIdNot(
            String seriePlaca,
            Long id);

    long countByPropietarioIdAndActivoTrue(Long propietarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Vehiculo v WHERE v.id = :id")
    Optional<Vehiculo> buscarPorIdConBloqueo(@Param("id") Long id);
}
