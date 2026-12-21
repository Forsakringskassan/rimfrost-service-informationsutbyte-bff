package se.fk.github.informationsutbytebff.controller;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Path;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import se.fk.github.informationsutbytebff.integration.ReferensdataClient;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.ReferensdataControllerApi;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Referensdata;

/**
 * BFF controller implementing {@link ReferensdataControllerApi} (IUBFF-FR-10).
 *
 * <p>Delegates each referensdata endpoint straight through to
 * {@code rimfrost-adapter-referensdata} without transformation.
 */
@Path("/")
@ApplicationScoped
public class ReferensdataController implements ReferensdataControllerApi
{

   @RestClient
   ReferensdataClient referensdataClient;

   /** {@inheritDoc} */
   @Override
   public List<Referensdata> getIdtyper()
   {
      return toList(referensdataClient.getIdtyper());
   }

   /** {@inheritDoc} */
   @Override
   public List<Referensdata> getYrkandestatusar()
   {
      return toList(referensdataClient.getYrkandestatusar());
   }

   /** {@inheritDoc} */
   @Override
   public List<Referensdata> getAvsiktstyper()
   {
      return toList(referensdataClient.getAvsiktstyper());
   }

   /** {@inheritDoc} */
   @Override
   public List<Referensdata> getKanaltyper()
   {
      return toList(referensdataClient.getKanaltyper());
   }

   /** {@inheritDoc} */
   @Override
   public List<Referensdata> getUppgiftlamnandetyper()
   {
      return toList(referensdataClient.getUppgiftlamnandetyper());
   }

   /**
    * Maps a list of referensdata-spec {@code Referensdata} to BFF-spec {@code Referensdata}.
    *
    * <p>Both types share the same shape ({@code id}, {@code kod}, {@code namn}) but live in
    * different generated packages.
    */
   private static List<Referensdata> toList(
         List<se.fk.rimfrost.jaxrsspec.controllers.generatedsource.model.Referensdata> source)
   {
      return source.stream()
            .map(ReferensdataController::toBff)
            .toList();
   }

   private static Referensdata toBff(
         se.fk.rimfrost.jaxrsspec.controllers.generatedsource.model.Referensdata src)
   {
      var dst = new Referensdata();
      dst.setId(src.getId());
      dst.setKod(src.getKod());
      dst.setNamn(src.getNamn());
      return dst;
   }

}
