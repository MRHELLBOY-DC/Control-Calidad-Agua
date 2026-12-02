"""Cliente HTTPS local con SNI/nombre y CA verificados, sin tocar DNS del host.
No usa un contexto inseguro: solo cambia el destino del socket a loopback.
"""
import http.client
import socket
import ssl
from pathlib import Path

CA = Path(__file__).resolve().parents[1] / 'certs/ca/ca.crt'

class LocalHTTPSConnection(http.client.HTTPSConnection):
    def connect(self):
        raw = socket.create_connection(('127.0.0.1', self.port), self.timeout)
        try:
            self.sock = self._context.wrap_socket(raw, server_hostname=self.host)
        except BaseException:
            raw.close()
            raise

def request(domain, route='/', method='GET', body=None, headers=None, port=443):
    context = ssl.create_default_context(cafile=str(CA))
    context.minimum_version = ssl.TLSVersion.TLSv1_2
    connection = LocalHTTPSConnection(domain, port, timeout=15, context=context)
    try:
        connection.request(method, route, body=body, headers={'Host':domain, **(headers or {})})
        response=connection.getresponse()
        return response.status, dict(response.getheaders()), response.read()
    finally:
        connection.close()
