package com.agua.files.archivos.infrastructure.controller;

import com.agua.files.archivos.domain.exception.ArchivoException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ErroresArchivo {
  @ExceptionHandler(ArchivoException.class)
  public ProblemDetail archivo(ArchivoException e) {
    var status =
        switch (e.motivo()) {
          case INVALIDO -> HttpStatus.BAD_REQUEST;
          case FORMATO -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
          case TAMANO -> HttpStatus.CONTENT_TOO_LARGE;
          case NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
          case CONFLICTO -> HttpStatus.CONFLICT;
          case ALMACENAMIENTO -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    return ProblemDetail.forStatusAndDetail(status, e.getMessage());
  }

  @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
  public ProblemDetail tamano(Exception e) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONTENT_TOO_LARGE, "Archivo demasiado grande");
  }

  @ExceptionHandler({
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
    org.springframework.web.bind.MissingRequestHeaderException.class,
    org.springframework.web.multipart.support.MissingServletRequestPartException.class
  })
  public ProblemDetail entrada(Exception e) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST, "Solicitud de archivo invalida");
  }
}
