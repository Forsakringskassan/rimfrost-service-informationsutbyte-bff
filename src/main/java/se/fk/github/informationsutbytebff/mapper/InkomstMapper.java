package se.fk.github.informationsutbytebff.mapper;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvKapital;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvNaringsverksamhet;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvTjanst;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstPatch;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Inkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Inkomsttyp;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomstAvKapital;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomstAvNaringsverksamhet;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomstAvTjanst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchInkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchInkomstAvTjanst;

// Backend subtype aliases used below — FQN needed because BFF has identically-named classes:
// se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvTjanst
// se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvKapital
// se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvNaringsverksamhet
// se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvTjanst (BFF)
// (backend InkomstAvTjanst/Kapital/Naringsverksamhet are imported above)

/**
 * Maps inkomst types between the BFF API model and the informationsutbyte backend model.
 *
 * <p>Polymorphic dispatch uses {@code instanceof} pattern matching on the BFF source types.
 * BFF subtypes are imported; backend subtypes with name collisions use fully qualified names —
 * the same verbosity problem MapStruct hides behind {@code @SubclassMapping} annotation parameters.
 *
 * <p>Enum conversion uses {@code Enum.valueOf} on the constant name, which works because both
 * sides use the same constant names ({@code TJANST}, {@code KAPITAL}, {@code NARINGSVERKSAMHET}).
 */
@ApplicationScoped
public class InkomstMapper
{

   @Inject
   PeriodiseringMapper periodiseringMapper;

   // --- NyInkomst: BFF → backend (IUBFF-FR-03) ---

   /**
    * Maps a BFF {@code NyInkomst} and its subtypes to the backend equivalent.
    */
   public se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomst toBackendNyInkomst(
         NyInkomst source)
   {
      if (source instanceof NyInkomstAvTjanst s)
      {
         var target = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvTjanst();
         copyNyInkomstBase(s, target);
         target.setPeriodiseringar(s.getPeriodiseringar().stream()
               .map(periodiseringMapper::toBackend)
               .toList());
         return target;
      }
      if (source instanceof NyInkomstAvKapital s)
      {
         var target = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvKapital();
         copyNyInkomstBase(s, target);
         return target;
      }
      if (source instanceof NyInkomstAvNaringsverksamhet s)
      {
         var target = new se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvNaringsverksamhet();
         copyNyInkomstBase(s, target);
         return target;
      }
      throw new IllegalArgumentException("Okänd NyInkomst-typ: " + source.getClass());
   }

   private void copyNyInkomstBase(
         NyInkomst source,
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomst target)
   {
      target.setTyp(
            se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomst.TypEnum.valueOf(
                  source.getTyp().name()));
      target.setBelopp(source.getBelopp());
      target.setDatum(source.getDatum());
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setBeskrivning(source.getBeskrivning());
   }

   // --- Inkomst: backend → BFF (IUBFF-FR-02) ---

   /**
    * Maps a backend {@code Inkomst} and its subtypes to the BFF equivalent.
    */
   public Inkomst toBff(
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Inkomst source)
   {
      if (source instanceof InkomstAvTjanst s)
      {
         var target = new se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.InkomstAvTjanst();
         copyInkomstBase(s, target);
         target.setPeriodiseringar(s.getPeriodiseringar().stream()
               .map(periodiseringMapper::toBff)
               .toList());
         return target;
      }
      if (source instanceof InkomstAvKapital s)
      {
         var target = new se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.InkomstAvKapital();
         copyInkomstBase(s, target);
         return target;
      }
      if (source instanceof InkomstAvNaringsverksamhet s)
      {
         var target = new se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.InkomstAvNaringsverksamhet();
         copyInkomstBase(s, target);
         return target;
      }
      throw new IllegalArgumentException("Okänd Inkomst-typ: " + source.getClass());
   }

   private void copyInkomstBase(
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Inkomst source,
         Inkomst target)
   {
      target.setTyp(Inkomsttyp.valueOf(source.getTyp().name()));
      target.setId(source.getId());
      target.setVersion(source.getVersion());
      target.setBelopp(source.getBelopp());
      target.setDatum(source.getDatum());
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setBeskrivning(source.getBeskrivning());
   }

   // --- PatchInkomst → InkomstPatch: BFF → backend (IUBFF-FR-04) ---

   /**
    * Maps a BFF {@code PatchInkomst} to the flat backend {@code InkomstPatch}.
    *
    * <p>The backend {@code InkomstPatch} has no {@code typ} discriminator. For
    * {@code PatchInkomstAvTjanst}, {@code periodiseringar} is copied directly.
    */
   public InkomstPatch toBackendPatch(PatchInkomst source)
   {
      var target = new InkomstPatch();
      target.setBelopp(source.getBelopp());
      target.setDatum(source.getDatum());
      target.setFrom(source.getFrom());
      target.setTom(source.getTom());
      target.setBeskrivning(source.getBeskrivning());
      if (source instanceof PatchInkomstAvTjanst avTjanst && avTjanst.getPeriodiseringar() != null)
      {
         target.setPeriodiseringar(avTjanst.getPeriodiseringar().stream()
               .map(periodiseringMapper::toBackendPeriodisering)
               .toList());
      }
      return target;
   }
}
