"""Reproduce integración CI con MySQL desechable. Nunca usa .env ni la DB desplegada."""
import os
from pathlib import Path
import subprocess
import time
import uuid

ROOT = Path(__file__).resolve().parents[2]
os.chdir(ROOT)
Path('tmp').mkdir(exist_ok=True)
suffix = uuid.uuid4().hex[:8]
network = 'aquacontrol-ci-test-' + suffix
database = network + '-mysql'
tests = network + '-tests'


def run(*args, **kwargs):
    return subprocess.run(args, check=True, text=True, capture_output=True, **kwargs).stdout


try:
    with open('tmp/cicd-it-build.log', 'w', encoding='utf8') as log:
        subprocess.run(['docker', 'build', '--target', 'build', '-t', 'aquacontrol-backend-ci:local', 'backend-admin'],
                       stdout=log, stderr=subprocess.STDOUT, check=True)
    run('docker', 'network', 'create', network)
    run('docker', 'run', '-d', '--name', database, '--network', network, '--tmpfs', '/var/lib/mysql:rw,size=1g',
        '-e', 'MYSQL_DATABASE=agua_ci', '-e', 'MYSQL_USER=agua_ci', '-e', 'MYSQL_PASSWORD=ci-disposable-password',
        '-e', 'MYSQL_ROOT_PASSWORD=ci-disposable-root', 'mysql:8.4')
    for attempt in range(90):
        ping = subprocess.run(['docker','exec','-e','MYSQL_PWD=ci-disposable-password',database,
                              'mysql','-h','127.0.0.1','-uagua_ci','agua_ci','-e','SELECT 1'], capture_output=True)
        if ping.returncode == 0:
            break
        time.sleep(2)
    else:
        raise RuntimeError('MySQL temporal no está disponible.')
    run('docker', 'exec', '-e', 'MYSQL_PWD=ci-disposable-root', database, 'mysql', '-uroot',
        '-e', 'SET GLOBAL log_bin_trust_function_creators=1')
    run('docker', 'create', '--name', tests, '--network', network,
        '-e', f'DB_URL=jdbc:mysql://{database}:3306/agua_ci?connectionTimeZone=UTC&allowPublicKeyRetrieval=true&useSSL=false',
        '-e', 'DB_USERNAME=agua_ci', '-e', 'DB_PASSWORD=ci-disposable-password',
        '-e', 'BOOTSTRAP_ADMIN_ENABLED=false', '-e', 'FILE_SERVICE_ENABLED=false',
        '--mount', 'type=volume,source=aquacontrol-ci-maven-cache,target=/root/.m2',
        'aquacontrol-backend-ci:local', 'sh', './mvnw', '-B', '-ntp', '-Pmysql-it', 'verify')
    with open('tmp/cicd-mysql-tests.log', 'w', encoding='utf8') as log:
        subprocess.run(['docker', 'start', '-a', tests], stdout=log, stderr=subprocess.STDOUT, check=True)
    code = run('docker', 'inspect', tests, '-f', '{{.State.ExitCode}}').strip()
    reports = Path('tmp/cicd-failsafe-reports') / suffix
    reports.mkdir(parents=True)
    run('docker', 'cp', tests + ':/workspace/target/failsafe-reports/.', str(reports))
    if code != '0':
        raise RuntimeError('Integración falló. Revisar tmp/cicd-mysql-tests.log')
    print('Integración MySQL temporal: aprobada; reportes tmp/cicd-failsafe-reports.')
finally:
    for container in (tests, database):
        subprocess.run(['docker', 'rm', '-f', container], capture_output=True)
    subprocess.run(['docker', 'network', 'rm', network], capture_output=True)
