"""Contratos de seguridad y rutas del despliegue, sin tocar servicios reales."""
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location('gate', HERE / 'verify-ci-run.py')
gate = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gate)


class Authorization(unittest.TestCase):
    def setUp(self):
        self.sha = 'a' * 40
        self.run = dict(conclusion='success', head_sha=self.sha, head_branch='main',
                        event='push', path='.github/workflows/ci.yml',
                        repository=dict(full_name=gate.REPOSITORY),
                        head_repository=dict(full_name=gate.REPOSITORY))

    def test_exact_success(self):
        self.assertTrue(gate.authorized(self.run, self.sha))

    def test_failed_ci(self):
        self.run['conclusion'] = 'failure'
        self.assertFalse(gate.authorized(self.run, self.sha))

    def test_wrong_sha(self):
        self.assertFalse(gate.authorized(self.run, 'b' * 40))

    def test_fork(self):
        self.run['head_repository']['full_name'] = 'external/fork'
        self.assertFalse(gate.authorized(self.run, self.sha))

    def test_pull_request(self):
        self.run['event'] = 'pull_request'
        self.assertFalse(gate.authorized(self.run, self.sha))

    def test_other_branch(self):
        self.run['head_branch'] = 'feature/test'
        self.assertFalse(gate.authorized(self.run, self.sha))

    def test_wrong_workflow(self):
        self.run['path'] = '.github/workflows/untrusted.yml'
        self.assertFalse(gate.authorized(self.run, self.sha))

    def test_manual_ci_main(self):
        self.run['event'] = 'workflow_dispatch'
        self.assertTrue(gate.authorized(self.run, self.sha))


class MountPaths(unittest.TestCase):
    @unittest.skipIf(os.name == 'nt', 'Permisos POSIX: se comprueba en CI Linux')
    def test_nginx_config_readable_without_exposing_private_files(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            nginx = root/'nginx'
            snippets = nginx/'conf.d'
            snippets.mkdir(parents=True)
            config = snippets/'public.conf'
            config.write_text('server {}')
            nginx.chmod(0o700)
            snippets.chmod(0o700)
            config.chmod(0o600)
            private = root/'app.env'
            private.write_text('test-fixture-only')
            private.chmod(0o600)
            subprocess.run([os.sys.executable,str(HERE/'prepare-nginx-config.py'),str(nginx)],check=True)
            self.assertEqual(nginx.stat().st_mode & 0o777,0o755)
            self.assertEqual(snippets.stat().st_mode & 0o777,0o755)
            self.assertEqual(config.stat().st_mode & 0o777,0o644)
            self.assertEqual(private.stat().st_mode & 0o777,0o600)

    def test_migration_fingerprint_survives_windows_linux_line_endings(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            sql = root/'V1__test.sql'
            sql.write_bytes(b'SELECT 1;\nSELECT 2;\n')
            jar = root/'deployed.jar'
            with ZipFile(jar,'w') as archive:
                archive.writestr('BOOT-INF/classes/db/migration/V1__test.sql',b'SELECT 1;\r\nSELECT 2;\r\n')
            def fingerprint(path):
                return subprocess.check_output([os.sys.executable,str(HERE/'migration-fingerprint.py'),str(path)],text=True)
            self.assertEqual(fingerprint(root),fingerprint(jar))
            sql.write_bytes(b'SELECT 3;\n')
            self.assertNotEqual(fingerprint(root),fingerprint(jar))

    def test_daemon_volume_path_and_certificate_isolation(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            release = root / 'deploy/releases/test'
            release.mkdir(parents=True)
            conf = release / 'nginx.conf'
            conf.write_text('events {}')
            private = root / 'private'
            (private / 'server').mkdir(parents=True)
            (private / 'server/aquacontrol.key').write_text('test fixture, not a real key')
            cfg = dict(services={'proxy': {'volumes': [
                dict(type='bind', source=str(conf), target='/etc/nginx/nginx.conf'),
                dict(type='bind', source=str(release / 'certs/aquacontrol.key'), target='/server.key'),
                dict(type='volume', source='existing_data', target='/data')]}},
                secrets={'google_maps_browser_key': {'environment': 'VITE_GOOGLE_MAPS_API_KEY'}})
            env = dict(os.environ, DEPLOY_ROOT=str(root / 'deploy'), DEPLOY_PRIVATE=str(private),
                       DEPLOY_MOUNT='/engine/deploy', PRIVATE_MOUNT='/engine/private')
            result = subprocess.run([os.sys.executable, str(HERE / 'render-deployment.py')],
                                    input=json.dumps(cfg), capture_output=True, text=True, env=env)
            self.assertEqual(result.returncode, 0, result.stderr)
            out = json.loads(result.stdout)
            mounts = out['services']['proxy']['volumes']
            self.assertEqual(mounts[0]['source'], '/engine/deploy/releases/test/nginx.conf')
            self.assertEqual(mounts[1]['source'], '/engine/private/server/aquacontrol.key')
            self.assertFalse(mounts[1]['bind']['create_host_path'])
            self.assertEqual(mounts[2]['source'], 'existing_data')
            self.assertNotIn('ca.key', result.stdout)

    def test_shell_files_use_lf(self):
        for file in list(HERE.glob('*.sh')) + list((HERE.parent / 'runner').glob('*.sh')):
            self.assertNotIn(b'\r', file.read_bytes(), str(file))


if __name__ == '__main__':
    unittest.main(verbosity=2)
