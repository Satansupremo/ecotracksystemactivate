package org.ecotrack_project.repository;

import org.ecotrack_project.entity.MedioPagoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedioPagoRepository extends JpaRepository<MedioPagoEntity, Integer> {

    List<MedioPagoEntity> findByEstadoTrue();
    Page<MedioPagoEntity> findByIdMedioPago(int idMedioPago, Pageable pageable);

    @Query("""
    SELECT m
    FROM MedioPagoEntity m
    WHERE LOWER(m.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%'))
       OR LOWER(m.descripcion) LIKE LOWER(CONCAT('%', :busqueda, '%'))
       OR LOWER(m.numeroCuenta) LIKE LOWER(CONCAT('%', :busqueda, '%'))
       OR (
            :busquedaNumerica = true
            AND LOWER(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(
                m.numeroCuenta, '-', ''), ' ', ''), '.', ''), '/', ''), '(', ''), ')', ''))
                LIKE LOWER(CONCAT('%', :busqueda, '%'))
       )
    ORDER BY m.idMedioPago ASC
    """)
    Page<MedioPagoEntity> buscarPorTexto(
            @Param("busqueda") String busqueda,
            @Param("busquedaNumerica") boolean busquedaNumerica,
            Pageable pageable
    );

}