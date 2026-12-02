"""Verifica dos contenedores públicos idénticos sin balanceador ni volúmenes.
Ejecutar desde raíz. --fixture-file permite verificar Range con la demostración E2E;
si estaba retirada, la republica temporalmente y restaura su estado al finalizar.
"""
import argparse,subprocess,json,time,hashlib
from http.client import RemoteDisconnected
from pathlib import Path
from urllib.request import Request,urlopen
from urllib.error import HTTPError,URLError
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--env-file',default='.env');parser.add_argument('--project',default='agua-verificacion')
parser.add_argument('--image',default='agua-frontend-public:local');parser.add_argument('--first-port',type=int,default=5176)
parser.add_argument('--backend-url',default='http://127.0.0.1:8080');parser.add_argument('--fixture-file')
args=parser.parse_args();names=['agua-public-verificacion-1','agua-public-verificacion-2'];created=[];restore=False;token=None;fixture=None
Path('tmp').mkdir(exist_ok=True)
def docker(*values):
 r=subprocess.run(['docker',*values],capture_output=True,text=True,encoding='utf-8')
 if r.returncode:raise RuntimeError('Docker: '+r.stderr[-1500:])
 return r.stdout

def http(base,route,method='GET',data=None,headers=None):
 try:
  with urlopen(Request(base+route,data=json.dumps(data).encode() if data is not None else None,headers=headers or {},method=method),timeout=15) as r:return r.status,dict(r.headers),r.read()
 except HTTPError as e:return e.code,dict(e.headers),e.read()

def admin(route,method='GET',data=None):
 status,_,body=http(args.backend_url,route,method,data,{'Content-Type':'application/json',**({'Authorization':'Bearer '+token} if token else {})})
 if status>=400:raise RuntimeError(method+' '+route+': HTTP '+str(status))
 return json.loads(body) if body else None
try:
 backend=docker('compose','--env-file',args.env_file,'-p',args.project,'-f','infrastructure/compose.yaml','ps','-q','backend-admin').strip()
 networks=json.loads(docker('inspect','--format','{{json .NetworkSettings.Networks}}',backend));network=next(x for x in networks if x.endswith(('frontend-network','acceso-local')))
 if args.fixture_file:
  cfg=dict(line.split('=',1) for line in Path(args.env_file).read_text('utf-8-sig').splitlines() if line and not line.startswith('#') and '=' in line)
  token=admin('/api/auth/login','POST',{'email':cfg['BOOTSTRAP_ADMIN_EMAIL'],'password':cfg['BOOTSTRAP_ADMIN_PASSWORD']})['accessToken']
  fixture=json.loads(Path(args.fixture_file).read_text('utf-8'));pub=admin('/api/publicaciones/'+str(fixture['ids']['publicacion']))
  assert pub['titulo']==fixture['names']['titulo'] and pub['muestreoId']==fixture['ids']['muestreo'],'El archivo no corresponde a una demostración verificada'
  restore=pub['estado']=='RETIRADA'
  if restore:admin('/api/publicaciones/'+str(pub['id'])+'/republicar','PATCH')
 for name in names:assert not docker('ps','-a','--filter','name=^/'+name+'$','--format','{{.Names}}').strip(),name+' ya existe'
 for i,name in enumerate(names):
  docker('run','-d','--name',name,'--network',network,'-p',f'127.0.0.1:{args.first_port+i}:80','-e','PUBLIC_API_UPSTREAM=http://backend-admin:8080','-e','PUBLIC_DIAGNOSTICS=true','-e','PUBLIC_INSTANCE_ID=portal-'+str(i+1),args.image);created.append(name)
 for i,name in enumerate(names):
  for _ in range(30):
   try:
    if http('http://127.0.0.1:'+str(args.first_port+i),'/healthz')[0]==200:break
   except (URLError,TimeoutError,RemoteDisconnected):pass
   if docker('inspect','--format','{{.State.Running}}',name).strip()!='true':raise RuntimeError('El contenedor no inició correctamente')
   time.sleep(.2)
  else:raise RuntimeError('El healthcheck no está disponible')
 ids=[docker('inspect','--format','{{.Image}}',n).strip() for n in names];assert len(set(ids))==1
 records=[]
 for i,name in enumerate(names):
  base='http://127.0.0.1:'+str(args.first_port+i);record={'instance':name,'requests':{}}
  for route in ['/healthz','/','/cuerpos-agua/1','/publicaciones/1','/estadisticas','/agua.svg','/api/public/estadisticas','/api/public/cuerpos-agua?page=0&size=1','/api/usuarios']:
   status,headers,body=http(base,route);assert status==(404 if route=='/api/usuarios' else 200),(route,status)
   assert headers.get('X-AquaControl-Instance')=='portal-'+str(i+1)
   record['requests'][route]={'status':status,'diagnostic':headers.get('X-AquaControl-Instance')}
   if route=='/':record['htmlHash']=hashlib.sha256(body).hexdigest()
   if route=='/api/public/estadisticas':record['stats']=json.loads(body)
  record['writeStatus']=http(base,'/api/public/cuerpos-agua','POST',{})[0];assert record['writeStatus']==405
  if fixture:
   route=f"/api/public/publicaciones/{fixture['ids']['publicacion']}/archivos/{fixture['ids']['videoEvidencia']}/contenido"
   status,headers,body=http(base,route,headers={'Range':'bytes=0-15'});assert status==206 and len(body)==16 and headers['Content-Range'].startswith('bytes 0-15/')
   assert body==Path('file-service/src/test/resources/media/agua.mp4').read_bytes()[:16]
   record['range']={'status':status,'bytes':len(body),'contentRange':headers['Content-Range']}
  records.append(record)
 assert records[0]['htmlHash']==records[1]['htmlHash'] and records[0]['stats']==records[1]['stats']
 if restore:
  admin('/api/publicaciones/'+str(fixture['ids']['publicacion'])+'/retirar','PATCH');restore=False
  for i in range(2):assert http('http://127.0.0.1:'+str(args.first_port+i),'/api/public/publicaciones/'+str(fixture['ids']['publicacion']))[0]==404
 for _ in range(20):
  health=[docker('inspect','--format','{{.State.Health.Status}}',n).strip() for n in names]
  if health==['healthy','healthy']:break
  time.sleep(1)
 assert health==['healthy','healthy']
 diag_name='agua-public-verificacion-sin-diagnostico'
 assert not docker('ps','-a','--filter','name=^/'+diag_name+'$','--format','{{.Names}}').strip()
 docker('run','-d','--name',diag_name,args.image);created.append(diag_name)
 for _ in range(30):
  check=subprocess.run(['docker','exec',diag_name,'wget','-S','-O','/dev/null','http://127.0.0.1/healthz'],capture_output=True,text=True,encoding='utf-8')
  if check.returncode==0:break
  time.sleep(.2)
 assert check.returncode==0 and 'X-AquaControl-Instance' not in check.stdout+check.stderr
 for variable,value in [('PUBLIC_INSTANCE_ID','bad id'),('PUBLIC_API_UPSTREAM','http://backend-admin:8080/ruta')]:
  invalid=subprocess.run(['docker','run','--rm','-e',variable+'='+value,args.image],capture_output=True,text=True,encoding='utf-8')
  assert invalid.returncode!=0,'La configuración inválida debe rechazarse'
 result={'success':True,'imageId':ids[0],'identicalImage':True,'identicalHtml':True,'sameBackend':True,'health':health,'instances':records,'rangeVerified':bool(fixture),'diagnosticsDefaultOff':True,'invalidEnvironmentRejected':True}
 Path('tmp/public-docker-resultados.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
 print('Dos instancias verificadas: misma imagen/HTML/backend, healthcheck, SPA, diagnóstico, solo GET y Range' if fixture else 'Dos instancias verificadas: misma imagen/HTML/backend, healthcheck, SPA, diagnóstico y solo GET')
except Exception:
 for name in created:
  r=subprocess.run(['docker','logs',name],capture_output=True,text=True,encoding='utf-8');Path('tmp/'+name+'-logs.txt').write_text(r.stdout+r.stderr,encoding='utf-8')
 raise
finally:
 try:
  if restore:admin('/api/publicaciones/'+str(fixture['ids']['publicacion'])+'/retirar','PATCH')
 finally:
  for name in created:docker('rm','-f',name)
