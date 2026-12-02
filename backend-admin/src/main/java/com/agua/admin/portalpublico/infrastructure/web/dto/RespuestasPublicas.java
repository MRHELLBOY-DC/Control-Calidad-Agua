package com.agua.admin.portalpublico.infrastructure.web.dto;

import com.agua.admin.portalpublico.domain.model.LecturasPublicas.*;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** DTOs publicos independientes; no reutilizan respuestas administrativas. */
public final class RespuestasPublicas {
  private RespuestasPublicas() {}

  public record LocalidadPublica(Long id, String nombre, Long padreId) {
    public static LocalidadPublica de(Localidad v) {
      return new LocalidadPublica(v.id(), v.nombre(), v.padreId());
    }
  }

  public record ArchivoPublico(
      Long id, String nombreOriginal, String tipoMime, long tamano, String contenidoUrl) {
    public static ArchivoPublico de(ArchivoVisible a, String ruta) {
      return a == null
          ? null
          : new ArchivoPublico(
              a.id(),
              a.nombreOriginal(),
              a.tipoMime(),
              a.tamano(),
              ruta + "/archivos/" + a.id() + "/contenido");
    }
  }

  public record CuerpoPublico(
      Long id,
      String nombre,
      String tipo,
      String descripcion,
      LocalidadPublica departamento,
      LocalidadPublica municipio,
      LocalidadPublica comunidad,
      BigDecimal latitud,
      BigDecimal longitud,
      ArchivoPublico imagenPrincipal,
      String estado,
      LocalDateTime fechaUltimoMuestreo,
      Long ultimaPublicacionId) {
    public static CuerpoPublico de(Cuerpo c) {
      return new CuerpoPublico(
          c.id(),
          c.nombre(),
          c.tipo(),
          c.descripcion(),
          LocalidadPublica.de(c.departamento()),
          LocalidadPublica.de(c.municipio()),
          LocalidadPublica.de(c.comunidad()),
          c.latitud(),
          c.longitud(),
          ArchivoPublico.de(c.imagenPrincipal(), "/api/public/cuerpos-agua/" + c.id()),
          c.estado(),
          c.fechaUltimoMuestreo(),
          c.ultimaPublicacionId());
    }
  }

  public record TurbidezPublica(BigDecimal ntu, String clasificacion) {}

  public record CaudalPublico(
      BigDecimal ancho,
      BigDecimal profundidadMedia,
      BigDecimal velocidadMedia,
      BigDecimal areaTransversal,
      BigDecimal caudal) {}

  public record PublicacionPublica(
      Long id,
      Long muestreoId,
      Long cuerpoAguaId,
      String titulo,
      String articulo,
      String formatoArticulo,
      LocalDateTime publicadoEn,
      LocalDateTime actualizadoEn,
      LocalDateTime fechaMuestreo,
      TurbidezPublica turbidez,
      CaudalPublico caudal,
      List<ArchivoPublico> archivos) {
    public static PublicacionPublica de(PublicacionVisible p, List<ArchivoVisible> fs) {
      return new PublicacionPublica(
          p.id(),
          p.muestreoId(),
          p.cuerpoAguaId(),
          p.titulo(),
          p.articulo(),
          "TEXTO_PLANO",
          p.publicadoEn(),
          p.actualizadoEn(),
          p.fechaMuestreo(),
          new TurbidezPublica(p.ntu(), p.clasificacion()),
          new CaudalPublico(
              p.ancho(), p.profundidadMedia(), p.velocidadMedia(), p.areaTransversal(), p.caudal()),
          fs.stream()
              .map(a -> ArchivoPublico.de(a, "/api/public/publicaciones/" + p.id()))
              .toList());
    }
  }

  public record PuntoHistorico(
      Long publicacionId,
      String titulo,
      LocalDateTime fechaMuestreo,
      BigDecimal ntu,
      String clasificacion,
      BigDecimal caudal) {
    public static PuntoHistorico de(Historico h) {
      return new PuntoHistorico(
          h.publicacionId(), h.titulo(), h.fechaMuestreo(), h.ntu(), h.clasificacion(), h.caudal());
    }
  }

  public record DetalleCuerpoPublico(
      CuerpoPublico cuerpo,
      PublicacionPublica ultimoAnalisis,
      List<ArchivoPublico> galeria,
      PaginaResponse<PuntoHistorico> historial) {}

  public record EstadisticasPublicas(
      long departamentos,
      long municipios,
      long comunidades,
      long cuerposAgua,
      long publicaciones,
      long cuerposConMuestreos,
      Map<String, Long> distribucion) {
    public static EstadisticasPublicas de(Estadisticas e) {
      return new EstadisticasPublicas(
          e.departamentos(),
          e.municipios(),
          e.comunidades(),
          e.cuerposAgua(),
          e.publicaciones(),
          e.cuerposConMuestreos(),
          e.distribucion());
    }
  }
}
