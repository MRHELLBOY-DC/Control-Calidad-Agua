"""Ejecuta deploy/rollback reales con Docker/API simulados en un Git temporal.

No necesita socket ni modifica el repositorio de AquaControl. No es una prueba CD en GitHub.
"""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

HERE = Path(__file__).resolve().parent

DOCKER = r'''#!/usr/bin/env python3
import json,os,sys
from pathlib import Path
a=sys.argv[1:]
with open(os.environ['CALLS'],'a') as f:f.write(json.dumps(a)+'\n')
if a[0] in ('info','start','stop','exec','image'):sys.exit(0)
if a[0]=='ps':
 s=next(x.split('=',2)[-1] for x in a if x.startswith('label=com.docker.compose.service='))
 print('fixture-'+s);sys.exit(0)
if a[0]=='volume':print(os.environ['DEPLOY_ROOT']);sys.exit(0)
if a[0]=='inspect':
 fmt=a[a.index('-f')+1]
 if '/var/lib/mysql' in fmt:print('agua-stage2-verificacion_mysql_data')
 elif '/app/uploads' in fmt:print('agua-stage2-verificacion_water-files')
 elif '.State' in fmt:print('running/healthy')
 else:print('sha256:old-fixture-image')
 sys.exit(0)
if a[0]=='compose':
 if 'version' in a:sys.exit(0)
 if 'config' in a:
  if '--format' in a:
   images={'backend-admin':'BACKEND_ADMIN_IMAGE','file-service':'FILE_SERVICE_IMAGE','frontend-admin':'FRONTEND_ADMIN_IMAGE','frontend-public-1':'FRONTEND_PUBLIC_IMAGE','frontend-public-2':'FRONTEND_PUBLIC_IMAGE'}
   cfg={'services':{s:{'image':os.environ[e]} for s,e in images.items()},'volumes':{'mysql_data':{'name':'agua-stage2-verificacion_mysql_data'},'water-files':{'name':'agua-stage2-verificacion_water-files'}}}
   print(json.dumps(cfg))
  sys.exit(0)
 if 'build' in a:sys.exit(7 if os.environ['SCENARIO']=='build-fail' else 0)
 if 'up' in a:
  cfg=json.loads(Path(a[a.index('-f')+1]).read_text())
  service=a[-1]
  image=cfg['services'].get(service,{}).get('image','old')
  if service=='backend-admin' and image!='old' and os.environ['SCENARIO']=='health-fail':sys.exit(8)
  sys.exit(0)
sys.exit('Unexpected simulated Docker command: '+repr(a))
'''


class DeploymentFailures(unittest.TestCase):
    def test_unchanged_image_and_runtime_config_skips_update(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            deploy = root / 'deploy'
            release = deploy / 'releases/new'
            previous = deploy / 'releases/old'
            state = deploy / 'state'
            for folder in (release, previous, state, root/'bin'):
                folder.mkdir(parents=True)
            for folder, tag in ((release,'new'),(previous,'old')):
                (folder/'compose.runtime.json').write_text(json.dumps({'services':{'backend-admin':{'image':tag,'environment':{'MODE':'same'}}}}))
            (state/'current.json').write_text(json.dumps(dict(release=str(previous),config='compose.runtime.json')))
            stub = root/'bin/docker'
            stub.write_text('#!/bin/bash\nif [[ $1 == ps ]]; then echo fixture; else echo sha256:same; fi\n')
            stub.chmod(0o755)
            env = dict(os.environ, PATH=str(root/'bin')+':'+os.environ['PATH'],DEPLOY_ROOT=str(deploy),RELEASE=str(release))
            command = 'source "$1"; release=$RELEASE; if should_update backend-admin; then exit 99; fi'
            result = subprocess.run(['bash','-c',command,'fixture',str(HERE/'cicd-common.sh')],env=env,capture_output=True,text=True)
            self.assertEqual(result.returncode,0,result.stderr)

    def scenario(self, name):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            repo = root / 'checkout'
            scripts = repo / 'infrastructure/scripts'
            scripts.mkdir(parents=True)
            for file in HERE.glob('*'):
                if file.is_file() and file.suffix in ('.sh', '.py'):
                    shutil.copyfile(file, scripts / file.name)
            (scripts / 'smoke-test.sh').write_text('#!/bin/bash\nexit 0\n')
            nginx = repo/'infrastructure/nginx'
            nginx.mkdir(parents=True)
            (nginx/'nginx.conf').write_text('events {}')
            migrations = repo / 'backend-admin/src/main/resources/db/migration'
            migrations.mkdir(parents=True)
            (migrations / 'V1__fixture.sql').write_text('SELECT 1;')
            for command in (['init','-q'], ['config','user.name','CI fixture'],
                            ['config','user.email','ci-fixture@example.invalid'], ['add','.'],
                            ['commit','-qm','isolated test fixture']):
                subprocess.run(['git', *command], cwd=repo, check=True, capture_output=True)
            sha = subprocess.check_output(['git','rev-parse','HEAD'],cwd=repo,text=True).strip()
            private = root / 'private'
            (private / 'server').mkdir(parents=True)
            for filename in ('app.env','ca.crt','server/aquacontrol.crt','server/aquacontrol.key','google-maps-key'):
                (private / filename).write_text('test-fixture-only')
            deploy = root / 'deploy'
            previous = deploy / 'releases/previous'
            previous.mkdir(parents=True)
            services = ['backend-admin','file-service','frontend-admin','frontend-public-1','frontend-public-2','load-balancer','reverse-proxy']
            (previous / 'compose.runtime.json').write_text(json.dumps({'services':{s:{'image':'old'} for s in services}}))
            fingerprint = subprocess.check_output(['python3',str(HERE/'migration-fingerprint.py'),str(migrations)],text=True).strip()
            state = deploy / 'state'
            state.mkdir()
            (state / 'current.json').write_text(json.dumps(dict(sha='old',release=str(previous),config='compose.runtime.json',schema=fingerprint)))
            binaries = root / 'bin'
            binaries.mkdir()
            receipt = dict(conclusion='failure' if name=='ci-fail' else 'success',head_sha=sha,head_branch='main',event='push',path='.github/workflows/ci.yml',repository=dict(full_name='MRHELLBOY-DC/Control-Calidad-Agua'),head_repository=dict(full_name='MRHELLBOY-DC/Control-Calidad-Agua'))
            for filename, content in {'docker':DOCKER,'curl':'#!/bin/bash\ncat "$RECEIPT"\n','openssl':'#!/bin/bash\nexit 0\n'}.items():
                (binaries / filename).write_text(content)
                (binaries / filename).chmod(0o755)
            (root / 'receipt.json').write_text(json.dumps(receipt))
            calls = root / 'calls.jsonl'
            env = dict(os.environ, PATH=str(binaries)+':'+os.environ['PATH'], DEPLOY_ROOT=str(deploy),
                       DEPLOY_PRIVATE=str(private),DEPLOY_SHA=sha,CI_RUN_ID='123',GH_TOKEN='fixture-not-a-token',
                       SCENARIO=name,CALLS=str(calls),RECEIPT=str(root/'receipt.json'))
            result = subprocess.run(['bash',str(scripts/'deploy.sh')],cwd=repo,env=env,text=True,capture_output=True)
            self.assertNotEqual(result.returncode,0,result.stdout+result.stderr)
            operations = [json.loads(line) for line in calls.read_text().splitlines()] if calls.exists() else []
            if name != 'ci-fail':
                extracted = deploy/'releases'/sha
                self.assertEqual((extracted/'infrastructure/scripts/deploy.sh').stat().st_mode & 0o777,0o644)
                self.assertEqual((extracted/'infrastructure/scripts').stat().st_mode & 0o777,0o755)
                self.assertEqual((extracted/'compose.runtime.json').stat().st_mode & 0o777,0o600)
            updates = [op for op in operations if op[0]=='compose' and 'up' in op]
            if name in ('ci-fail','build-fail'):
                self.assertEqual(updates,[],result.stdout+result.stderr)
            else:
                current = json.loads((state/'current.json').read_text())
                self.assertEqual(current['sha'],'old',result.stdout+result.stderr)
                self.assertEqual(current['status'],'rolled-back',result.stdout+result.stderr)
                self.assertTrue(any(str(previous/'compose.runtime.json') in op for op in updates))

    def test_ci_failure_prevents_updates(self):
        self.scenario('ci-fail')

    def test_build_failure_leaves_containers_untouched(self):
        self.scenario('build-fail')

    def test_health_failure_rolls_back_previous_images(self):
        self.scenario('health-fail')


if __name__ == '__main__':
    unittest.main(verbosity=2)
