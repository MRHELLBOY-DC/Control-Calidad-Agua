package com.agua.admin.muestreos.infrastructure.repository;

import com.agua.admin.muestreos.infrastructure.entity.AnalisisTurbidezEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalisisTurbidezJpaRepository extends JpaRepository<AnalisisTurbidezEntity, Long> {
  boolean existsByMuestreoId(Long muestreoId);

  java.util.Optional<AnalisisTurbidezEntity> findByMuestreoId(Long id);

  java.util.List<AnalisisTurbidezEntity> findByMuestreoIdIn(java.util.Collection<Long> ids);
}
