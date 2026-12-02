package com.agua.admin.cuerposagua.infrastructure.entity;

import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import com.agua.admin.localidades.infrastructure.entity.ComunidadEntity;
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
import java.math.BigDecimal;

@Entity
@Table(name = "cuerpos_agua")
public class CuerpoAguaEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "nombre", nullable = false, length = 150)
  private String nombre;

  @Column(name = "descripcion", nullable = false, length = 2000)
  private String descripcion;

  @Enumerated(EnumType.STRING)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  @Column(name = "tipo", nullable = false, length = 15)
  private TipoCuerpoAgua tipo;

  @Column(name = "latitud", nullable = false, precision = 10, scale = 7)
  private BigDecimal latitud;

  @Column(name = "longitud", nullable = false, precision = 10, scale = 7)
  private BigDecimal longitud;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "comunidad_id", nullable = false)
  private ComunidadEntity comunidad;

  @Column(name = "creado_en", nullable = false, updatable = false)
  private java.time.LocalDateTime creadoEn;

  @Column(name = "actualizado_en", nullable = false)
  private java.time.LocalDateTime actualizadoEn;

  public java.time.LocalDateTime getCreadoEn() {
    return creadoEn;
  }

  public void setCreadoEn(java.time.LocalDateTime v) {
    creadoEn = v;
  }

  public java.time.LocalDateTime getActualizadoEn() {
    return actualizadoEn;
  }

  public void setActualizadoEn(java.time.LocalDateTime v) {
    actualizadoEn = v;
  }

  public CuerpoAguaEntity() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getDescripcion() {
    return descripcion;
  }

  public void setDescripcion(String descripcion) {
    this.descripcion = descripcion;
  }

  public TipoCuerpoAgua getTipo() {
    return tipo;
  }

  public void setTipo(TipoCuerpoAgua tipo) {
    this.tipo = tipo;
  }

  public BigDecimal getLatitud() {
    return latitud;
  }

  public void setLatitud(BigDecimal latitud) {
    this.latitud = latitud;
  }

  public BigDecimal getLongitud() {
    return longitud;
  }

  public void setLongitud(BigDecimal longitud) {
    this.longitud = longitud;
  }

  public ComunidadEntity getComunidad() {
    return comunidad;
  }

  public void setComunidad(ComunidadEntity comunidad) {
    this.comunidad = comunidad;
  }
}
