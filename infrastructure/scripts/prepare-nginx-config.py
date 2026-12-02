"""Permisos de lectura para configuraciones versionadas de Nginx sin root.

Los privados y el Compose resuelto permanecen fuera de este árbol.
"""
from pathlib import Path
import sys


def prepare(root):
    root = Path(root)
    if root.is_symlink() or not root.is_dir():
        raise ValueError('Directorio de configuración Nginx inválido.')
    paths = [root, *root.rglob('*')]
    if any(p.is_symlink() for p in paths):
        raise ValueError('No se admiten enlaces simbólicos en configuración Nginx.')
    for path in paths:
        path.chmod(0o755 if path.is_dir() else 0o644)


if __name__ == '__main__':
    prepare(sys.argv[1])
