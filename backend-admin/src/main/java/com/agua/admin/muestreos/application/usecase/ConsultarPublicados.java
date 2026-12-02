package com.agua.admin.muestreos.application.usecase;

import com.agua.admin.muestreos.domain.model.Muestreo;
import java.util.List;

public interface ConsultarPublicados {
  List<Muestreo> ejecutar();
}
