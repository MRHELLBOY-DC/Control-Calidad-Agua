"""Verifica TLS real, SAN, protocolos y renovacion sin modificar confianza Windows."""
import argparse,hashlib,json,ssl,subprocess
from pathlib import Path
from https_client import LocalHTTPSConnection,CA
parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--renovacion',action='store_true');options=parser.parse_args()
root=Path('.').resolve();certs=root/'infrastructure/certs';Path('tmp').mkdir(exist_ok=True)
def docker(*args,input=None):
 r=subprocess.run(['docker',*args],input=input,capture_output=True,text=True,encoding='utf8')
 return r

def connection(context):
 c=LocalHTTPSConnection('aquacontrol.test',443,context=context,timeout=10);c.connect();return c

context=ssl.create_default_context(cafile=str(CA))
c=connection(context)
peer=c.sock.getpeercert();served=c.sock.getpeercert(binary_form=True);c.close()
assert set(peer['subjectAltName'])=={('DNS','aquacontrol.test'),('DNS','*.aquacontrol.test')}
assert served==ssl.PEM_cert_to_DER_cert((certs/'server/aquacontrol.crt').read_text('ascii'))
versions=[]
for version in [ssl.TLSVersion.TLSv1_2,ssl.TLSVersion.TLSv1_3]:
 ctx=ssl.create_default_context(cafile=str(CA));ctx.minimum_version=version;ctx.maximum_version=version
 c=connection(ctx);versions.append(c.sock.version());c.close()
# Otra CA de prueba, cuya clave privada nunca sale del contenedor temporal.
r=docker('run','--rm','--network','none','--mount','type=bind,source='+str(root/'tmp')+',target=/out','--entrypoint','sh','agua-openssl:3.24.4','-c','openssl req -x509 -newkey rsa:2048 -nodes -subj /CN=CA-de-prueba-ajena -days 1 -keyout /tmp/otra.key -out /out/tls-otra-ca.crt >/dev/null 2>&1')
assert r.returncode==0
wrong=ssl.create_default_context(cafile=str(root/'tmp/tls-otra-ca.crt'))
try:
 c=connection(wrong);c.close();raise AssertionError('Se acepto CA incorrecta')
except ssl.SSLCertVerificationError:pass
mounts=['--mount','type=bind,source='+str(CA)+',target=/ca.crt,readonly','--mount','type=bind,source='+str(certs/'server/aquacontrol.crt')+',target=/server.crt,readonly']
for extra,expected in [(['-verify_hostname','nivel.admin.aquacontrol.test'],'hostname mismatch'),(['-purpose','sslclient'],'unsuitable certificate purpose')]:
 r=docker('run','--rm','--network','none',*mounts,'agua-openssl:3.24.4','verify','-CAfile','/ca.crt',*extra,'/server.crt')
 assert r.returncode!=0 and expected in r.stderr,expected
backend=json.loads(docker('inspect',docker('compose','ps','-q','backend-admin').stdout.strip()).stdout)[0]
network=next(n for n in backend['NetworkSettings']['Networks'] if n.endswith('_frontend-network'))
for protocol in ['-tls1','-tls1_1']:
 r=docker('run','--rm','--network',network,'--mount','type=bind,source='+str(CA)+',target=/ca.crt,readonly','agua-openssl:3.24.4','s_client','-connect','reverse-proxy:443','-servername','aquacontrol.test','-CAfile','/ca.crt','-verify_return_error',protocol,'-cipher','ALL:@SECLEVEL=0')
 assert r.returncode!=0 and 'protocol version' in (r.stdout+r.stderr),protocol
before=json.loads(Path('tmp/tls-antes-renovacion.json').read_text('utf8')) if options.renovacion and Path('tmp/tls-antes-renovacion.json').exists() else None
if before:
 for name in ['ca/ca.key','ca/ca.crt']:assert hashlib.sha256((certs/name).read_bytes()).hexdigest()==before[name]
 assert hashlib.sha256((certs/'server/aquacontrol.crt').read_bytes()).hexdigest()!=before['server/aquacontrol.crt']
 for service,oldid in before['containers'].items():assert docker('compose','ps','-q',service).stdout.strip()==oldid,'Se recreo '+service
for service in ['reverse-proxy','load-balancer']:
 obj=json.loads(docker('inspect',docker('compose','ps','-q',service).stdout.strip()).stdout)[0]
 assert all('/ca/' not in m['Source'].replace('\\','/') for m in obj['Mounts'])
 assert all(not m['RW'] for m in obj['Mounts'] if m['Type']=='bind')
result={'success':True,'peer':peer,'protocols':versions,'serverSha256':hashlib.sha256(served).hexdigest(),'caSha256':hashlib.sha256(ssl.PEM_cert_to_DER_cert(CA.read_text('ascii'))).hexdigest(),'wrongCARejected':True,'tls10and11Rejected':True,'renewalWithoutContainerRecreation':bool(before),'windowsTrustModified':False}
Path('tmp/tls-certificado-resultados.json').write_text(json.dumps(result,indent=2),encoding='utf8')
print('TLS validado: SAN/CA/nombres, TLS1.2/1.3, rechazo1.0/1.1 y CA ajena. Auditoria de renovacion:',bool(before))
