package se.fk.github.informationsutbytebff.health;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.Readiness;
import se.fk.rimfrost.framework.bff.health.UpstreamHealthCheck;

/**
 * Produces readiness health checks for upstream services (IUBFF-NFR-01.2).
 */
@ApplicationScoped
public class HealthCheckProducer
{

   /**
    * Readiness check that probes {@code rimfrost-service-individ}.
    */
   @Readiness
   @Produces
   HealthCheck individHealthCheck()
   {
      return UpstreamHealthCheck.fromConfig("individ", "quarkus.rest-client.individ.url", 2000);
   }

   /**
    * Readiness check that probes {@code rimfrost-service-informationsutbyte}.
    */
   @Readiness
   @Produces
   HealthCheck informationsutbyteHealthCheck()
   {
      return UpstreamHealthCheck.fromConfig(
            "informationsutbyte", "quarkus.rest-client.informationsutbyte.url", 2000);
   }
}
