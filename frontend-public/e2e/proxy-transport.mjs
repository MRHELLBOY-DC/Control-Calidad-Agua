import dns from 'node:dns';
/** Transporte de pruebas para dominios .test sin modificar hosts de Windows.
 * Chromium resuelve únicamente los dos dominios locales. APIRequestContext usa
 * la dirección del proxy con Host original porque su DNS es independiente.
 */
export function proxyBrowserArgs() {
  return process.env.E2E_PROXY_URL ? [
    '--host-resolver-rules=MAP aquacontrol.test 127.0.0.1, MAP admin.aquacontrol.test 127.0.0.1',
    '--no-proxy-server',
  ] : [];
}
export function configureProxyTransport(context) {
  if (!process.env.E2E_PROXY_URL) return;
  if(process.env.E2E_PROXY_URL.startsWith('https:')) {
    // Solo el proceso de pruebas. Preservar hostname/SNI y validacion TLS.
    // NODE_EXTRA_CA_CERTS debe configurarse antes de iniciar Node.
    if(!dns.lookup.aquaControlMapped) {
      const original=dns.lookup.bind(dns);
      const mapped=(hostname,options,callback)=>{
        if(!['aquacontrol.test','admin.aquacontrol.test'].includes(hostname)) return original(hostname,options,callback);
        if(typeof options==='function'){callback=options;options={};}
        queueMicrotask(()=>options?.all ? callback(null,[{address:'127.0.0.1',family:4}]) : callback(null,'127.0.0.1',4));
      };
      mapped.aquaControlMapped=true;dns.lookup=mapped;
      const originalPromise=dns.promises.lookup.bind(dns.promises);
      dns.promises.lookup=async (hostname,options={})=>{
        if(!['aquacontrol.test','admin.aquacontrol.test'].includes(hostname))return originalPromise(hostname,options);
        if(options.all)return options.family===6?[]:[{address:'127.0.0.1',family:4}];
        return {address:'127.0.0.1',family:4};
      };
    }
    return;
  }
  for (const method of ['fetch','get','post','put','patch','delete','head']) {
    const original=context.request[method].bind(context.request);
    context.request[method]=(url,options={})=>{
      const parsed=new URL(url);
      if (['aquacontrol.test','admin.aquacontrol.test'].includes(parsed.hostname)) {
        return original(process.env.E2E_PROXY_URL+parsed.pathname+parsed.search,{
          ...options,headers:{...options.headers,Host:parsed.host},
        });
      }
      return original(url,options);
    };
  }
}
