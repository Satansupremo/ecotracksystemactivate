package org.ecotrack_project.repository;

import jakarta.persistence.LockModeType;
import org.ecotrack_project.entity.UsuarioEntity;
import org.ecotrack_project.enums.Rol;
import org.ecotrack_project.enums.SituacionUsuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<UsuarioEntity, Integer> {

    // --- NUEVOS MÉTODOS PARA EL CRUD PAGINADO DE EMPLEADOS ---
    Page<UsuarioEntity> findByRolNot(Rol rol, Pageable pageable);
    long countByRolNot(Rol rol);
    boolean existsByIdUsuarioAndRol(int idUsuario, Rol rol);
    boolean existsByIdUsuarioAndRolNot(int idUsuario, Rol rol);
    Page<UsuarioEntity> findByIdUsuarioAndRolNot(int idUsuario, Rol rol, Pageable pageable);

    @Query("""
    SELECT u
    FROM UsuarioEntity u
    WHERE u.rol <> :rolExcluido
      AND (
        LOWER(u.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(u.apellido) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(CONCAT(u.nombre, ' ', u.apellido)) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(u.username) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(u.dni) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(CAST(u.rol AS string)) LIKE LOWER(CONCAT('%', :busqueda, '%'))
        OR LOWER(CAST(u.situacion AS string)) LIKE LOWER(CONCAT('%', :busqueda, '%'))
      )
    ORDER BY u.idUsuario ASC
    """)
    Page<UsuarioEntity> buscarEmpleados(
            @Param("busqueda") String busqueda,
            @Param("rolExcluido") Rol rolExcluido,
            Pageable pageable
    );

    // --- MÉTODOS EXISTENTES MANTENIDOS INTACTOS ---
    Optional<UsuarioEntity> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByCorreo(String correo);
    boolean existsByDni(String dni);
    boolean existsByUsernameAndIdUsuarioNot(String username, int idUsuario);
    boolean existsByCorreoAndIdUsuarioNot(String correo, int idUsuario);
    boolean existsByDniAndIdUsuarioNot(String dni, int idUsuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UsuarioEntity u WHERE u.username = :username")
    Optional<UsuarioEntity> findByUsernameForUpdate(@Param("username") String username);

    List<UsuarioEntity> findByRolAndEstadoTrue(Rol rol);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UsuarioEntity> findFirstByRolAndEstadoTrueAndSituacionOrderByIdUsuarioAsc(Rol rol, SituacionUsuario situacion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT u
    FROM UsuarioEntity u
    WHERE u.rol = :rol
    AND u.estado = true
    AND u.situacion = :situacion
    ORDER BY u.idUsuario ASC
""")
    List<UsuarioEntity> buscarTransportistasDisponiblesConBloqueo(
            @Param("rol") Rol rol,
            @Param("situacion") SituacionUsuario situacion
    );
}
