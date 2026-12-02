"""Ejecuta SeguridadHttpIT con MySQL existente, sin publicar su puerto.
Crea exclusivamente un contenedor de pruebas temporal y lo elimina al terminar.
Los registros de las pruebas se revierten mediante transacciones.
"""
import argparse
import json
import os
import subprocess
import uuid
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--todos', action='store_true', help='Ejecutar todos los IT existentes, no solo seguridad')
options = parser.parse_args()
Path('tmp').mkdir(exist_ok=True)
name = 'agua-seguridad-it-' + uuid.uuid4().hex[:8]
log_path = Path('tmp/devops-mysql-it-todos.log' if options.todos else 'tmp/devops-seguridad-it.log')
created = False

def run(*args, **options):
    result = subprocess.run(args, capture_output=True, text=True, encoding='utf8', **options)
    if result.returncode:
        raise RuntimeError('Falló una operación Docker; revisar el entorno local (credenciales omitidas).')
    return result.stdout

try:
    with Path('tmp/devops-it-build.log').open('w', encoding='utf8') as buildlog:
        result = subprocess.run(['docker','build','--target','build','-t','agua-backend-admin-tests:local','backend-admin'],
                                stdout=buildlog,stderr=subprocess.STDOUT)
        assert result.returncode == 0, 'Fallo del build de pruebas; revisar tmp/devops-it-build.log'
    backend = run('docker','compose','ps','-q','backend-admin').strip()
    obj = json.loads(run('docker','inspect',backend))[0]
    values = dict(x.split('=',1) for x in obj['Config']['Env'])
    keys = ['DB_URL','DB_USERNAME','DB_PASSWORD','JWT_SECRET','JWT_ISSUER','JWT_AUDIENCE','FILE_SERVICE_KEY']
    child = os.environ.copy()
    child.update({k:values[k] for k in keys})
    child.update(FILE_SERVICE_ENABLED='false', BOOTSTRAP_ADMIN_ENABLED='false')
    networks = list(obj['NetworkSettings']['Networks'])
    front = next(x for x in networks if x.endswith('_frontend-network'))
    database = next(x for x in networks if x.endswith('_database-network'))
    args = ['docker','create','--name',name,'--network',front]
    for key in keys + ['FILE_SERVICE_ENABLED','BOOTSTRAP_ADMIN_ENABLED']:
        args += ['--env',key]
    args += ['agua-backend-admin-tests:local','sh','./mvnw','-B','-ntp','-Pmysql-it']
    if not options.todos:
        args += ['-Dit.test=SeguridadHttpIT']
    args += ['verify']
    run(*args,env=child)
    created = True
    run('docker','network','connect',database,name)
    with log_path.open('w',encoding='utf8') as log:
        subprocess.run(['docker','start','-a',name],stdout=log,stderr=subprocess.STDOUT)
    status = int(run('docker','inspect','--format','{{.State.ExitCode}}',name))
    assert status == 0, 'Fallaron pruebas: revisar el log local '+str(log_path)
    print('Integración MySQL y unitarios backend aprobados. Log local:',log_path)
finally:
    if created:
        subprocess.run(['docker','rm','-f',name],capture_output=True,check=True)
