"""Verificación HTTP real: crea datos de demostración y conserva auditoría.
Ejecutar desde la raíz con servicios iniciados. No elimina datos ni volúmenes.
Los secretos se leen del archivo local indicado y no se escriben en resultados.
"""
import argparse,json,uuid,secrets,time,subprocess,hashlib
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--env-file',default='.env')
parser.add_argument('--base-url',default='http://127.0.0.1:8080')
parser.add_argument('--project-name',default='agua-verificacion')
options=parser.parse_args()
from pathlib import Path
Path('tmp').mkdir(exist_ok=True)
from urllib.request import Request,urlopen
from urllib.error import HTTPError,URLError
cfg=dict(line.split('=',1) for line in Path(options.env_file).read_text(encoding='utf-8').splitlines() if line and not line.startswith('#') and '=' in line)
base=options.base_url.rstrip('/');evidence=[];ids={};headers={}
compose=['docker','compose','--env-file',options.env_file,'-p',options.project_name,'-f','infrastructure/compose.yaml']
def raw(method,path,data=None,token=None,extra=None,multipart=False):
 h={'Content-Type':'application/json'}
 if token:h['Authorization']='Bearer '+token
 if extra:h.update(extra)
 payload=data if multipart else json.dumps(data).encode() if data is not None else None
 try:
  with urlopen(Request(base+path,data=payload,headers=h,method=method),timeout=75) as r:return r.status,dict(r.headers),r.read()
 except HTTPError as e:return e.code,dict(e.headers),e.read()
def call(method,path,data=None,token=None,expected=200,extra=None,multipart=False):
 status,h,b=raw(method,path,data,token,extra,multipart);assert status==expected,f'{method} {path}: {status}, esperado {expected}: {b[:800]}'
 evidence.append({'method':method,'path':path,'status':status})
 if b and 'json' in h.get('Content-Type',''):return json.loads(b)
 return b,h
def save():Path('tmp/publicaciones-smoke-ids.json').write_text(json.dumps(ids,indent=2),encoding='utf-8')
def create(key,path,data,token):
 obj=call('POST',path,data,token,201);ids[key]=obj['id'];save();return obj['id']
def upload(path,token,ext,name=None,data=None,expected=201):
 mime={'png':'image/png','jpg':'image/jpeg','webp':'image/webp','mp4':'video/mp4','webm':'video/webm'}[ext]
 b=data if data is not None else Path(f'file-service/src/test/resources/media/agua.{ext}').read_bytes();boundary='AguaBoundary'+uuid.uuid4().hex
 content=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{name or "rio."+ext}"\r\nContent-Type: {mime}\r\n\r\n').encode()+b+f'\r\n--{boundary}--\r\n'.encode()
 return call('POST',path,content,token,expected,{'Content-Type':'multipart/form-data; boundary='+boundary},True)
def sql(q):
 args=compose+['exec','-T','mysql','sh','-c','MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --batch --raw -N -u"$MYSQL_USER" "$MYSQL_DATABASE"']
 return subprocess.run(args,input=q,text=True,encoding='utf-8',capture_output=True,check=True).stdout
a=call('POST','/api/auth/login',{'email':cfg['BOOTSTRAP_ADMIN_EMAIL'],'password':cfg['BOOTSTRAP_ADMIN_PASSWORD']})['accessToken']
s=uuid.uuid4().hex; password=secrets.token_urlsafe(24); techs=[]; tokens=[]
for n in (1,2):
 email=f'publicaciones-{n}-{s}@agua.test'
 techs.append(create('tecnico'+str(n),'/api/usuarios',{'nombre':f'Tecnico {n}','apellido':'Publicaciones Docker','email':email,'password':password,'rol':'TECNICO'},a))
 tokens.append(call('POST','/api/auth/login',{'email':email,'password':password})['accessToken'])
d=create('departamento','/api/departamentos',{'nombre':'Publicaciones D '+s},a)
m=create('municipio','/api/municipios',{'nombre':'Publicaciones M '+s,'departamentoId':d},a)
c=create('comunidad','/api/comunidades',{'nombre':'Publicaciones C '+s,'municipioId':m},a)
def body(k):return create(k,'/api/cuerpos-agua',{'nombre':'Rio '+k+' '+s,'descripcion':'Demostracion publicaciones','tipo':'RIO','latitud':-17.78,'longitud':-63.18,'comunidadId':c},a)
b=body('cuerpo'); b2=body('sinMuestreos')
sid=create('salida','/api/salidas-campo',{'descripcion':'Publicaciones Docker '+s,'fechaInicio':'2026-12-05','fechaFin':'2026-12-08','tecnicosIds':techs,'cuerposAguaIds':[b,b2]},a)
mu=[]
for i,(day,ntu) in enumerate([(5,1),(7,50.1),(8,0)]):
 payload={'salidaCampoId':sid,'cuerpoAguaId':b,'fechaMuestreo':f'2026-12-{day:02}T10:30:00','observaciones':'PRIVADO NO EXPONER','turbidez':{'ntu':ntu},'caudal':{'ancho':5,'profundidadMedia':1.5,'velocidadMedia':0.8}}
 mu.append(create('muestreo'+str(i),'/api/tecnico/muestreos',payload,tokens[0]))
 assert call('GET',f'/api/tecnico/muestreos/{mu[-1]}',token=tokens[0])['caudal']['caudal']==6
image=upload(f'/api/cuerpos-agua/{b}/archivos',a,'png'); video=upload(f'/api/cuerpos-agua/{b}/archivos',a,'mp4')
call('PATCH',f'/api/cuerpos-agua/{b}/imagen-principal',{'archivoId':image['id']},a,204)
assert call('GET',f'/api/public/cuerpos-agua/{b}')['cuerpo']['imagenPrincipal'] is None
call('GET',f"/api/public/cuerpos-agua/{b}/archivos/{image['id']}/contenido",expected=404)
for f in [image,video]:call('PATCH',f"/api/cuerpos-agua/{b}/archivos/{f['id']}/visibilidad-publica",{'publico':True},a,204)
assert len(call('GET',f'/api/public/cuerpos-agua/{b}/galeria'))==2
actual,h=call('GET',f"/api/public/cuerpos-agua/{b}/archivos/{image['id']}/contenido?descargar=true")
assert actual==Path('file-service/src/test/resources/media/agua.png').read_bytes()
actual,h=call('GET',f"/api/public/cuerpos-agua/{b}/archivos/{video['id']}/contenido",expected=206,extra={'Range':'bytes=0-15'})
assert actual==Path('file-service/src/test/resources/media/agua.mp4').read_bytes()[:16]
ef=upload(f'/api/tecnico/muestreos/{mu[1]}/archivos',tokens[0],'webm')
for mid in mu:
 call('PATCH',f'/api/tecnico/muestreos/{mid}/enviar-revision',token=tokens[0])
 call('PATCH',f'/api/muestreos/{mid}/aprobar',token=a)
pubs={}
for i in [1,0]:pubs[i]=create('publicacion'+str(i),'/api/publicaciones',{'muestreoId':mu[i],'titulo':'Monitoreo '+str(i),'articulo':'Turbidez provisional. No certifica potabilidad.'},a)
call('POST','/api/publicaciones',{'muestreoId':mu[1],'titulo':'Duplicado'},a,409)
call('POST','/api/publicaciones',{'muestreoId':mu[2],'titulo':'No autorizado'},tokens[0],403)
detail=call('GET',f'/api/public/cuerpos-agua/{b}')
assert detail['cuerpo']['estado']=='MUY_TURBIA' and detail['ultimoAnalisis']['id']==pubs[1]
assert detail['historial']['totalElements']==2
assert call('GET',f'/api/public/cuerpos-agua/{b2}')['cuerpo']['estado']=='SIN_MUESTREOS'
assert call('GET',f'/api/public/cuerpos-agua?comunidadId={c}&clasificacion=MUY_TURBIA')['totalElements']==1
hist=call('GET',f'/api/public/cuerpos-agua/{b}/historial')['content']; assert [x['ntu'] for x in hist]==[1,50.1]
pub=call('GET',f'/api/public/publicaciones/{pubs[1]}')
assert len(pub['archivos'])==1
for forbidden in ['tecnicoId','administradorId','observaciones','archivoExternoId','referenciaAlmacenamiento','PRIVADO NO EXPONER']:assert forbidden not in json.dumps(detail)
actual,h=call('GET',f"/api/public/publicaciones/{pubs[1]}/archivos/{ef['id']}/contenido",expected=206,extra={'Range':'bytes=0-15'})
assert actual==Path('file-service/src/test/resources/media/agua.webm').read_bytes()[:16]
call('GET',f"/api/public/publicaciones/{pubs[0]}/archivos/{ef['id']}/contenido",expected=404)
report=call('GET',f'/api/reportes/comunidades/{c}',token=a)['indicadores']
assert report['cuerposAgua']==2 and report['salidasCampo']==1 and report['muestreos']==3 and report['publicados']==2 and report['aprobados']==1 and report['promedioCaudal']==6
empty=call('GET',f'/api/reportes/cuerpos-agua?cuerpoAguaId={b2}',token=a)['content'][0]['indicadores'];assert empty['promedioTurbidez'] is None
for route in ['comunidades','cuerpos-agua','turbidez','caudal','salidas-campo','tecnicos']:call('GET',f'/api/reportes/{route}?departamentoId={d}&fechaInicio=2026-12-05&fechaFin=2026-12-08',token=a)
assert call('GET',f'/api/reportes/comunidades/{c}?fechaInicio=2027-01-01',token=a)['indicadores']['muestreos']==0
call('GET','/api/dashboard/resumen',token=a)
assert call('GET','/api/tecnico/dashboard/resumen',token=tokens[0])['muestreosRegistrados']==3
assert call('GET',f'/api/tecnico/dashboard/resumen?tecnicoId={techs[0]}',token=tokens[1])['muestreosRegistrados']==0
call('GET','/api/reportes/comunidades',token=tokens[0],expected=403)
call('GET','/api/dashboard/resumen',expected=401)
call('POST','/api/public/publicaciones',{'titulo':'Prohibido'},expected=401)
call('POST','/api/public/publicaciones',{'titulo':'Prohibido'},a,403)
call('PUT',f'/api/publicaciones/{pubs[1]}',{'titulo':'Monitoreo corregido','articulo':'Texto plano actualizado'},a)
call('PATCH',f'/api/publicaciones/{pubs[1]}/retirar',token=a)
call('GET',f'/api/public/publicaciones/{pubs[1]}',expected=404)
call('GET',f"/api/public/publicaciones/{pubs[1]}/archivos/{ef['id']}/contenido",expected=404)
assert call('GET',f'/api/public/cuerpos-agua/{b}')['cuerpo']['estado']=='CLARA'
call('DELETE',f"/api/tecnico/muestreos/{mu[1]}/archivos/{ef['id']}",token=tokens[0],expected=409)
assert call('PATCH',f'/api/publicaciones/{pubs[1]}/republicar',token=a)['id']==pubs[1]
assert call('GET',f'/api/public/cuerpos-agua/{b}')['cuerpo']['estado']=='MUY_TURBIA'
assert len(call('GET',f'/api/publicaciones/{pubs[1]}',token=a)['historial'])==4
for state in ['EN_PROGRESO','FINALIZADA']:call('PATCH',f'/api/salidas-campo/{sid}/estado',{'estado':state},a)
# Preserve demonstrations and audit; retire both to leave the public catalogue without demo analyses.
for pubid in pubs.values():call('PATCH',f'/api/publicaciones/{pubid}/retirar',token=a)
assert call('GET',f'/api/public/cuerpos-agua/{b}')['cuerpo']['estado']=='SIN_MUESTREOS'
ids.update(imagen=image['id'],video=video['id'],evidencia=ef['id']);save()
summary={'peticiones':evidence,'ids':ids,'publicacionesDemostracionRetiradas':True,'reporteAntesRetiro':report,'schema':sql("SELECT version,success FROM flyway_schema_history ORDER BY installed_rank; SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE'; SELECT COUNT(*) FROM information_schema.triggers WHERE trigger_schema=DATABASE();")}
Path('tmp/publicaciones-http-resultados.json').write_text(json.dumps(summary,indent=2,ensure_ascii=False),encoding='utf-8')
print('Verificadas',len(evidence),'peticiones HTTP reales. IDs:',json.dumps(ids))
