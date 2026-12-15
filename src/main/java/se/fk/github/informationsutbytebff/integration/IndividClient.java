package se.fk.github.informationsutbytebff.integration;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import se.fk.rimfrost.api.individ.jaxrsspec.controllers.generatedsource.IndividControllerApi;

/**
 * REST client for {@code rimfrost-service-individ} — resolves an individ UUID from an identifier.
 */
@RegisterRestClient(configKey = "individ")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface IndividClient extends IndividControllerApi
{
}
