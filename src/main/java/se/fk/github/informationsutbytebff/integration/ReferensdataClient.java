package se.fk.github.informationsutbytebff.integration;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import se.fk.rimfrost.jaxrsspec.controllers.generatedsource.ReferensdataControllerApi;

/**
 * REST client for {@code rimfrost-adapter-referensdata}.
 *
 * <p>Extends {@link ReferensdataControllerApi} for all referensdata endpoints
 * (idtyp, yrkandestatus, avsiktstyp, kanaltyp, uppgiftlamnandetyp).
 */
@RegisterRestClient(configKey = "referensdata")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface ReferensdataClient extends ReferensdataControllerApi
{
}
