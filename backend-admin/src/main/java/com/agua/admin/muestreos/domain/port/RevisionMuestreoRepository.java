package com.agua.admin.muestreos.domain.port;

import com.agua.admin.muestreos.domain.model.RevisionMuestreo;
import java.util.*;

public interface RevisionMuestreoRepository {
  RevisionMuestreo guardar(RevisionMuestreo revision);

  List<RevisionMuestreo> buscarPorMuestreos(Set<Long> ids);
}
