package org.ecotrack_project.repository;

import org.ecotrack_project.entity.ArticuloRecuperadoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArticuloRecuperadoRepository extends JpaRepository<ArticuloRecuperadoEntity, Integer> {

    List<ArticuloRecuperadoEntity> findByCarga_IdCarga(int idCarga);
}