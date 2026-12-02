package com.sigsu.backend.auth.repositories;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<UsuarioEntity, Integer> {

    Optional<UsuarioEntity> findByCorreo(String correo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select usuario from UsuarioEntity usuario where usuario.id = :id")
    Optional<UsuarioEntity> findByIdForUpdate(@Param("id") Integer id);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Integer id);

    long countByActivoTrue();

    List<UsuarioEntity> findByRolAndActivoTrueOrderByNombresAsc(RolEnum rol);

    List<UsuarioEntity> findByRolAndAreaIdAndActivoTrueOrderByNombresAsc(RolEnum rol, Integer areaId);
}
