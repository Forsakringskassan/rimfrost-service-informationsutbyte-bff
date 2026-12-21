package se.fk.github.informationsutbytebff;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.util.Map;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/**
 * WireMock server for {@code rimfrost-adapter-referensdata} in integration tests.
 */
public class ReferensdataWireMockTestResource implements QuarkusTestResourceLifecycleManager
{

   private static WireMockServer server;

   /** Returns the running WireMock server for use in test stubs. */
   public static WireMockServer getServer()
   {
      return server;
   }

   static final int PORT = 9193;

   @Override
   public Map<String, String> start()
   {
      server = new WireMockServer(wireMockConfig().port(PORT));
      server.start();
      return Map.of("quarkus.rest-client.referensdata.url", server.baseUrl());
   }

   @Override
   public void stop()
   {
      if (server != null)
      {
         server.stop();
         server = null;
      }
   }
}
