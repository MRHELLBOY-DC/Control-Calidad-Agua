"""Valida el recibo oficial de GitHub. No acepta pruebas locales como autorización CD."""
import json
import re
import sys

REPOSITORY = 'MRHELLBOY-DC/Control-Calidad-Agua'


def authorized(run, sha):
    return bool(
        re.fullmatch(r'[a-f0-9]{40}', sha)
        and run.get('conclusion') == 'success'
        and run.get('head_sha') == sha
        and run.get('head_branch') == 'main'
        and run.get('event') in ('push', 'workflow_dispatch')
        and run.get('path') == '.github/workflows/ci.yml'
        and run.get('repository', {}).get('full_name') == REPOSITORY
        and run.get('head_repository', {}).get('full_name') == REPOSITORY
    )


if __name__ == '__main__':
    if len(sys.argv) != 2 or not authorized(json.load(sys.stdin), sys.argv[1]):
        raise SystemExit('El commit no tiene CI confiable exitoso.')
