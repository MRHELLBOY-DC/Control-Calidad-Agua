package com.agua.admin.usuarios.infrastructure.repository;

import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long> {
  java.util.Optional<UsuarioEntity> findByCorreo(String correo);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query(
      "select u from UsuarioEntity u where u.correo=:correo")
  java.util.Optional<UsuarioEntity> bloquearPorCorreo(
      @org.springframework.data.repository.query.Param("correo") String correo);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select u from UsuarioEntity u where u.id=:id")
  java.util.Optional<UsuarioEntity> bloquearPorId(
      @org.springframework.data.repository.query.Param("id") Long id);

  boolean existsByCorreo(String correo);
}
