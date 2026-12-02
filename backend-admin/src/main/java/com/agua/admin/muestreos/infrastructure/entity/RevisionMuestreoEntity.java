package com.agua.admin.muestreos.infrastructure.entity;

import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "revisiones_muestreo")
public class RevisionMuestreoEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(name = "muestreo_id", nullable = false)
  public Long muestreoId;

  @Column(name = "responsable_id", nullable = false)
  public Long responsableId;

  @Enumerated(EnumType.STRING)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  @Column(name = "estado_anterior", nullable = false, length = 20)
  public EstadoMuestreo estadoAnterior;

  @Enumerated(EnumType.STRING)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  @Column(name = "estado_nuevo", nullable = false, length = 20)
  public EstadoMuestreo estadoNuevo;

  @Column(length = 2000)
  public String motivo;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  @Column(nullable = false)
  public LocalDateTime fecha;

  public RevisionMuestreoEntity() {}
}
