package com.agua.files.archivos.infrastructure.storage;

import static com.agua.files.archivos.domain.exception.ArchivoException.Motivo.*;

import com.agua.files.archivos.domain.exception.ArchivoException;
import com.agua.files.archivos.domain.model.FormatoArchivo;
import com.agua.files.archivos.domain.port.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.*;

/**
 * Decodificacion de imagen y validacion estructural de contenedores de video. No ejecuta contenido.
 */
public class InspectorMultimedia implements InspectorContenido {
  private final long maxPixeles;

  public InspectorMultimedia(long maxPixeles) {
    this.maxPixeles = maxPixeles;
  }

  public FormatoArchivo inspeccionar(ArchivoTemporal temporal) {
    try (var in = temporal.abrir()) {
      byte[] header = in.readNBytes(64);
      if (header.length >= 12
          && ascii(header, 0, 4).equals("RIFF")
          && ascii(header, 8, 4).equals("WEBP")) return imagen(temporal, FormatoArchivo.WEBP);
      if (header.length >= 8 && header[0] == (byte) 0x89 && ascii(header, 1, 3).equals("PNG"))
        return imagen(temporal, FormatoArchivo.PNG);
      if (header.length >= 3
          && header[0] == (byte) 0xff
          && header[1] == (byte) 0xd8
          && header[2] == (byte) 0xff) return imagen(temporal, FormatoArchivo.JPEG);
      if (header.length >= 12 && ascii(header, 4, 4).equals("ftyp")) {
        mp4(temporal);
        return FormatoArchivo.MP4;
      }
      if (header.length >= 4 && ByteBuffer.wrap(header).getInt() == 0x1a45dfa3) {
        webm(temporal);
        return FormatoArchivo.WEBM;
      }
      throw invalido();
    } catch (ArchivoException e) {
      throw e;
    } catch (Exception e) {
      throw invalido();
    }
  }

  private ArchivoException invalido() {
    return new ArchivoException(FORMATO, "Contenido multimedia no permitido o danado");
  }

  private static String ascii(byte[] b, int off, int n) {
    return new String(b, off, n, StandardCharsets.ISO_8859_1);
  }

  private FormatoArchivo imagen(ArchivoTemporal temporal, FormatoArchivo formato)
      throws IOException {
    try (var raw = temporal.abrir();
        var input = ImageIO.createImageInputStream(raw)) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw invalido();
      var reader = readers.next();
      try {
        reader.setInput(input, true, true);
        long w = reader.getWidth(0), h = reader.getHeight(0);
        if (w <= 0 || h <= 0 || w * h > maxPixeles)
          throw new ArchivoException(TAMANO, "Imagen excede el limite de pixeles");
        if (reader.read(0) == null) throw invalido();
      } finally {
        reader.dispose();
      }
    }
    return formato;
  }

  private void mp4(ArchivoTemporal temporal) throws IOException {
    boolean ftyp = false, moov = false, mdat = false, video = false;
    long total = temporal.tamano(), pos = 0;
    try (var raw = temporal.abrir();
        var in = new DataInputStream(raw)) {
      while (pos < total) {
        if (total - pos < 8) throw invalido();
        long size = Integer.toUnsignedLong(in.readInt());
        String type = ascii(in.readNBytes(4), 0, 4);
        long head = 8;
        if (size == 1) {
          size = in.readLong();
          head = 16;
        }
        if (size == 0) size = total - pos;
        if (size < head || size > total - pos) throw invalido();
        long body = size - head;
        if (type.equals("ftyp")) {
          if (ftyp || pos != 0 || body < 8 || body > 1024) throw invalido();
          byte[] brands = in.readNBytes((int) body);
          String brand = ascii(brands, 0, 4);
          ftyp =
              Set.of("isom", "iso2", "mp41", "mp42", "avc1", "M4V ", "dash", "iso5", "iso6")
                  .contains(brand);
        } else if (type.equals("moov")) {
          if (body < 8 || body > 16 * 1024 * 1024) throw invalido();
          byte[] movie = in.readNBytes((int) body);
          video = contenedor(movie, 0, movie.length, 0);
          moov = true;
        } else {
          if (type.equals("mdat") && body > 0) mdat = true;
          in.skipNBytes(body);
        }
        pos += size;
      }
    }
    if (!ftyp || !moov || !mdat || !video) throw invalido();
  }

  private boolean contenedor(byte[] bytes, int begin, int end, int depth) {
    if (depth > 8) throw invalido();
    boolean video = false;
    int p = begin;
    while (p < end) {
      if (end - p < 8) throw invalido();
      long length = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, p, 4).getInt());
      String type = ascii(bytes, p + 4, 4);
      if (length < 8 || length > end - p) throw invalido();
      int finish = p + (int) length;
      if (type.equals("hdlr") && length >= 20 && ascii(bytes, p + 16, 4).equals("vide"))
        video = true;
      if (Set.of("trak", "mdia", "minf", "stbl").contains(type))
        video |= contenedor(bytes, p + 8, finish, depth + 1);
      p = finish;
    }
    return video;
  }

  private record Element(long id, long size, int header) {}

  private Element elemento(DataInputStream in, long remaining) throws IOException {
    int first = in.readUnsignedByte();
    int idLength = longitud(first, 4);
    long id = first;
    for (int i = 1; i < idLength; i++) id = (id << 8) | in.readUnsignedByte();
    int f = in.readUnsignedByte();
    int sizeLength = longitud(f, 8);
    long size = f & ((1 << (8 - sizeLength)) - 1);
    boolean unknown = size == ((1L << (8 - sizeLength)) - 1);
    for (int i = 1; i < sizeLength; i++) {
      int b = in.readUnsignedByte();
      unknown &= b == 255;
      size = (size << 8) | b;
    }
    int head = idLength + sizeLength;
    if (unknown) size = remaining - head;
    if (size < 0 || size > remaining - head) throw invalido();
    return new Element(id, size, head);
  }

  private int longitud(int b, int max) {
    int n = 1, mask = 128;
    while (n <= max && (b & mask) == 0) {
      n++;
      mask >>= 1;
    }
    if (n > max) throw invalido();
    return n;
  }

  private void webm(ArchivoTemporal temporal) throws IOException {
    try (var in = new DataInputStream(temporal.abrir())) {
      var header = elemento(in, temporal.tamano());
      if (header.id != 0x1a45dfa3L || header.size > 4096) throw invalido();
      byte[] ebml = in.readNBytes((int) header.size);
      boolean webm = false;
      try (var h = new DataInputStream(new ByteArrayInputStream(ebml))) {
        long left = ebml.length;
        while (left > 0) {
          var e = elemento(h, left);
          if (e.id == 0x4282L) {
            webm = ascii(h.readNBytes((int) e.size), 0, (int) e.size).equals("webm");
          } else h.skipNBytes(e.size);
          left -= e.size + e.header;
        }
      }
      long left = temporal.tamano() - header.header - header.size;
      var segment = elemento(in, left);
      if (segment.id != 0x18538067L) throw invalido();
      left = segment.size;
      boolean tracks = false, cluster = false;
      while (left > 0) {
        var e = elemento(in, left);
        if (e.id == 0x1654ae6bL) {
          if (e.size > 1024 * 1024) throw invalido();
          byte[] track = in.readNBytes((int) e.size);
          String text = ascii(track, 0, track.length);
          tracks = text.contains("V_VP8") || text.contains("V_VP9") || text.contains("V_AV1");
        } else {
          if (e.id == 0x1f43b675L && e.size > 0) cluster = true;
          in.skipNBytes(e.size);
        }
        left -= e.size + e.header;
      }
      if (!webm || !tracks || !cluster) throw invalido();
    }
  }
}
