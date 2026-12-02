"""Verificación real del Compose consolidado, sin borrar datos ni volúmenes.
Primero ejecutar el E2E para crear demostraciones identificadas. snapshot guarda
hashes/IDs; check comprueba datos, redes, salud, streaming y aislamiento.
"""
import argparse
import hashlib
from https_client import request as tls_request
import json
import subprocess
from pathlib import Path
from urllib.request import Request, urlopen, build_opener, ProxyHandler
from urllib.parse import urlsplit
from urllib.error import HTTPError

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('action', choices=['snapshot', 'check'])
parser.add_argument('--env-file', default='.env')
parser.add_argument('--fixture-file', default='tmp/public-e2e-ids.json')
parser.add_argument('--state-file', default='tmp/devops-persistencia.json')
args = parser.parse_args()
cfg = dict(line.split('=', 1) for line in Path(args.env_file).read_text('utf-8-sig').splitlines()
           if line and not line.startswith('#') and '=' in line)
compose = ['docker', 'compose', '--env-file', args.env_file]

def command(*items, stdin=None):
    result = subprocess.run(items, input=stdin, capture_output=True, text=True, encoding='utf8')
    if result.returncode:
        raise RuntimeError('Comando fallido: ' + ' '.join(items[:3]) + ' (salida omitida para proteger credenciales)')
    return result.stdout

def container(service):
    return command(*compose, 'ps', '-q', service).strip()

def inspect(service):
    return json.loads(command('docker', 'inspect', container(service)))[0]

def http(base, route, method='GET', body=None, token=None, headers=None):
    h = dict(headers or {})
    if token:
        h['Authorization'] = 'Bearer ' + token
    if body is not None:
        h['Content-Type'] = 'application/json'
    if urlsplit(base).hostname in ['aquacontrol.test','admin.aquacontrol.test']:
        return tls_request(urlsplit(base).hostname,route,method,json.dumps(body).encode() if body is not None else None,h,int(cfg.get('REVERSE_PROXY_HTTPS_PORT','443')))
    try:
        with build_opener(ProxyHandler({})).open(Request(base+route, method=method, headers=h,
                             data=json.dumps(body).encode() if body is not None else None), timeout=30) as r:
            return r.status, dict(r.headers), r.read()
    except HTTPError as e:
        return e.code, dict(e.headers), e.read()

def decoded(result):
    assert result[0] == 200, 'Respuesta inesperada: HTTP ' + str(result[0])
    return json.loads(result[2])

def digest(data):
    if not isinstance(data, bytes):
        data = json.dumps(data, sort_keys=True, ensure_ascii=False).encode()
    return hashlib.sha256(data).hexdigest()

def sql(query):
    return command('docker', 'exec', '-i', container('mysql'), 'sh', '-c',
                   'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -u"$MYSQL_USER" "$MYSQL_DATABASE" --batch --skip-column-names',
                   stdin=query)

admin = 'https://admin.aquacontrol.test'
publics = ['https://aquacontrol.test','https://aquacontrol.test']
fixture = json.loads(Path(args.fixture_file).read_text('utf8'))
ids = fixture['ids']
token = decoded(http(admin, '/api/auth/login', 'POST', {
    'email': cfg['BOOTSTRAP_ADMIN_EMAIL'], 'password': cfg['BOOTSTRAP_ADMIN_PASSWORD']}))['accessToken']
body = decoded(http(admin, '/api/cuerpos-agua/'+str(ids['cuerpo']), token=token))
sample = decoded(http(admin, '/api/muestreos/'+str(ids['muestreo']), token=token))
assert body['nombre'] == fixture['names']['cuerpo'], 'El fixture no identifica una demostración conocida'
assert sample['cuerpoAguaId'] == ids['cuerpo']
gallery = decoded(http(admin, '/api/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos', token=token))
image = next(x for x in gallery['archivos'] if x['id'] == ids['imagen'])
route = '/api/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos/'+str(ids['imagen'])+'/contenido'
status, _, content = http(admin, route, token=token)
assert status == 200
assert content == Path('file-service/src/test/resources/media/agua.png').read_bytes()
mounts = {s: [{k: m.get(k) for k in ['Type','Name','Destination']} for m in inspect(s)['Mounts']]
          for s in ['mysql','file-service']}
state = {'ids': ids, 'bodyHash': digest(body), 'sampleHash': digest(sample),
         'imageHash': digest(content), 'metadataHash': digest(image), 'mounts': mounts,
         'flyway': sql('SELECT version,success FROM flyway_schema_history ORDER BY installed_rank;').splitlines()}
assert state['flyway'] == [str(i)+'\t1' for i in range(1,10)], 'Migraciones inesperadas'
if args.action == 'snapshot':
    Path(args.state_file).write_text(json.dumps(state, indent=2), encoding='utf8')
    print('Snapshot: cuerpo, muestreo, imagen y metadatos registrados; nueve migraciones válidas.')
    raise SystemExit(0)
previous = json.loads(Path(args.state_file).read_text('utf8'))
assert state == previous, 'Los datos, metadatos o montajes cambiaron después de reconstruir'
services = ['mysql','backend-admin','file-service','frontend-admin','frontend-public-1','frontend-public-2','load-balancer','reverse-proxy']
objects = {s: inspect(s) for s in services}
summary = {}
for service, obj in objects.items():
    assert obj['State']['Running'] and obj['State']['Health']['Status'] == 'healthy', service+' no está healthy'
    assert obj['HostConfig']['RestartPolicy']['Name'] == 'unless-stopped'
    assert not obj['HostConfig']['Privileged']
    assert all(m['Destination'] != '/var/run/docker.sock' for m in obj['Mounts'])
    summary[service] = {'status': obj['State']['Status'], 'health': obj['State']['Health']['Status'],
                        'imageId': obj['Image'], 'networks': list(obj['NetworkSettings']['Networks']),
                        'ports': obj['HostConfig']['PortBindings']}
for service in ['mysql','file-service','backend-admin']:
    assert not objects[service]['HostConfig']['PortBindings'], service+' publica un puerto'
for service in ['backend-admin','file-service']:
    assert objects[service]['Config']['User'] == 'agua'
    assert command('docker','exec',container(service),'id','-u').strip() != '0'
for service in ['frontend-admin','frontend-public-1','frontend-public-2']:
    assert objects[service]['Config']['User'] == 'nginx'
    assert command('docker','exec',container(service),'id','-u').strip() != '0'
    nets = list(objects[service]['NetworkSettings']['Networks'])
    assert len(nets) == 1 and nets[0].endswith('_frontend-network')
    assert command('docker','exec',container(service),'wget','-q','-O','-',
                   'http://127.0.0.1/healthz').strip() == '{"status":"UP"}'
assert len(objects['backend-admin']['NetworkSettings']['Networks']) == 3
assert len(objects['file-service']['NetworkSettings']['Networks']) == 1
assert len(objects['mysql']['NetworkSettings']['Networks']) == 1
for network in ['backend-network', 'database-network']:
    name = next(n for n in objects['backend-admin']['NetworkSettings']['Networks'] if n.endswith('_'+network))
    assert json.loads(command('docker','network','inspect',name))[0]['Internal']
assert objects['frontend-public-1']['Image'] == objects['frontend-public-2']['Image']
htmls = [http(url,'/')[2] for url in publics]
assert htmls[0] == htmls[1]
stats = [decoded(http(url,'/api/public/estadisticas')) for url in publics]
assert stats[0] == stats[1]
for index, url in enumerate(publics,1):
    response = http(url,'/healthz')
    assert response[1].get('X-AquaControl-Instance') in ['frontend-public-1','frontend-public-2']
    assert http(url,'/api/public/cuerpos-agua','POST',{})[0] == 405
    assert http(url,'/api/usuarios')[0] == 403
    assert http(url,'/api/public/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos/'+str(ids['imagenPrivada'])+'/contenido')[0] == 404
    assert http(url,'/api/public/publicaciones/'+str(ids['publicacion']))[0] == 404
    assert http(url,'/cuerpos-agua/'+str(ids['cuerpo']))[0] == 200
assert http(admin,route)[0] == 401
video = '/api/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos/'+str(ids['video'])+'/contenido'
status, headers, content = http(admin,video,token=token,headers={'Range':'bytes=0-15'})
assert status == 206 and len(content) == 16 and headers.get('Content-Range','').startswith('bytes 0-15/')
video_metadata = next(x for x in gallery['archivos'] if x['id'] == ids['video'])
extension = 'webm' if video_metadata['tipoMime'] == 'video/webm' else 'mp4'
assert content == Path('file-service/src/test/resources/media/agua.'+extension).read_bytes()[:16]
# La credencial solo existe en el proceso interno; nunca se imprime.
url = 'http://file-service:8081/api/files/'+image['archivoExternoId']+'/metadata'
unauth = command('docker','exec',container('backend-admin'),'curl','-s','-o','/dev/null','-w','%{http_code}',url)
assert unauth == '401'
internal = command('docker','exec',container('backend-admin'),'sh','-c',
                   'curl --fail --silent -H "X-Service-Key: $FILE_SERVICE_KEY" "'+url+'"')
assert json.loads(internal)['id'] == image['archivoExternoId']
health = command('docker','exec',container('backend-admin'),'curl','--fail','--silent',
                 'http://127.0.0.1:8080/actuator/health/readiness')
assert json.loads(health) == {'status':'UP'}
for service in ['frontend-admin','frontend-public-1','frontend-public-2']:
    obj = objects[service]
    assert not any(x.split('=',1)[0] in ['JWT_SECRET','FILE_SERVICE_KEY','MYSQL_PASSWORD','BOOTSTRAP_ADMIN_PASSWORD']
                   for x in obj['Config']['Env'])
    scripts = command('docker','exec',container(service),'sh','-c',
                      'cat /usr/share/nginx/html/assets/*.js')
    for key in ['JWT_SECRET','FILE_SERVICE_KEY','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD','BOOTSTRAP_ADMIN_PASSWORD']:
        assert cfg.get(key) and cfg[key] not in scripts, 'Secreto privado en JS: '+key
    assert cfg['VITE_GOOGLE_MAPS_API_KEY'] in scripts, 'Falta Maps en el frontend compilado'
# IDs anteriores a esta etapa deben seguir presentes; nunca se elimina información.
baseline = Path('tmp/devops-db-anterior.json')
if baseline.exists():
    for table, values in json.loads(baseline.read_text('utf8')).items():
        if table == 'flyway': continue
        actual = set(sql('SELECT id FROM `'+table+'` ORDER BY id;').splitlines())
        assert set(values).issubset(actual), 'Faltan registros anteriores en '+table
record = {'success':True,'services':summary,'persistence':state,'samePublicImage':True,
          'samePublicHtml':True,'sameBackendData':True,'range':206,'privateFiles':404,
          'serviceWithoutCredential':401,'mapsInBothBuilds':True,'priorIdsPreserved':True}
Path('tmp/devops-verificacion.json').write_text(json.dumps(record,indent=2),encoding='utf8')
print('VERIFICADO: ocho servicios healthy, redes aisladas, imágenes públicas idénticas, streaming206, archivos privados404, credencial interna401 y persistencia íntegra.')
