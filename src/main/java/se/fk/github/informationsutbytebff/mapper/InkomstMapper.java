package se.fk.github.informationsutbytebff.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.SubclassMapping;
import se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstPatch;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Inkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.InkomstAvKapital;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.InkomstAvNaringsverksamhet;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.InkomstAvTjanst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Inkomsttyp;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomstAvKapital;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomstAvNaringsverksamhet;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.NyInkomstAvTjanst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchInkomst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.PatchInkomstAvTjanst;
import se.fk.rimfrost.service.informationsutbyte.bff.jaxrsspec.controllers.generatedsource.model.Periodisering;

/**
 * Maps inkomst types between the BFF API model and the informationsutbyte backend model.
 *
 * <p>An abstract class is required to support {@code @SubclassMapping} (polymorphic dispatch for
 * the {@code Inkomst} and {@code NyInkomst} hierarchies) and the {@code @AfterMapping} needed to
 * copy {@code PatchInkomstAvTjanst.periodiseringar} to the flat {@code InkomstPatch} target.
 *
 * <p>The {@code typ} discriminator is a standalone {@link Inkomsttyp} enum on the BFF side and a
 * nested {@code TypEnum} on the backend side. MapStruct resolves the conversion automatically
 * because all enum constant names match ({@code TJANST}, {@code KAPITAL}, {@code NARINGSVERKSAMHET}).
 */
@Mapper(componentModel = "cdi", uses = PeriodiseringMapper.class, unmappedSourcePolicy = ReportingPolicy.WARN, unmappedTargetPolicy = ReportingPolicy.ERROR)
public abstract class InkomstMapper
{

   // --- NyInkomst: BFF → backend (IUBFF-FR-02) ---

   /**
    * Maps a BFF {@code NyInkomst} and its subtypes to the backend equivalent.
    *
    * <p>{@code NyInkomstAvTjanst.periodiseringar} (a list of BFF {@code NyPeriodisering}) is
    * converted element-by-element via {@link PeriodiseringMapper#toBackend}.
    */
   @SubclassMapping(source = NyInkomstAvTjanst.class, target = se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvTjanst.class)
   @SubclassMapping(source = NyInkomstAvKapital.class, target = se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvKapital.class)
   @SubclassMapping(source = NyInkomstAvNaringsverksamhet.class, target = se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvNaringsverksamhet.class)
   public abstract se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomst toBackendNyInkomst(
         NyInkomst source);

   /**
    * Explicit subtype mapping for {@code NyInkomstAvTjanst}; declared to suppress the
    * {@code removePeriodiseringarItem} fluent-builder helper that MapStruct otherwise
    * treats as an unmapped target property.
    */
   @Mapping(target = "removePeriodiseringarItem", ignore = true)
   protected abstract se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomstAvTjanst toBackendNyInkomstAvTjanst(
         NyInkomstAvTjanst source);

   // --- Inkomst: backend → BFF (IUBFF-FR-01) ---

   /**
    * Maps a backend {@code Inkomst} and its subtypes to the BFF equivalent.
    *
    * <p>{@code InkomstAvTjanst.periodiseringar} (a list of backend {@code Periodisering}) is
    * converted element-by-element via {@link PeriodiseringMapper#toBff}.
    */
   @SubclassMapping(source = se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvTjanst.class, target = InkomstAvTjanst.class)
   @SubclassMapping(source = se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvKapital.class, target = InkomstAvKapital.class)
   @SubclassMapping(source = se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvNaringsverksamhet.class, target = InkomstAvNaringsverksamhet.class)
   public abstract Inkomst toBff(
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Inkomst source);

   /**
    * Explicit subtype mapping for {@code InkomstAvTjanst} (backend → BFF); suppresses
    * {@code removePeriodiseringarItem} on the BFF target class.
    */
   @Mapping(target = "removePeriodiseringarItem", ignore = true)
   protected abstract InkomstAvTjanst toBffInkomstAvTjanst(
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.InkomstAvTjanst source);

   // --- PatchInkomst → InkomstPatch: BFF → backend (IUBFF-FR-03) ---

   /**
    * Maps a BFF {@code PatchInkomst} to the flat backend {@code InkomstPatch}.
    *
    * <p>The backend {@code InkomstPatch} has no {@code typ} discriminator. The
    * {@code periodiseringar} field is populated in {@link #mapPeriodiseringar} for
    * {@code PatchInkomstAvTjanst} subtypes; it is explicitly ignored here to prevent
    * MapStruct from attempting an unsupported source-less mapping.
    */
   @Mapping(target = "periodiseringar", ignore = true)
   @Mapping(target = "removePeriodiseringarItem", ignore = true)
   public abstract InkomstPatch toBackendPatch(PatchInkomst source);

   /**
    * Copies {@code periodiseringar} from {@code PatchInkomstAvTjanst} to {@code InkomstPatch}.
    *
    * <p>This hook runs after {@link #toBackendPatch} completes the base-field mapping.
    * The instanceof check is required because the method receives the base {@code PatchInkomst}
    * type; MapStruct does not dispatch {@code @AfterMapping} polymorphically.
    */
   @AfterMapping
   protected void mapPeriodiseringar(PatchInkomst source, @MappingTarget InkomstPatch target)
   {
      if (source instanceof PatchInkomstAvTjanst avTjanst && avTjanst.getPeriodiseringar() != null)
      {
         target.setPeriodiseringar(avTjanst.getPeriodiseringar().stream()
               .map(this::toBackendPeriodisering)
               .toList());
      }
   }

   // --- Enum conversions (auto-implemented by MapStruct via name-matching) ---

   /**
    * Converts BFF {@link Inkomsttyp} to the backend {@code NyInkomst.TypEnum}.
    */
   protected abstract se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.NyInkomst.TypEnum toBackendNyInkomstTyp(
         Inkomsttyp typ);

   /**
    * Converts BFF {@link Inkomsttyp} to the backend {@code Inkomst.TypEnum}.
    */
   protected abstract se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Inkomst.TypEnum toBackendInkomstTyp(
         Inkomsttyp typ);

   /**
    * Converts the backend {@code Inkomst.TypEnum} to the BFF {@link Inkomsttyp}.
    */
   protected abstract Inkomsttyp toBffTyp(
         se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Inkomst.TypEnum typ);

   // --- Delegate to PeriodiseringMapper (via uses) ---

   /**
    * Converts a BFF {@link Periodisering} to the backend equivalent; delegated via
    * {@code uses = PeriodiseringMapper.class} to {@link PeriodiseringMapper#toBackendPeriodisering}.
    *
    * <p>Called from {@link #mapPeriodiseringar} when processing {@code PatchInkomstAvTjanst}.
    */
   protected abstract se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.model.Periodisering toBackendPeriodisering(
         Periodisering source);
}
