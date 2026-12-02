package com.agua.admin.archivos.infrastructure.entity;

import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "archivos")
public class ArchivoEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "archivo_externo_id", nullable = false, length = 128, unique = true)
  private String archivoExternoId;

  @Column(name = "nombre_original", nullable = false, length = 255)
  private String nombreOriginal;

  @Column(name = "tipo_mime", nullable = false, length = 127)
  private String tipoMime;

  @Column(name = "tamano", nullable = false)
  private long tamano;

  @Column(name = "referencia_almacenamiento", nullable = false, length = 512)
  private String referenciaAlmacenamiento;

  @Column(name = "registrado_en", nullable = false)
  private LocalDateTime registradoEn;

  @ManyToOne(fetch = FetchType.LAZY, optional = true)
  @JoinColumn(name = "muestreo_id", nullable = true)
  private MuestreoEntity muestreo;

  @ManyToOne(fetch = FetchType.LAZY, optional = true)
  @JoinColumn(name = "cuerpo_agua_id", nullable = true)
  private CuerpoAguaEntity cuerpoAgua;

  @Column(nullable = false)
  private boolean gestionado;

  public boolean isGestionado() {
    return gestionado;
  }

  public void setGestionado(boolean gestionado) {
    this.gestionado = gestionado;
  }

  @Column(nullable = false)
  private boolean publico;

  public boolean isPublico() {
    return publico;
  }

  public void setPublico(boolean value) {
    publico = value;
  }

  public ArchivoEntity() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getArchivoExternoId() {
    return archivoExternoId;
  }

  public void setArchivoExternoId(String archivoExternoId) {
    this.archivoExternoId = archivoExternoId;
  }

  public String getNombreOriginal() {
    return nombreOriginal;
  }

  public void setNombreOriginal(String nombreOriginal) {
    this.nombreOriginal = nombreOriginal;
  }

  public String getTipoMime() {
    return tipoMime;
  }

  public void setTipoMime(String tipoMime) {
    this.tipoMime = tipoMime;
  }

  public long getTamano() {
    return tamano;
  }

  public void setTamano(long tamano) {
    this.tamano = tamano;
  }

  public String getReferenciaAlmacenamiento() {
    return referenciaAlmacenamiento;
  }

  public void setReferenciaAlmacenamiento(String referenciaAlmacenamiento) {
    this.referenciaAlmacenamiento = referenciaAlmacenamiento;
  }

  public LocalDateTime getRegistradoEn() {
    return registradoEn;
  }

  public void setRegistradoEn(LocalDateTime registradoEn) {
    this.registradoEn = registradoEn;
  }

  public MuestreoEntity getMuestreo() {
    return muestreo;
  }

  public void setMuestreo(MuestreoEntity muestreo) {
    this.muestreo = muestreo;
  }

  public CuerpoAguaEntity getCuerpoAgua() {
    return cuerpoAgua;
  }

  public void setCuerpoAgua(CuerpoAguaEntity cuerpoAgua) {
    this.cuerpoAgua = cuerpoAgua;
  }
}
