package se.fk.github.informationsutbytebff.integration;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.IndividControllerApi;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.InkomstControllerApi;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.PeriodiseringControllerApi;

/**
 * REST client for {@code rimfrost-service-informationsutbyte}.
 *
 * <p>Extends {@link IndividControllerApi} (for {@code GET /individ/{id}}),
 * {@link InkomstControllerApi} (for {@code POST} and {@code PATCH} on inkomst endpoints), and
 * {@link PeriodiseringControllerApi} (for {@code POST} and {@code PATCH} on periodisering endpoints).
 */
@RegisterRestClient(configKey = "informationsutbyte")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface InformationsutbyteClient extends IndividControllerApi, InkomstControllerApi, PeriodiseringControllerApi
{
}
