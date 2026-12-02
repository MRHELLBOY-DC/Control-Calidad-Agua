package com.agua.admin.muestreos.application.service;

import com.agua.admin.muestreos.application.usecase.ConsultarPublicados;
import com.agua.admin.muestreos.domain.model.Muestreo;
import com.agua.admin.muestreos.domain.port.MuestreoPublicoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarPublicadosService implements ConsultarPublicados {
  private final MuestreoPublicoRepository publicaciones;

  public ConsultarPublicadosService(MuestreoPublicoRepository publicaciones) {
    this.publicaciones = publicaciones;
  }

  public List<Muestreo> ejecutar() {
    return publicaciones.buscarPublicados();
  }
}
