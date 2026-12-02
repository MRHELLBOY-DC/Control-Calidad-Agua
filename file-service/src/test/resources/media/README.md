# Fixtures multimedia

Imágenes de 16×16 y videos azules de 32×32, creados para las pruebas del proyecto. No contienen datos de usuarios. PNG/JPEG/WEBP se generaron con Pillow; MP4 con libx264 y WEBM con libvpx-vp9 usando FFmpeg. Las pruebas Java usan estos archivos pequeños y no necesitan Python ni FFmpeg instalados.

Ejemplo equivalente de video: `ffmpeg -f lavfi -i color=c=blue:s=32x32:d=0.2 -an -c:v libx264 -pix_fmt yuv420p agua.mp4`; sustituir codec por libvpx-vp9 y salida por agua.webm para WEBM.
