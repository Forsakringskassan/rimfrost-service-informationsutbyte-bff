package se.fk.github.informationsutbytebff.mapper;

import jakarta.enterprise.context.ApplicationScoped;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyPeriodisering;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Periodisering;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PeriodiseringPatch;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchPeriodisering;

/**
 * Maps periodisering types between the BFF API model and the informationsutbyte backend model.
 *
 * <p>All periodisering types on both sides have the same field names and types, so each method
 * is a straightforward field-by-field copy.
 */
@ApplicationScoped
public class PeriodiseringMapper
{

   /**
    * Maps a BFF {@code NyPeriodisering} to the backend {@code NyPeriodisering}.
    */
   public NyPeriodisering toBackend(
         se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyPeriodisering source)
   {
      var target = new NyPeriodisering();
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setSummaForPeriod(source.getSummaForPeriod());
      return target;
   }

   /**
    * Maps a BFF {@code PatchPeriodisering} to the backend {@code PeriodiseringPatch}.
    */
   public PeriodiseringPatch toBackendPatch(PatchPeriodisering source)
   {
      var target = new PeriodiseringPatch();
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setSummaForPeriod(source.getSummaForPeriod());
      return target;
   }

   /**
    * Maps a backend {@code Periodisering} to the BFF {@code Periodisering}.
    */
   public se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering toBff(
         Periodisering source)
   {
      var target = new se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering();
      target.setId(source.getId());
      target.setVersion(source.getVersion());
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setSummaForPeriod(source.getSummaForPeriod());
      return target;
   }

   /**
    * Maps a BFF {@code Periodisering} to the backend {@code Periodisering}.
    *
    * <p>Used when patching an inkomst: {@code PatchInkomstAvTjanst.periodiseringar} holds BFF
    * {@code Periodisering} instances that must be converted for {@code InkomstPatch}.
    */
   public Periodisering toBackendPeriodisering(
         se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering source)
   {
      var target = new Periodisering();
      target.setId(source.getId());
      target.setVersion(source.getVersion());
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setSummaForPeriod(source.getSummaForPeriod());
      return target;
   }
}
