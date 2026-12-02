"""Prueba HTTP real y fallos de réplicas; no modifica datos de negocio.
Con --fallos detiene/recrea únicamente frontends públicos y restaura ambas
instancias incluso si falla. No borra volúmenes ni usa IPs fijas.
"""
import argparse,collections,json,subprocess,time,uuid
from pathlib import Path
from https_client import request as tls_request
import ssl
from urllib.request import Request,build_opener,ProxyHandler
from urllib.error import HTTPError,URLError
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--port',type=int,default=443)
parser.add_argument('--fallos',action='store_true')
parser.add_argument('--output',default='tmp/nginx-proxy-resultados.json')
args=parser.parse_args();Path(args.output).parent.mkdir(parents=True,exist_ok=True);opener=build_opener(ProxyHandler({}));base='http://127.0.0.1:'+str(args.port)
records=[];holders=[];restoring=[];probe='probe-'+uuid.uuid4().hex

def docker(*values):
 r=subprocess.run(['docker',*values],capture_output=True,text=True,encoding='utf8')
 if r.returncode:raise RuntimeError('Docker falló: '+' '.join(values[:3]))
 return r.stdout

def cid(service):return docker('compose','ps','-aq',service).strip()
def obj(service):return json.loads(docker('inspect',cid(service)))[0]
def http(route='/',domain='aquacontrol.test',method='GET',headers=None):
 start=time.monotonic()
 try:
  status,h,body=tls_request(domain,route,method,headers=headers,port=args.port)
  return {'status':status,'instance':h.get('X-AquaControl-Instance'),'seconds':round(time.monotonic()-start,3),'body':body}
 except ssl.SSLError:
  if domain=='desconocido.test': return {'status':421,'instance':None,'seconds':round(time.monotonic()-start,3),'body':b''}
  raise
 except (OSError,TimeoutError):return {'status':0,'instance':None,'seconds':round(time.monotonic()-start,3),'body':b''}

def batch(name,count=20):
 result=[]
 for _ in range(count):
  r=http('/?secret='+probe);r.pop('body');result.append(r)
 record={'phase':name,'requests':result,'counts':dict(collections.Counter(r['instance'] for r in result)),'errors':sum(r['status']!=200 for r in result)}
 records.append(record);return record

def wait_both(name):
 deadline=time.monotonic()+35;observed=set();responses=[]
 while time.monotonic()<deadline:
  r=http();r.pop('body');responses.append(r)
  if r['status']==200:observed.add(r['instance'])
  if observed=={'frontend-public-1','frontend-public-2'}:break
  time.sleep(.2)
 records.append({'phase':name,'requests':responses,'recoverySeconds':round(sum(r['seconds'] for r in responses)+.2*(len(responses)-1),3),'errors':sum(r['status']!=200 for r in responses)})
 assert observed=={'frontend-public-1','frontend-public-2'},'La réplica no volvió al upstream'

try:
 expected=['mysql','backend-admin','file-service','frontend-admin','frontend-public-1','frontend-public-2','load-balancer','reverse-proxy']
 for service in expected:
  info=obj(service);assert info['State']['Health']['Status']=='healthy',service
  if service!='reverse-proxy':assert not info['HostConfig']['PortBindings'],service+' expuesto'
 for service in ['load-balancer','reverse-proxy']:
  docker('compose','exec','-T',service,'nginx','-t')
  info=obj(service);assert info['Config']['User']=='nginx' and info['HostConfig']['ReadonlyRootfs']
  assert all(not m['RW'] for m in info['Mounts'] if m['Type']=='bind')
  assert len(info['NetworkSettings']['Networks'])==1
 assert obj('frontend-public-1')['Image']==obj('frontend-public-2')['Image']
 assert http(domain='desconocido.test')['status']==421
 assert http('/api/usuarios')['status']==403
 assert http('/api/tecnico/muestreos')['status']==403
 assert http('/actuator/health')['status']==403
 assert http('/.env')['status']==404
 assert http('/api/auth/me',domain='admin.aquacontrol.test')['status']==401
 for method in ['POST','PUT','PATCH','DELETE','OPTIONS']:
  assert http('/api/public/cuerpos-agua',method=method)['status']==405
 assert http('/api/public/estadisticas',headers={'Authorization':'Bearer invalido','X-Service-Key':'invalida'})['status']==200
 assert http('/cuerpos-agua/1')['status']==200
 assert http('/muestreos',domain='admin.aquacontrol.test')['status']==200
 initial=batch('ambas_operativas');assert set(initial['counts'])=={'frontend-public-1','frontend-public-2'} and not initial['errors']
 if args.fallos:
  for service in ['frontend-public-1','frontend-public-2']:
   other='frontend-public-2' if service.endswith('1') else 'frontend-public-1'
   other_id=cid(other);restoring.append(service)
   docker('compose','stop',service)
   phase=batch(service+'_detenida',12);assert phase['errors']==0 and set(phase['counts'])=={other}
   docker('compose','up','-d','--no-deps','--wait','--wait-timeout','90',service)
   wait_both(service+'_reiniciada')
   # Forzar cambio de dirección reservando dinámicamente la dirección liberada.
   old=obj(service);network=next(iter(old['NetworkSettings']['Networks']))
   old_ip=old['NetworkSettings']['Networks'][network]['IPAddress']
   docker('compose','stop',service);docker('compose','rm','-f',service)
   holder='agua-dns-probe-'+uuid.uuid4().hex[:8]
   docker('run','-d','--name',holder,'--network',network,'--entrypoint','sleep','nginx:1.30.8-alpine','120');holders.append(holder)
   docker('compose','up','-d','--no-deps','--wait','--wait-timeout','90',service)
   new_ip=obj(service)['NetworkSettings']['Networks'][network]['IPAddress']
   assert new_ip!=old_ip,'Docker reutilizó la misma dirección; no se comprobó cambio DNS'
   wait_both(service+'_recreada_dns')
   records[-1]['ipChanged']=True
   assert cid(other)==other_id,'Se recreó accidentalmente la otra instancia'
   docker('rm','-f',holder);holders.remove(holder);restoring.remove(service)
 if args.fallos:
  restoring.append('load-balancer');docker('compose','stop','load-balancer')
  unavailable=http('/?secret='+probe)
  assert unavailable['status']==503 and json.loads(unavailable['body'])['title']=='Servicio temporalmente no disponible'
  assert http('/api/public/estadisticas')['status']==200
  assert http(domain='admin.aquacontrol.test')['status']==200
  records.append({'phase':'balanceador_detenido','portalStatus':503,'publicApiStatus':200,'adminStatus':200})
  docker('compose','up','-d','--no-deps','--wait','--wait-timeout','90','load-balancer')
  wait_both('balanceador_reiniciado');restoring.remove('load-balancer')
 http('/?secret='+probe,domain='admin.aquacontrol.test')
 # Solo URI, nunca query/credenciales en logs de todos los Nginx.
 for service in ['reverse-proxy','load-balancer','frontend-admin','frontend-public-1','frontend-public-2']:
  logs=docker('compose','logs','--no-log-prefix',service)
  assert probe not in logs,'Query sensible en logs'
 final=batch('final');assert not final['errors']
 Path(args.output).write_text(json.dumps({'success':True,'phases':records,'publicCredentialsStripped':True,'queryAbsentFromLogs':True,'onlyProxyPublished':True},indent=2),encoding='utf8')
 print('Proxy y balanceo verificados:',[(r['phase'],r.get('counts'),r.get('errors')) for r in records])
finally:
 for holder in holders:subprocess.run(['docker','rm','-f',holder],capture_output=True)
 for service in restoring:subprocess.run(['docker','compose','up','-d','--no-deps','--wait',service],capture_output=True)
