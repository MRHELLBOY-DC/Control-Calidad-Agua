package com.agua.admin.muestreos.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "analisis_caudal")
public class AnalisisCaudalEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "muestreo_id", nullable = false, unique = true)
  private MuestreoEntity muestreo;

  @Column(name = "ancho_m", nullable = false, precision = 12, scale = 6)
  private BigDecimal ancho;

  @Column(name = "profundidad_media_m", nullable = false, precision = 12, scale = 6)
  private BigDecimal profundidadMedia;

  @Column(name = "velocidad_media_ms", nullable = false, precision = 12, scale = 6)
  private BigDecimal velocidadMedia;

  @Column(
      name = "area_transversal",
      nullable = false,
      precision = 24,
      scale = 12,
      insertable = false,
      updatable = false)
  private BigDecimal areaTransversal;

  @Column(
      name = "caudal_m3s",
      nullable = false,
      precision = 36,
      scale = 18,
      insertable = false,
      updatable = false)
  private BigDecimal caudal;

  public AnalisisCaudalEntity() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public MuestreoEntity getMuestreo() {
    return muestreo;
  }

  public void setMuestreo(MuestreoEntity muestreo) {
    this.muestreo = muestreo;
  }

  public BigDecimal getAncho() {
    return ancho;
  }

  public void setAncho(BigDecimal ancho) {
    this.ancho = ancho;
  }

  public BigDecimal getProfundidadMedia() {
    return profundidadMedia;
  }

  public void setProfundidadMedia(BigDecimal profundidadMedia) {
    this.profundidadMedia = profundidadMedia;
  }

  public BigDecimal getVelocidadMedia() {
    return velocidadMedia;
  }

  public void setVelocidadMedia(BigDecimal velocidadMedia) {
    this.velocidadMedia = velocidadMedia;
  }

  public BigDecimal getAreaTransversal() {
    return areaTransversal;
  }

  public void setAreaTransversal(BigDecimal areaTransversal) {
    this.areaTransversal = areaTransversal;
  }

  public BigDecimal getCaudal() {
    return caudal;
  }

  public void setCaudal(BigDecimal caudal) {
    this.caudal = caudal;
  }
}
