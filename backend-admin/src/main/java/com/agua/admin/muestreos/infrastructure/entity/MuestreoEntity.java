package com.agua.admin.muestreos.infrastructure.entity;

import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import com.agua.admin.salidascampo.infrastructure.entity.SalidaCampoEntity;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;

@Entity
@Table(name = "muestreos")
public class MuestreoEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  @Column(name = "fecha_hora", nullable = false)
  private LocalDateTime fechaHora;

  @Column(length = 2000)
  private String observaciones;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "tecnico_id", nullable = false)
  private UsuarioEntity tecnico;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "cuerpo_agua_id", nullable = false)
  private CuerpoAguaEntity cuerpoAgua;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "salida_id", nullable = false)
  private SalidaCampoEntity salidaCampo;

  @Enumerated(EnumType.STRING)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  @Column(name = "estado", nullable = false, length = 20)
  private EstadoMuestreo estado;

  @Version
  @Column(nullable = false)
  private Long version;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  @Column(name = "creado_en", nullable = false, updatable = false)
  private LocalDateTime creadoEn;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  @Column(name = "actualizado_en", nullable = false)
  private LocalDateTime actualizadoEn;

  public LocalDateTime getCreadoEn() {
    return creadoEn;
  }

  public void setCreadoEn(LocalDateTime fecha) {
    creadoEn = fecha;
  }

  public LocalDateTime getActualizadoEn() {
    return actualizadoEn;
  }

  public void setActualizadoEn(LocalDateTime fecha) {
    actualizadoEn = fecha;
  }

  public MuestreoEntity() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDateTime getFechaHora() {
    return fechaHora;
  }

  public void setFechaHora(LocalDateTime fechaHora) {
    this.fechaHora = fechaHora;
  }

  public String getObservaciones() {
    return observaciones;
  }

  public void setObservaciones(String observaciones) {
    this.observaciones = observaciones;
  }

  public UsuarioEntity getTecnico() {
    return tecnico;
  }

  public void setTecnico(UsuarioEntity tecnico) {
    this.tecnico = tecnico;
  }

  public CuerpoAguaEntity getCuerpoAgua() {
    return cuerpoAgua;
  }

  public void setCuerpoAgua(CuerpoAguaEntity cuerpoAgua) {
    this.cuerpoAgua = cuerpoAgua;
  }

  public SalidaCampoEntity getSalidaCampo() {
    return salidaCampo;
  }

  public void setSalidaCampo(SalidaCampoEntity salidaCampo) {
    this.salidaCampo = salidaCampo;
  }

  public EstadoMuestreo getEstado() {
    return estado;
  }

  public void setEstado(EstadoMuestreo estado) {
    this.estado = estado;
  }

  public Long getVersion() {
    return version;
  }

  public void setVersion(Long version) {
    this.version = version;
  }
}
