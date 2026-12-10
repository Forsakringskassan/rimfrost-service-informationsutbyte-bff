package se.fk.github.informationsutbytebff.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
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
import se.fk.github.informationsutbytebff.integration.IndividClient;
import se.fk.github.informationsutbytebff.integration.InformationsutbyteClient;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Informationsutbyteshandelse;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstPatch;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomst;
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
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.SokIndividRequest;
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

   private static final TypeReference<List<Inkomst>> INKOMST_LIST = new TypeReference<>()
   {
   };

   @RestClient
   IndividClient individClient;

   @RestClient
   InformationsutbyteClient informationsutbyteClient;

   @Inject
   ObjectMapper objectMapper;

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-01: söker upp individens UUID via {@code rimfrost-service-individ} och hämtar
    * sedan individens inkomster via {@code rimfrost-service-informationsutbyte}.
    */
   @Override
   public SokIndividResponse sokIndivid(SokIndividRequest sokIndividRequest)
   {
      var individId = lookupIndividId(sokIndividRequest.getIndivid());
      var individ = informationsutbyteClient.getIndivid(individId);
      if (individ.getFysiskPerson() == null)
      {
         throw new InternalServerErrorException("Backend returnerade individ utan fysiskPerson");
      }
      List<Inkomst> bffInkomster = objectMapper.convertValue(individ.getFysiskPerson().getInkomster(), INKOMST_LIST);
      return new SokIndividResponse(new IndividData(bffInkomster));
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-02: söker upp individens UUID, skapar inkomsten via
    * {@code rimfrost-service-informationsutbyte} och returnerar den skapade inkomsten.
    */
   @POST
   @Path("/individ/inkomster")
   @Consumes(MediaType.APPLICATION_JSON)
   @Produces(MediaType.APPLICATION_JSON)
   @ResponseStatus(201)
   @Override
   public Inkomst skapaInkomst(SkapaInkomstRequest skapaInkomstRequest)
   {
      var individId = lookupIndividId(skapaInkomstRequest.getIndivid());

      var backendNyInkomst = objectMapper.convertValue(skapaInkomstRequest.getInkomst(),
            NyInkomst.class);

      var handelse = new Informationsutbyteshandelse(
            skapaInkomstRequest.getUppgiftslamnandeTypId(),
            skapaInkomstRequest.getKanaltypId(),
            skapaInkomstRequest.getOrsak());

      var postRequest = new PostInkomstRequest(backendNyInkomst, handelse);
      var backendInkomst = informationsutbyteClient.postInkomst(individId, postRequest);

      return objectMapper.convertValue(backendInkomst, Inkomst.class);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-03: söker upp individens UUID, uppdaterar inkomsten via
    * {@code rimfrost-service-informationsutbyte} och returnerar den uppdaterade inkomsten.
    * Backend svarar 404 om ingen inkomst med matchande id finns (IUBFF-FR-03.5).
    */
   @Override
   public Inkomst patchInkomst(UUID inkomstId, PatchInkomstRequest patchInkomstRequest)
   {
      var individId = lookupIndividId(patchInkomstRequest.getIndivid());

      // InkomstPatch is a flat partial object with no discriminator — convertValue works directly.
      var inkomstPatch = objectMapper.convertValue(patchInkomstRequest.getInkomst(),
            InkomstPatch.class);

      var handelse = new Informationsutbyteshandelse(
            patchInkomstRequest.getUppgiftslamnandeTypId(),
            patchInkomstRequest.getKanaltypId(),
            patchInkomstRequest.getOrsak());

      var patchRequest = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PatchInkomstRequest(
            inkomstPatch, handelse);
      var backendInkomst = informationsutbyteClient.patchInkomst(individId, inkomstId, patchRequest);

      return objectMapper.convertValue(backendInkomst, Inkomst.class);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-04: söker upp individens UUID, skapar periodiseringen via
    * {@code rimfrost-service-informationsutbyte} och returnerar den skapade periodiseringen.
    */
   @POST
   @Path("/individ/inkomster/{inkomstId}/periodiseringar")
   @Consumes(MediaType.APPLICATION_JSON)
   @Produces(MediaType.APPLICATION_JSON)
   @ResponseStatus(201)
   @Override
   public Periodisering skapaPeriodisering(UUID inkomstId,
         SkapaPeriodiseringRequest skapaPeriodiseringRequest)
   {
      var individId = lookupIndividId(skapaPeriodiseringRequest.getIndivid());

      var backendNyPeriodisering = objectMapper.convertValue(
            skapaPeriodiseringRequest.getPeriodisering(),
            se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyPeriodisering.class);

      var handelse = new Informationsutbyteshandelse(
            skapaPeriodiseringRequest.getUppgiftslamnandeTypId(),
            skapaPeriodiseringRequest.getKanaltypId(),
            skapaPeriodiseringRequest.getOrsak());

      var postRequest = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PostPeriodiseringRequest(
            backendNyPeriodisering, handelse);
      var backendPeriodisering = informationsutbyteClient.postPeriodisering(individId, inkomstId, postRequest);

      return objectMapper.convertValue(backendPeriodisering, Periodisering.class);
   }

   /**
    * {@inheritDoc}
    *
    * <p>IUBFF-FR-05: söker upp individens UUID, uppdaterar periodiseringen via
    * {@code rimfrost-service-informationsutbyte} och returnerar den uppdaterade periodiseringen.
    * Backend svarar 404 om ingen periodisering med matchande id finns (IUBFF-FR-05.5).
    */
   @Override
   public Periodisering patchPeriodisering(UUID inkomstId, UUID periodiseringId,
         PatchPeriodiseringRequest patchPeriodiseringRequest)
   {
      var individId = lookupIndividId(patchPeriodiseringRequest.getIndivid());

      var periodiseringPatch = objectMapper.convertValue(
            patchPeriodiseringRequest.getPeriodisering(),
            se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PeriodiseringPatch.class);

      var handelse = new Informationsutbyteshandelse(
            patchPeriodiseringRequest.getUppgiftslamnandeTypId(),
            patchPeriodiseringRequest.getKanaltypId(),
            patchPeriodiseringRequest.getOrsak());

      var patchRequest = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PatchPeriodiseringRequest(
            periodiseringPatch, handelse);
      var backendPeriodisering = informationsutbyteClient.patchPeriodisering(
            individId, inkomstId, periodiseringId, patchRequest);

      return objectMapper.convertValue(backendPeriodisering, Periodisering.class);
   }

   /**
    * Slår upp individens UUID via {@code rimfrost-service-individ} (IUBFF-FR-01.2).
    */
   private UUID lookupIndividId(Idtyp bffIdtyp)
   {
      var individIdtyp = new se.fk.rimfrost.api.individ.jaxrsspec.controllers.generatedsource.model.Idtyp();
      individIdtyp.setTypId(bffIdtyp.getTypId());
      individIdtyp.setVarde(bffIdtyp.getVarde());
      return individClient.searchIndivid(individIdtyp).getId();
   }

}
