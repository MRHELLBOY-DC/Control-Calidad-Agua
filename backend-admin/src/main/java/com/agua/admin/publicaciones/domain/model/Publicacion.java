package com.agua.admin.publicaciones.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.ConflictoRecursoException;
import com.agua.admin.usuarios.domain.model.Usuario;
import java.time.LocalDateTime;

public record Publicacion(
    Long id,
    Long muestreoId,
    String titulo,
    String articulo,
    Long administradorId,
    LocalDateTime publicadoEn,
    Long cuerpoAguaId,
    LocalDateTime actualizadoEn,
    EstadoPublicacion estado) {
  public Publicacion {
    identidad(id);
    referencia(muestreoId);
    titulo = texto(titulo, 200, "Titulo");
    referencia(administradorId);
    requerido(publicadoEn);
    requerido(actualizadoEn);
    requerido(estado);
    exigir(!actualizadoEn.isBefore(publicadoEn), "Auditoria de publicacion invalida");
    if (cuerpoAguaId != null) referencia(cuerpoAguaId);
  }

  public Publicacion(
      Long id, Long muestreoId, String titulo, String articulo, Long admin, LocalDateTime fecha) {
    this(id, muestreoId, titulo, articulo, admin, fecha, null, fecha, EstadoPublicacion.PUBLICADA);
  }

  public static Publicacion crear(
      Long muestreo, String titulo, String articulo, Usuario admin, LocalDateTime fecha) {
    admin.exigirAdministradorActivo();
    var c = new ContenidoInformativo(titulo, articulo);
    return new Publicacion(null, muestreo, c.titulo(), c.articulo(), admin.id(), fecha);
  }

  public Publicacion editar(String titulo, String articulo, Usuario admin, LocalDateTime fecha) {
    admin.exigirAdministradorActivo();
    var c = new ContenidoInformativo(titulo, articulo);
    return new Publicacion(
        id,
        muestreoId,
        c.titulo(),
        c.articulo(),
        administradorId,
        publicadoEn,
        cuerpoAguaId,
        fecha,
        estado);
  }

  public Publicacion retirar(Usuario admin, LocalDateTime fecha) {
    admin.exigirAdministradorActivo();
    if (estado != EstadoPublicacion.PUBLICADA)
      throw new ConflictoRecursoException("La publicacion ya esta retirada");
    return new Publicacion(
        id,
        muestreoId,
        titulo,
        articulo,
        administradorId,
        publicadoEn,
        cuerpoAguaId,
        fecha,
        EstadoPublicacion.RETIRADA);
  }

  public Publicacion republicar(Usuario admin, LocalDateTime fecha) {
    admin.exigirAdministradorActivo();
    if (estado != EstadoPublicacion.RETIRADA)
      throw new ConflictoRecursoException("Solo se republica una publicacion retirada");
    return new Publicacion(
        id,
        muestreoId,
        titulo,
        articulo,
        administradorId,
        fecha,
        cuerpoAguaId,
        fecha,
        EstadoPublicacion.PUBLICADA);
  }

  public static void exigirPublicable(
      com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo estado,
      boolean analisisCompletos) {
    if (estado != com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.APROBADO)
      throw new ConflictoRecursoException("Solo se publica un muestreo APROBADO");
    if (!analisisCompletos)
      throw new ConflictoRecursoException("Ambos analisis completos son obligatorios");
  }

  public void exigirMuestreoConsistente(
      com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo muestreo) {
    var esperado =
        estado == EstadoPublicacion.PUBLICADA
            ? com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.PUBLICADO
            : com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.APROBADO;
    if (muestreo != esperado)
      throw new ConflictoRecursoException("Publicacion y muestreo inconsistentes");
  }
}
