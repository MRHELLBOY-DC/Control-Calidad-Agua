"""Comprueba las configuraciones reales en una red temporal aislada.
No agrega endpoints al backend ni publica puertos. Un servidor eco temporal
permite observar únicamente cabeceras sintéticas tras proxy y balanceador.
"""
import json,subprocess,time,uuid
from pathlib import Path
from https_client import request as tls_request
prefix='agua-headers-'+uuid.uuid4().hex[:8];network=prefix;created=[]
Path('tmp').mkdir(exist_ok=True)
root=Path('.').resolve();conf=root/'tmp/nginx-headers-echo.conf'
conf.write_text("""worker_processes 1;
pid /tmp/nginx.pid;
error_log /dev/stderr crit;
events { worker_connections 64; }
http {
 client_body_temp_path /tmp/client;
 proxy_temp_path /tmp/proxy;
 fastcgi_temp_path /tmp/fastcgi;
 uwsgi_temp_path /tmp/uwsgi;
 scgi_temp_path /tmp/scgi;
 access_log off;
 server {
  listen 80; listen 8080;
  location / {
   default_type application/json;
   return 200 '{"host":"$http_host","real":"$http_x_real_ip","xff":"$http_x_forwarded_for","proto":"$http_x_forwarded_proto","xfhost":"$http_x_forwarded_host","auth":"$http_authorization","service":"$http_x_service_key","forwarded":"$http_forwarded","range":"$http_range"}';
  }
 }
}
""",encoding='utf8')
def docker(*args):
 r=subprocess.run(['docker',*args],capture_output=True,text=True,encoding='utf8')
 if r.returncode:raise RuntimeError('Docker falló en comprobación aislada de cabeceras')
 return r.stdout

def mount(source,target):return ['--mount','type=bind,source='+str(source)+',target='+target+',readonly']
def launch(name,aliases,mounts,entry):
 args=['run','-d','--name',name,'--network',network,'--user','nginx','--read-only','--cap-drop','ALL','--security-opt','no-new-privileges:true','--tmpfs','/tmp:mode=1777,size=16m']
 for alias in aliases:args+=['--network-alias',alias]
 if name.endswith('-rp'):args+=['-p','127.0.0.1::443']
 args+=mounts+['--entrypoint',entry[0],'nginx:1.30.8-alpine']+entry[1:]
 docker(*args);created.append(name)
try:
 docker('network','create',network)
 launch(prefix+'-echo',['frontend-public-1','frontend-public-2','frontend-admin','backend-admin'],mount(conf,'/etc/nginx/nginx.conf'),['nginx','-g','daemon off;'])
 launch(prefix+'-lb',['load-balancer'],mount(root/'infrastructure/nginx/load-balancer/nginx.conf','/etc/nginx/nginx.conf'),['nginx','-g','daemon off;'])
 folder=root/'infrastructure/nginx/reverse-proxy'
 mounts=mount(folder/'nginx.conf','/etc/nginx/nginx.conf')+mount(folder/'conf.d','/etc/nginx/conf.d')+mount(folder/'proxy-headers.inc','/etc/nginx/proxy-headers.inc')+mount(folder/'start.sh','/etc/nginx/start.sh')
 mounts+=mount(root/'infrastructure/certs/server/aquacontrol.crt','/etc/nginx/certs/aquacontrol.crt')+mount(root/'infrastructure/certs/server/aquacontrol.key','/etc/nginx/certs/aquacontrol.key')
 launch(prefix+'-rp',[],mounts,['sh','/etc/nginx/start.sh'])
 port=int(docker('port',prefix+'-rp','443/tcp').strip().rsplit(':',1)[1])
 results=[]
 for host,route,auth in [('aquacontrol.test','/echo',''),('aquacontrol.test','/api/public/echo',''),('admin.aquacontrol.test','/api/echo','Bearer dato-sintetico')]:
  deadline=time.monotonic()+25
  while True:
   try:
    status,_,body=tls_request(host,route,headers={'X-Real-IP':'203.0.113.55','X-Forwarded-For':'203.0.113.99','X-Forwarded-Proto':'http','X-Forwarded-Host':'ajeno.test','Forwarded':'for=ajeno','Authorization':'Bearer dato-sintetico','X-Service-Key':'dato-sintetico','Range':'bytes=0-15'},port=port)
    assert status==200
    observed=json.loads(body);break
   except (OSError,AssertionError,json.JSONDecodeError):
    if time.monotonic()>deadline:raise
    time.sleep(.2)
  assert observed['host']==host and observed['xfhost']==host
  assert observed['real']==observed['xff'] and observed['real'] not in ['203.0.113.55','203.0.113.99']
  assert observed['proto']=='https' and observed['forwarded']=='' and observed['service']==''
  assert observed['auth']==auth
  # El flujo API conserva Range; el camino estático no lo necesita.
  if '/api/' in route:assert observed['range']=='bytes=0-15'
  results.append({'host':host,'route':route,'canonicalHeaders':True,'authorizationCorrect':True})
 Path('tmp/nginx-cabeceras.json').write_text(json.dumps({'success':True,'results':results},indent=2),encoding='utf8')
 print('Cabeceras verificadas: borde elimina suplantación; LB conserva cadena; JWT administrativo y Range preservados.')
finally:
 for name in reversed(created):subprocess.run(['docker','rm','-f',name],capture_output=True)
 subprocess.run(['docker','network','rm',network],capture_output=True)
