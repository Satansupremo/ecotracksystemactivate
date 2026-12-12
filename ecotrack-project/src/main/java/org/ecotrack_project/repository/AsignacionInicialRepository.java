package org.ecotrack_project.repository;

import org.ecotrack_project.entity.AsignacionInicialEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AsignacionInicialRepository extends JpaRepository<AsignacionInicialEntity, Integer> {

    Optional<AsignacionInicialEntity> findBySolicitud_IdSolicitud(int idSolicitud);

}