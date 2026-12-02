"""Convierte bind mounts del runner a rutas reales del motor Docker. Nunca imprime secretos."""
import json,os,sys
from pathlib import Path
cfg=json.load(sys.stdin)
root=Path(os.environ['DEPLOY_ROOT']).resolve()
private=Path(os.environ['DEPLOY_PRIVATE']).resolve()
deploy_mount=os.environ['DEPLOY_MOUNT']
private_mount=os.environ['PRIVATE_MOUNT']
for service in cfg['services'].values():
    for mount in service.get('volumes',[]):
        if mount.get('type') != 'bind': continue
        original=Path(mount['source'])
        # Certificado existente se copia una sola vez al almacén privado; nunca la clave CA.
        if original.name in ('aquacontrol.crt','aquacontrol.key'):
            local=private/'server'/original.name
            translated=private_mount+'/server/'+original.name
        else:
            local=original.resolve()
            translated=deploy_mount+'/'+local.relative_to(root).as_posix()
        if not local.exists(): raise SystemExit('Falta un bind mount requerido: '+local.name)
        mount['source']=translated
        mount.setdefault('bind',{})['create_host_path']=False
# BuildKit toma la clave pública de navegador desde archivo privado, no GitHub Secrets.
if 'google_maps_browser_key' in cfg.get('secrets',{}):
    cfg['secrets']['google_maps_browser_key']={'file':str(private/'google-maps-key')}
json.dump(cfg,sys.stdout)
