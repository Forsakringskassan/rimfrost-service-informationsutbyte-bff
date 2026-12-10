package se.fk.github.informationsutbytebff.mapper;

import org.mapstruct.Mapper;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.PeriodiseringPatch;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchPeriodisering;

/**
 * Maps periodisering types between the BFF API model and the informationsutbyte backend model.
 *
 * <p>All periodisering types on both sides have identical field names and types
 * ({@code from}, {@code tom}, {@code summaForPeriod}, plus {@code id}/{@code version} on
 * {@code Periodisering}), so no explicit field mappings are needed.
 */
@Mapper(componentModel = "cdi")
public interface PeriodiseringMapper
{

   /**
    * Maps a BFF {@code NyPeriodisering} to the backend {@code NyPeriodisering}.
    */
   se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyPeriodisering toBackend(
         se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyPeriodisering source);

   /**
    * Maps a BFF {@code PatchPeriodisering} to the backend {@code PeriodiseringPatch}.
    */
   PeriodiseringPatch toBackendPatch(PatchPeriodisering source);

   /**
    * Maps a backend {@code Periodisering} to the BFF {@code Periodisering}.
    */
   se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering toBff(
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Periodisering source);

   /**
    * Maps a BFF {@code Periodisering} to the backend {@code Periodisering}.
    *
    * <p>Used when mapping inkomst patches: {@code PatchInkomstAvTjanst.periodiseringar}
    * holds BFF {@code Periodisering} instances that must be converted for {@code InkomstPatch}.
    */
   se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Periodisering toBackendPeriodisering(
         se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering source);
}
