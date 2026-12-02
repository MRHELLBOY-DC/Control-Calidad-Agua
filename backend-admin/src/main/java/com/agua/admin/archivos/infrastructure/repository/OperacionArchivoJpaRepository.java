package com.agua.admin.archivos.infrastructure.repository;

import com.agua.admin.archivos.domain.model.OperacionArchivo.Estado;
import com.agua.admin.archivos.infrastructure.entity.OperacionArchivoEntity;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface OperacionArchivoJpaRepository extends JpaRepository<OperacionArchivoEntity, UUID> {
  @Query(value = "select * from operaciones_archivo where id=:id for update", nativeQuery = true)
  Optional<OperacionArchivoEntity> bloquear(@Param("id") String id);

  @Query(
      "select o.id from OperacionArchivoEntity o where o.proximoIntento<=:ahora and (o.estado in"
          + " :pendientes or o.estado=:cargando and o.creadoEn<:corte) order by o.creadoEn,o.id")
  List<UUID> pendientes(
      @Param("ahora") LocalDateTime ahora,
      @Param("corte") LocalDateTime corte,
      @Param("pendientes") List<Estado> pendientes,
      @Param("cargando") Estado cargando,
      Pageable page);
}
