"""Huella de nombres y contenido SQL, independiente de rutas de release."""
import hashlib
from pathlib import Path
import sys
from zipfile import ZipFile

path = Path(sys.argv[1])
digest = hashlib.sha256()
if path.is_dir():
    entries = [(p.name, p.read_bytes()) for p in path.glob('*.sql')]
else:
    with ZipFile(path) as jar:
        prefix = 'BOOT-INF/classes/db/migration/'
        entries = [(n.removeprefix(prefix), jar.read(n)) for n in jar.namelist()
                   if n.startswith(prefix) and n.endswith('.sql')]
if not entries:
    raise SystemExit('No se encontraron migraciones; detener despliegue.')
for name, content in sorted(entries):
    # Git normaliza CRLF a LF; un cambio de plataforma no es una nueva migración.
    content = content.replace(b'\r\n', b'\n').replace(b'\r', b'\n')
    digest.update(name.encode() + b'\0' + content + b'\0')
print(digest.hexdigest())
