package com.agua.admin.shared.infrastructure.web;

import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.usuarios.domain.exception.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class ApiExceptionHandler {
  @ExceptionHandler(com.agua.admin.archivos.domain.exception.ServicioArchivosException.class)
  public ProblemDetail archivoRemoto(
      com.agua.admin.archivos.domain.exception.ServicioArchivosException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(e.estado()), e.getMessage());
  }

  @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
  public ProblemDetail archivoGrande(Exception e) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONTENT_TOO_LARGE, "Archivo demasiado grande");
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ProblemDetail> autenticacion(AuthenticationException ex) {
    return ResponseEntity.status(401)
        .header("WWW-Authenticate", "Bearer")
        .body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Credenciales invalidas"));
  }

  @ExceptionHandler(
      com.agua.admin.salidascampo.domain.exception.AccesoSalidaDenegadoException.class)
  public ProblemDetail accesoSalida(
      com.agua.admin.salidascampo.domain.exception.AccesoSalidaDenegadoException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Acceso denegado");
  }

  @ExceptionHandler(com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class)
  public ProblemDetail accesoMuestreo(
      com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Acceso denegado");
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ProblemDetail acceso(AccessDeniedException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Acceso denegado");
  }

  @ExceptionHandler(UsuarioNoEncontradoException.class)
  public ProblemDetail ausente(UsuarioNoEncontradoException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Usuario no encontrado");
  }

  @ExceptionHandler(ConflictoUsuarioException.class)
  public ProblemDetail conflicto(ConflictoUsuarioException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
  }

  @ExceptionHandler(com.agua.admin.shared.domain.exception.RecursoNoEncontradoException.class)
  public ProblemDetail catalogoAusente(
      com.agua.admin.shared.domain.exception.RecursoNoEncontradoException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler(com.agua.admin.shared.domain.exception.ConflictoRecursoException.class)
  public ProblemDetail catalogoConflicto(
      com.agua.admin.shared.domain.exception.ConflictoRecursoException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
  }

  @ExceptionHandler(ReglaNegocioException.class)
  public ProblemDetail negocio(ReglaNegocioException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  @ExceptionHandler({
    MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    HandlerMethodValidationException.class,
    jakarta.validation.ConstraintViolationException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class
  })
  public ProblemDetail entrada(Exception ex) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST, "Solicitud invalida; revise los campos enviados");
  }
}
