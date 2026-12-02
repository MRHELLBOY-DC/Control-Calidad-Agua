package com.agua.admin.archivos.infrastructure.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "imagenes_principales_cuerpo")
public class ImagenPrincipalEntity {
  @Id
  @Column(name = "cuerpo_id")
  public Long cuerpoId;

  @Column(name = "archivo_id", nullable = false, unique = true)
  public Long archivoId;

  public ImagenPrincipalEntity() {}
}
