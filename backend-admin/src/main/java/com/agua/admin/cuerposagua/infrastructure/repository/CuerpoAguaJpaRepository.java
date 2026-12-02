package com.agua.admin.cuerposagua.infrastructure.repository;

import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface CuerpoAguaJpaRepository
    extends JpaRepository<CuerpoAguaEntity, Long>, JpaSpecificationExecutor<CuerpoAguaEntity> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from CuerpoAguaEntity c where c.id=:id")
  Optional<CuerpoAguaEntity> bloquearPorId(@Param("id") Long id);
}
