"""Flujo real por HTTPS con CA/nombre verificados; crea solo demostraciones TLS.
Conserva registros y auditoria. No instala CA ni modifica hosts.
"""
import json,secrets,uuid
from pathlib import Path
from https_client import request
cfg=dict(l.split('=',1) for l in Path('.env').read_text('utf-8-sig').splitlines() if l and not l.startswith('#') and '=' in l)
port=int(cfg.get('REVERSE_PROXY_HTTPS_PORT','443'));ids={};events=[];admin=None;tech=None;pubs=[]
suffix=uuid.uuid4().hex[:8];name='TLS Rio '+suffix
password=secrets.token_urlsafe(24)+'Aa1';email='tls-'+suffix+'@agua.test'

def call(method,route,data=None,actor='admin',public=False,expected=200,headers=None):
 h=dict(headers or {})
 token=admin if actor=='admin' else tech if actor=='tech' else None
 if token and not public:h['Authorization']='Bearer '+token
 if data is not None and not isinstance(data,bytes):
  data=json.dumps(data).encode();h['Content-Type']='application/json'
 status,out,body=request('aquacontrol.test' if public else 'admin.aquacontrol.test','/api'+route,method,data,h,port)
 events.append({'method':method,'route':route.split('?')[0],'status':status,'httpsVerified':True})
 assert status==expected,method+' '+route.split('?')[0]+': HTTP '+str(status)
 if out.get('Location','').startswith('http://'):raise AssertionError('Location HTTP en respuesta HTTPS')
 return json.loads(body) if body and out.get('Content-Type','').startswith(('application/json','application/problem')) else (status,out,body)

def upload(route,extension,actor):
 boundary='AquaTLS'+uuid.uuid4().hex
 mime={'png':'image/png','webm':'video/webm'}[extension]
 blob=Path('file-service/src/test/resources/media/agua.'+extension).read_bytes()
 data=('--'+boundary+'\r\nContent-Disposition: form-data; name="file"; filename="agua.'+extension+'"\r\nContent-Type: '+mime+'\r\n\r\n').encode()+blob+('\r\n--'+boundary+'--\r\n').encode()
 return call('POST',route,data,actor=actor,expected=201,headers={'Content-Type':'multipart/form-data; boundary='+boundary})['id']

def save():Path('tmp/tls-flujo-ids.json').write_text(json.dumps({'ids':ids,'names':{'cuerpo':name}},indent=2),encoding='utf8')
Path('tmp').mkdir(exist_ok=True)
try:
 admin=call('POST','/auth/login',{'email':cfg['BOOTSTRAP_ADMIN_EMAIL'],'password':cfg['BOOTSTRAP_ADMIN_PASSWORD']},actor=None)['accessToken']
 call('GET','/auth/me')
 ids['tecnico']=call('POST','/usuarios',{'nombre':'Tecnico TLS '+suffix,'apellido':'Demostracion','email':email,'password':password,'rol':'TECNICO'},expected=201)['id'];save()
 tech=call('POST','/auth/login',{'email':email,'password':password},actor=None)['accessToken']
 d=call('POST','/departamentos',{'nombre':'TLS D '+suffix},expected=201)['id']
 m=call('POST','/municipios',{'nombre':'TLS M '+suffix,'departamentoId':d},expected=201)['id']
 c=call('POST','/comunidades',{'nombre':'TLS C '+suffix,'municipioId':m},expected=201)['id']
 ids['cuerpo']=call('POST','/cuerpos-agua',{'nombre':name,'descripcion':'Demostracion tecnica HTTPS, no medicion ambiental real.','tipo':'RIO','latitud':-17.75,'longitud':-63.15,'comunidadId':c,'archivos':[]},expected=201)['id'];save()
 ids['imagen']=upload('/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos','png','admin')
 ids['video']=upload('/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos','webm','admin')
 ids['imagenPrivada']=upload('/cuerpos-agua/'+str(ids['cuerpo'])+'/archivos','png','admin');save()
 call('PATCH','/cuerpos-agua/'+str(ids['cuerpo'])+'/imagen-principal',{'archivoId':ids['imagen']},expected=204)
 for key in ['imagen','video']:call('PATCH',f"/cuerpos-agua/{ids['cuerpo']}/archivos/{ids[key]}/visibilidad-publica",{'publico':True},expected=204)
 ids['salida']=call('POST','/salidas-campo',{'descripcion':'Salida demostracion TLS '+suffix,'fechaInicio':'2026-12-05','fechaFin':'2026-12-08','tecnicosIds':[ids['tecnico']],'cuerposAguaIds':[ids['cuerpo']]},expected=201)['id'];save()
 sample={'salidaCampoId':ids['salida'],'cuerpoAguaId':ids['cuerpo'],'fechaMuestreo':'2026-12-07T10:30:00','observaciones':'Demostracion TLS','turbidez':{'ntu':12.5},'caudal':{'ancho':5,'profundidadMedia':1.5,'velocidadMedia':.8}}
 registered=call('POST','/tecnico/muestreos',sample,actor='tech',expected=201)
 ids['muestreo']=registered['id'];save()
 assert registered['turbidez']['clasificacion']=='TURBIA' and registered['caudal']['caudal']==6
 ids['evidencia']=upload('/tecnico/muestreos/'+str(ids['muestreo'])+'/archivos','png','tech');save()
 call('PATCH',f"/tecnico/muestreos/{ids['muestreo']}/enviar-revision",actor='tech')
 call('PATCH',f"/muestreos/{ids['muestreo']}/aprobar")
 ids['publicacion']=call('POST','/publicaciones',{'muestreoId':ids['muestreo'],'titulo':'Verificacion HTTPS '+suffix,'articulo':'Demostracion local del flujo TLS; no certifica potabilidad.'},expected=201)['id'];pubs.append(ids['publicacion']);save()
 sample['fechaMuestreo']='2026-12-08T10:30:00';sample['turbidez']={'ntu':999}
 ids['privado']=call('POST','/tecnico/muestreos',sample,actor='tech',expected=201)['id'];save()
 call('PATCH',f"/tecnico/muestreos/{ids['privado']}/enviar-revision",actor='tech')
 call('PATCH',f"/muestreos/{ids['privado']}/aprobar")
 detail=call('GET',f"/public/cuerpos-agua/{ids['cuerpo']}",public=True)
 assert detail['cuerpo']['estado']=='TURBIA' and detail['ultimoAnalisis']['id']==ids['publicacion']
 assert call('GET',f"/public/cuerpos-agua/{ids['cuerpo']}/historial",public=True)['totalElements']==1
 call('GET',f"/public/cuerpos-agua/{ids['cuerpo']}/archivos/{ids['imagenPrivada']}/contenido",public=True,expected=404)
 for public_route in [f"/public/cuerpos-agua/{ids['cuerpo']}/archivos/{ids['imagen']}/contenido",f"/public/publicaciones/{ids['publicacion']}/archivos/{ids['evidencia']}/contenido"]:
  status,h,blob=call('GET',public_route,public=True)
  assert blob==Path('file-service/src/test/resources/media/agua.png').read_bytes()
 status,h,blob=call('GET',f"/public/cuerpos-agua/{ids['cuerpo']}/archivos/{ids['video']}/contenido",public=True,expected=206,headers={'Range':'bytes=0-15'})
 assert len(blob)==16 and blob==Path('file-service/src/test/resources/media/agua.webm').read_bytes()[:16]
 assert h['Content-Range'].startswith('bytes 0-15/')
 status,h,blob=call('GET',f"/cuerpos-agua/{ids['cuerpo']}/archivos/{ids['imagen']}/contenido?descargar=true")
 assert 'attachment' in h['Content-Disposition']
 call('PATCH',f"/publicaciones/{ids['publicacion']}/retirar")
 call('GET',f"/public/publicaciones/{ids['publicacion']}",public=True,expected=404)
 call('GET',f"/public/publicaciones/{ids['publicacion']}/archivos/{ids['evidencia']}/contenido",public=True,expected=404)
 assert call('GET',f"/public/cuerpos-agua/{ids['cuerpo']}",public=True)['ultimoAnalisis'] is None
 Path('tmp/tls-flujo-resultados.json').write_text(json.dumps({'success':True,'ids':ids,'events':events,'range':206,'privateFiles':404,'mixedLocationHeaders':False,'browserVerified':False},indent=2),encoding='utf8')
 print('Flujo HTTPS real: login, registro, multipart, calculos, aprobacion, publicacion, privados404, video206 y retiro verificados.')
finally:
 if admin:
  for pub in pubs:
   current=call('GET','/publicaciones/'+str(pub))
   if current['estado']=='PUBLICADA':call('PATCH','/publicaciones/'+str(pub)+'/retirar')
  for key in ['imagen','video']:
   if ids.get(key):call('PATCH',f"/cuerpos-agua/{ids['cuerpo']}/archivos/{ids[key]}/visibilidad-publica",{'publico':False},expected=204)
  if ids.get('salida'):
   state=call('GET','/salidas-campo/'+str(ids['salida']))['estado']
   if state=='PROGRAMADA':call('PATCH',f"/salidas-campo/{ids['salida']}/estado",{'estado':'EN_PROGRESO'});state='EN_PROGRESO'
   if state=='EN_PROGRESO':call('PATCH',f"/salidas-campo/{ids['salida']}/estado",{'estado':'FINALIZADA'})
  if ids.get('tecnico'):call('PATCH','/usuarios/'+str(ids['tecnico'])+'/estado',{'estado':'INACTIVO'})
