package com.agua.admin.muestreos.infrastructure.repository;

import com.agua.admin.muestreos.infrastructure.entity.AnalisisCaudalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalisisCaudalJpaRepository extends JpaRepository<AnalisisCaudalEntity, Long> {
  boolean existsByMuestreoId(Long muestreoId);

  java.util.Optional<AnalisisCaudalEntity> findByMuestreoId(Long id);

  java.util.List<AnalisisCaudalEntity> findByMuestreoIdIn(java.util.Collection<Long> ids);
}
