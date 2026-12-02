package com.agua.admin.archivos.infrastructure.entity;

import com.agua.admin.archivos.domain.model.OperacionArchivo.*;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "operaciones_archivo")
public class OperacionArchivoEntity {
  @Id
  @Column(length = 36)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  public UUID id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  public TipoRecurso recurso;

  @Column(name = "recurso_id", nullable = false)
  public Long recursoId;

  @Column(name = "actor_id", nullable = false)
  public Long actorId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 24)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  public Estado estado;

  @Column(nullable = false)
  public int intentos;

  @Column(name = "creado_en", nullable = false)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  public LocalDateTime creadoEn;

  @Column(name = "actualizado_en", nullable = false)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  public LocalDateTime actualizadoEn;

  @Column(name = "proximo_intento", nullable = false)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  public LocalDateTime proximoIntento;

  public OperacionArchivoEntity() {}
}
