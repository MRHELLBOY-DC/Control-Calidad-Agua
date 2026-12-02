package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ArquitecturaDominioTest {
  @Test
  void dominioNoImportaFrameworksNiCapasExternas() throws Exception {
    var prohibido =
        Pattern.compile(
            "import\\s+(org\\.springframework|jakarta\\.persistence|org\\.hibernate|com\\.agua\\.admin\\.[^;]+\\.(application|infrastructure)\\.)");
    try (var fuentes = Files.walk(Path.of("src/main/java/com/agua/admin"))) {
      for (var p :
          fuentes
              .filter(p -> p.toString().contains("domain") && p.toString().endsWith(".java"))
              .toList()) assertFalse(prohibido.matcher(Files.readString(p)).find(), p.toString());
    }
  }
}
