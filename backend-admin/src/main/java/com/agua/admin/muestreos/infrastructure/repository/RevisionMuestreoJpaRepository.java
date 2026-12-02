package com.agua.admin.muestreos.infrastructure.repository;

import com.agua.admin.muestreos.infrastructure.entity.RevisionMuestreoEntity;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevisionMuestreoJpaRepository extends JpaRepository<RevisionMuestreoEntity, Long> {
  List<RevisionMuestreoEntity> findByMuestreoIdInOrderByIdAsc(Collection<Long> ids);
}
