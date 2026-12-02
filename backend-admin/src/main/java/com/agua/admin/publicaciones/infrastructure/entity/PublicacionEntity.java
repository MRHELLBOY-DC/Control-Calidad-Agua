package com.agua.admin.publicaciones.infrastructure.entity;

import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "publicaciones")
public class PublicacionEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "muestreo_id", nullable = false, unique = true)
  private MuestreoEntity muestreo;

  @Column(name = "titulo", nullable = false, length = 200)
  private String titulo;

  @Column(columnDefinition = "TEXT")
  private String articulo;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "administrador_id", nullable = false)
  private UsuarioEntity administrador;

  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  @Column(name = "publicado_en", nullable = false)
  private LocalDateTime publicadoEn;

  @Column(name = "actualizado_en", nullable = false)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LOCAL_DATE_TIME)
  private LocalDateTime actualizadoEn;

  @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
  @Column(nullable = false, length = 12)
  @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
  private com.agua.admin.publicaciones.domain.valueobject.EstadoPublicacion estado;

  public LocalDateTime getActualizadoEn() {
    return actualizadoEn;
  }

  public void setActualizadoEn(LocalDateTime fecha) {
    actualizadoEn = fecha;
  }

  public com.agua.admin.publicaciones.domain.valueobject.EstadoPublicacion getEstado() {
    return estado;
  }

  public void setEstado(com.agua.admin.publicaciones.domain.valueobject.EstadoPublicacion e) {
    estado = e;
  }

  public PublicacionEntity() {}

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

  public String getTitulo() {
    return titulo;
  }

  public void setTitulo(String titulo) {
    this.titulo = titulo;
  }

  public String getArticulo() {
    return articulo;
  }

  public void setArticulo(String articulo) {
    this.articulo = articulo;
  }

  public UsuarioEntity getAdministrador() {
    return administrador;
  }

  public void setAdministrador(UsuarioEntity administrador) {
    this.administrador = administrador;
  }

  public LocalDateTime getPublicadoEn() {
    return publicadoEn;
  }

  public void setPublicadoEn(LocalDateTime publicadoEn) {
    this.publicadoEn = publicadoEn;
  }
}
