package se.fk.github.informationsutbytebff.controller;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.ResponseStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import se.fk.github.informationsutbytebff.integration.IndividClient;
import se.fk.github.informationsutbytebff.integration.InformationsutbyteClient;
import se.fk.github.informationsutbytebff.mapper.InkomstMapper;
import se.fk.github.informationsutbytebff.mapper.PeriodiseringMapper;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Informationsutbyteshandelse;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PostInkomstRequest;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.InformationsutbyteBffControllerApi;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Idtyp;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.IndividData;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Inkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchInkomstRequest;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchPeriodiseringRequest;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.SkapaInkomstRequest;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.SkapaPeriodiseringRequest;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.SokIndividResponse;

/**
 * BFF controller implementing {@link InformationsutbyteBffControllerApi}.
 *
 * <p>Coordinates calls to {@code rimfrost-service-individ} (individ UUID lookup) and
 * {@code rimfrost-service-informationsutbyte} (individ data, inkomst CRUD).
 */
@Path("/")
@ApplicationScoped
public class InformationsutbyteBffController implements InformationsutbyteBffControllerApi
{

   private static final Logger log = LoggerFactory.getLogger(InformationsutbyteBffController.class);

   @RestClient
   IndividClient individClient;

   @RestClient
   InformationsutbyteClient informationsutbyteClient;

   @Inject
   InkomstMapper inkomstMapper;

   @Inject
   PeriodiseringMapper periodiseringMapper;

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-01.1: söker upp individens UUID via {@code rimfrost-service-individ} och returnerar
    * individens id.
    */
   @Override
   public @Valid SokIndividResponse sokIndivid(Idtyp idtyp)
   {
      var individId = lookupIndividId(idtyp);
      return new SokIndividResponse(individId);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-02.1: hämtar individdata inklusive inkomster via
    * {@code rimfrost-service-informationsutbyte}.
    */
   @Override
   public @Valid IndividData getIndivid(UUID individId)
   {
      var individ = informationsutbyteClient.getIndivid(individId);
      if (individ.getFysiskPerson() == null)
      {
         log.error("Backend returnerade individ utan fysiskPerson för individId={}", individId);
         throw new InternalServerErrorException("Backend returnerade individ utan fysiskPerson");
      }
      List<Inkomst> bffInkomster = individ.getFysiskPerson().getInkomster().stream()
            .map(inkomstMapper::toBff)
            .toList();
      return new IndividData(bffInkomster);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-03.3: skapar inkomsten via {@code rimfrost-service-informationsutbyte} och returnerar
    * den skapade inkomsten.
    */
   @POST
   @Path("/individ/{individId}/inkomster")
   @Consumes(MediaType.APPLICATION_JSON)
   @Produces(MediaType.APPLICATION_JSON)
   @ResponseStatus(201)
   @Override
   public @Valid Inkomst skapaInkomst(UUID individId, SkapaInkomstRequest skapaInkomstRequest)
   {
      var backendNyInkomst = inkomstMapper.toBackendNyInkomst(skapaInkomstRequest.getInkomst());
      var handelse = new Informationsutbyteshandelse(
            skapaInkomstRequest.getUppgiftslamnandeTypId(),
            skapaInkomstRequest.getKanaltypId(),
            skapaInkomstRequest.getOrsak());
      var postRequest = new PostInkomstRequest(backendNyInkomst, handelse);
      var backendInkomst = informationsutbyteClient.postInkomst(individId, postRequest);
      return inkomstMapper.toBff(backendInkomst);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-04.3: uppdaterar inkomsten via {@code rimfrost-service-informationsutbyte} och
    * returnerar den uppdaterade inkomsten. Backend svarar 404 om ingen inkomst med matchande id
    * finns (IUBFF-FR-04.4).
    */
   @Override
   public @Valid Inkomst patchInkomst(UUID individId, UUID inkomstId,
         PatchInkomstRequest patchInkomstRequest)
   {
      var inkomstPatch = inkomstMapper.toBackendPatch(patchInkomstRequest.getInkomst());
      var handelse = new Informationsutbyteshandelse(
            patchInkomstRequest.getUppgiftslamnandeTypId(),
            patchInkomstRequest.getKanaltypId(),
            patchInkomstRequest.getOrsak());
      var patchRequest = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PatchInkomstRequest(
            inkomstPatch, handelse);
      var backendInkomst = informationsutbyteClient.patchInkomst(individId, inkomstId, patchRequest);
      return inkomstMapper.toBff(backendInkomst);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-05.3: skapar periodiseringen via {@code rimfrost-service-informationsutbyte} och
    * returnerar den skapade periodiseringen.
    */
   @POST
   @Path("/individ/{individId}/inkomster/{inkomstId}/periodiseringar")
   @Consumes(MediaType.APPLICATION_JSON)
   @Produces(MediaType.APPLICATION_JSON)
   @ResponseStatus(201)
   @Override
   public @Valid Periodisering skapaPeriodisering(UUID individId, UUID inkomstId,
         SkapaPeriodiseringRequest skapaPeriodiseringRequest)
   {
      var backendNyPeriodisering = periodiseringMapper.toBackend(skapaPeriodiseringRequest.getPeriodisering());
      var handelse = new Informationsutbyteshandelse(
            skapaPeriodiseringRequest.getUppgiftslamnandeTypId(),
            skapaPeriodiseringRequest.getKanaltypId(),
            skapaPeriodiseringRequest.getOrsak());
      var postRequest = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PostPeriodiseringRequest(
            backendNyPeriodisering, handelse);
      var backendPeriodisering = informationsutbyteClient.postPeriodisering(individId, inkomstId, postRequest);
      return periodiseringMapper.toBff(backendPeriodisering);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-06.3: uppdaterar periodiseringen via {@code rimfrost-service-informationsutbyte} och
    * returnerar den uppdaterade periodiseringen. Backend svarar 404 om ingen periodisering med
    * matchande id finns (IUBFF-FR-06.4).
    */
   @Override
   public @Valid Periodisering patchPeriodisering(UUID individId, UUID inkomstId, UUID periodiseringId,
         PatchPeriodiseringRequest patchPeriodiseringRequest)
   {
      var periodiseringPatch = periodiseringMapper.toBackendPatch(patchPeriodiseringRequest.getPeriodisering());
      var handelse = new Informationsutbyteshandelse(
            patchPeriodiseringRequest.getUppgiftslamnandeTypId(),
            patchPeriodiseringRequest.getKanaltypId(),
            patchPeriodiseringRequest.getOrsak());
      var patchRequest = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PatchPeriodiseringRequest(
            periodiseringPatch, handelse);
      var backendPeriodisering = informationsutbyteClient.patchPeriodisering(
            individId, inkomstId, periodiseringId, patchRequest);
      return periodiseringMapper.toBff(backendPeriodisering);
   }

   /**
    * Slår upp individens UUID via {@code rimfrost-service-individ} (IUBFF-FR-01.2).
    */
   private UUID lookupIndividId(Idtyp bffIdtyp)
   {
      var individIdtyp = new se.fk.rimfrost.api.individ.jaxrsspec.controllers.generatedsource.model.Idtyp();
      individIdtyp.setTypId(bffIdtyp.getTypId().toString());
      individIdtyp.setVarde(bffIdtyp.getVarde());
      return individClient.searchIndivid(individIdtyp).getId();
   }

}
