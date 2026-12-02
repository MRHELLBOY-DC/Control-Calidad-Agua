package com.agua.admin.salidascampo.infrastructure.entity;

import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.salidascampo.domain.valueobject.EstadoSalida;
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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "salidas_campo")
public class SalidaCampoEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "descripcion", nullable = false, length = 2000)
  private String descripcion;

  @Column(name = "fecha_inicio", nullable = false)
  private LocalDate fechaInicio;

  @Column(name = "fecha_fin", nullable = false)
  private LocalDate fechaFin;

  @Enumerated(EnumType.STRING)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  @Column(name = "estado", nullable = false, length = 20)
  private EstadoSalida estado;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "administrador_id", nullable = false)
  private UsuarioEntity administrador;

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
      name = "salida_tecnicos",
      joinColumns = @JoinColumn(name = "salida_id"),
      inverseJoinColumns = @JoinColumn(name = "tecnico_id"))
  private Set<UsuarioEntity> tecnicos = new HashSet<>();

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
      name = "salida_cuerpos_agua",
      joinColumns = @JoinColumn(name = "salida_id"),
      inverseJoinColumns = @JoinColumn(name = "cuerpo_agua_id"))
  private Set<CuerpoAguaEntity> cuerposAgua = new HashSet<>();

  @Version
  @Column(nullable = false)
  private Long version;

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

  public SalidaCampoEntity() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getDescripcion() {
    return descripcion;
  }

  public void setDescripcion(String descripcion) {
    this.descripcion = descripcion;
  }

  public LocalDate getFechaInicio() {
    return fechaInicio;
  }

  public void setFechaInicio(LocalDate fechaInicio) {
    this.fechaInicio = fechaInicio;
  }

  public LocalDate getFechaFin() {
    return fechaFin;
  }

  public void setFechaFin(LocalDate fechaFin) {
    this.fechaFin = fechaFin;
  }

  public EstadoSalida getEstado() {
    return estado;
  }

  public void setEstado(EstadoSalida estado) {
    this.estado = estado;
  }

  public UsuarioEntity getAdministrador() {
    return administrador;
  }

  public void setAdministrador(UsuarioEntity administrador) {
    this.administrador = administrador;
  }

  public Set<UsuarioEntity> getTecnicos() {
    return tecnicos;
  }

  public void setTecnicos(Set<UsuarioEntity> tecnicos) {
    this.tecnicos = tecnicos;
  }

  public Set<CuerpoAguaEntity> getCuerposAgua() {
    return cuerposAgua;
  }

  public void setCuerposAgua(Set<CuerpoAguaEntity> cuerposAgua) {
    this.cuerposAgua = cuerposAgua;
  }

  public Long getVersion() {
    return version;
  }

  public void setVersion(Long version) {
    this.version = version;
  }
}
