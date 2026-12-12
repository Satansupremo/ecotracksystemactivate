package org.ecotrack_project.repository;

import org.ecotrack_project.entity.MedioPagoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedioPagoRepository extends JpaRepository<MedioPagoEntity, Integer> {

    List<MedioPagoEntity> findByEstadoTrue();

}