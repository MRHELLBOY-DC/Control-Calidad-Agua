package com.agua.admin.muestreos.infrastructure.entity;

import com.agua.admin.muestreos.domain.valueobject.ClasificacionTurbidez;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "analisis_turbidez")
public class AnalisisTurbidezEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "muestreo_id", nullable = false, unique = true)
  private MuestreoEntity muestreo;

  @Column(name = "ntu", nullable = false, precision = 18, scale = 6)
  private BigDecimal ntu;

  @Enumerated(EnumType.STRING)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  @Column(nullable = false, length = 25, insertable = false, updatable = false)
  private ClasificacionTurbidez clasificacion;

  public AnalisisTurbidezEntity() {}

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

  public BigDecimal getNtu() {
    return ntu;
  }

  public void setNtu(BigDecimal ntu) {
    this.ntu = ntu;
  }

  public ClasificacionTurbidez getClasificacion() {
    return clasificacion;
  }

  public void setClasificacion(ClasificacionTurbidez clasificacion) {
    this.clasificacion = clasificacion;
  }
}
