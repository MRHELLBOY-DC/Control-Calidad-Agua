package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.util.Arrays;
import org.apache.catalina.valves.RemoteIpValve;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.boot.tomcat.TomcatWebServer;

/** Socket HTTP real + Tomcat nativo. El servlet de observacion existe solo en este test. */
class ForwardedHeadersIT {
  @Test
  void interpretaHttpsSoloDesdeProxyConfiable() throws Exception {
    try (var context = new SpringApplicationBuilder(BackendAdminApplication.class)
        .web(WebApplicationType.SERVLET)
        .initializers(ctx -> ctx.getBeanFactory().registerSingleton("forwardedProbe",
            (ServletContextInitializer) servletContext -> {
              var registration = servletContext.addServlet("forwardedProbe", new HttpServlet() {
                @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
                  res.getWriter().write(req.getScheme()+"|"+req.isSecure()+"|"+req.getServerName()+"|"+req.getServerPort()+"|"+req.getRemoteAddr());
                }
              });
              registration.addMapping("/api/public/test-forwarded");
            }))
        .run("--server.port=0", "--app.jwt.secret="+TestJwtSecret.VALUE)) {
      var server = (TomcatWebServer) ((ServletWebServerApplicationContext) context).getWebServer();
      int port = server.getPort();
      var client = HttpClient.newHttpClient();
      var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/public/test-forwarded"))
          .header("X-Forwarded-Proto","https").header("X-Forwarded-Host","admin.aquacontrol.test")
          .header("X-Forwarded-Port","443").header("X-Forwarded-For","203.0.113.8").GET().build();
      var response = client.send(request, HttpResponse.BodyHandlers.ofString());
      assertEquals(200,response.statusCode());
      assertEquals("https|true|admin.aquacontrol.test|443|203.0.113.8",response.body());
      var valve = (RemoteIpValve) Arrays.stream(server.getTomcat().getEngine().getPipeline().getValves())
          .filter(v -> v instanceof RemoteIpValve).findFirst().orElseThrow();
      var original = valve.getInternalProxies();
      try {
        valve.setInternalProxies("192.0.2.1");
        response = client.send(request,HttpResponse.BodyHandlers.ofString());
        assertEquals("http|false|127.0.0.1|"+port+"|127.0.0.1",response.body());
      } finally { valve.setInternalProxies(original); }
    }
  }
}
