package org.ecotrack_project.repository;

import jakarta.persistence.LockModeType;
import org.ecotrack_project.entity.VehiculoEntity;
import org.ecotrack_project.enums.SituacionVehiculo;
import org.ecotrack_project.enums.TipoVehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VehiculoRepository extends JpaRepository<VehiculoEntity, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VehiculoEntity> findFirstByTipoAndEstadoTrueAndSituacionOrderByIdVehiculoAsc(TipoVehiculo tipo, SituacionVehiculo situacion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT v
    FROM VehiculoEntity v
    WHERE v.tipo = :tipo
    AND v.estado = true
    AND v.situacion = :situacion
    ORDER BY v.idVehiculo ASC
""")
    List<VehiculoEntity> buscarVehiculosDisponiblesConBloqueo(
            @Param("tipo") TipoVehiculo tipo,
            @Param("situacion") SituacionVehiculo situacion
    );

    Page<VehiculoEntity> findByIdVehiculo(int idVehiculo, Pageable pageable);

    @Query("""
    SELECT v
    FROM VehiculoEntity v
    WHERE LOWER(v.placa) LIKE LOWER(CONCAT('%', :busqueda, '%'))
       OR LOWER(v.marca) LIKE LOWER(CONCAT('%', :busqueda, '%'))
       OR LOWER(v.modelo) LIKE LOWER(CONCAT('%', :busqueda, '%'))
       OR LOWER(CAST(v.tipo AS string)) LIKE LOWER(CONCAT('%', :busqueda, '%'))
    ORDER BY v.idVehiculo ASC
    """)
    Page<VehiculoEntity> buscarPorTexto(
            @Param("busqueda") String busqueda,
            Pageable pageable
    );

    boolean existsByPlaca(String placa);

}