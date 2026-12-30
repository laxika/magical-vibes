package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.regex.Pattern;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Build-time backstop for the Card immutability invariant (runtime counterpart:
 * {@code Card.freeze()}): live Card objects are shared between the real game and AI simulation
 * copies, so mutating one from game logic leaks state across games. Only classes that assemble
 * <em>freshly created</em> Card instances (token/copy creation, game setup, the modal
 * copy-on-cast) may call Card mutators.
 */
class CardImmutabilityArchTest {

    private static final Pattern MUTATOR_NAMES = Pattern.compile(
            "set[A-Z]\\w*|add[A-Z]\\w*|target|registerEffectTargetIndex|clearRuntimeSpellTargets"
                    + "|copyTargetingFrom|removeKeyword");

    /**
     * Classes allowed to call Card mutators. Each either mutates a Card it just created
     * ({@code new Card()} / {@code createRuntimeCopy()}) or runs before the card is frozen
     * (game setup, card constructors). Before adding a class here, confirm the instance it
     * mutates can never be a live, shared card.
     */
    private static final Set<String> WHITELISTED_CLASSES = Set.of(
            "Card",                    // its own builder API
            "SpellTarget",             // construction-time builder callback into Card
            "CardPrinting",            // stamps printing data on freshly constructed cards and their back faces
            "GameSetupService",        // stamps ownerId, then freezes
            "SpellCastingService",     // adds what the cast announces to the runtime copy it just created
            "CastModes",               // gives the runtime copy a cast just made its chosen modes' characteristics
            "CastCostPayment",         // puts the printed mana cost back on the runtime copy the cast made
            "GraveyardCastRules",      // puts the announced X in the runtime copy a permission's filter judges
            "LandPlayService",         // sets the owner of the runtime copy it just created
            "AlternateHandCast",       // sets the cleave or mutate target filter on a fresh runtime copy
            "SpellCastFinalizer",      // assembles a fresh face-down spell's characteristics, then freezes them
            "ReduceCastCostForMatchingSpellsEffectHandler", // assembles a fresh face-down card for cost evaluation
            "AbilityActivationService", // records effective sacrificed-land types on a fresh runtime copy
            "DestructionSupport",      // records a sacrificed permanent's effective types on a fresh runtime copy, then freezes it
            "StackResolutionService",  // marks a fresh runtime copy of a resolving copied permanent spell as a token
            "AiDecisionEngine",        // mutates the evaluation runtime copy it just created
            "PermanentCopierService",  // assembles fresh clone-copy cards
            "CloneService",            // "except it has ..." on the fresh clone-copy card
            "CopySupport",             // assembles fresh spell-copy cards
            "CopyControllerCastSpellEffectHandler", // decorates the fresh spell-copy card
            "CopySpellEffectHandler",  // decorates the fresh spell-copy card
            "CopyImprintedCardAndMayCastCopyEffectHandler", // "that copy costs {N} less" on the fresh card copy
            "TriggerChoiceService",    // declares the chosen modes' targets on the fresh runtime copy it just created
            "BecomeCopyOfDyingCreatureEffectHandler", // "except it has this ability" on the fresh clone-copy card (Cemetery Puca)
            "BecomeCopyOfEnteringCreatureEffectHandler", // "except it has this ability" on the fresh clone-copy card (Unstable Shapeshifter)
            "BecomeCopyOfTargetCreatureOrGraveyardCreatureCardUntilYourNextTurnEffectHandler", // decorates the fresh clone-copy card installed by PermanentCopierService
            "BecomeCopyOfCreatureCardInOpponentGraveyardEffectHandler", // name/legendary/hexproof/"this ability" on the fresh clone-copy card (Lazav, Dimir Mastermind)
            "BecomeCopyOfTargetCreatureCardInGraveyardEffectHandler", // name/legendary/activated ability on the fresh clone-copy card
            "BecomeCopyOfTargetLandEffectHandler", // re-grants "except it has this ability" on the fresh clone-copy card (Thespian's Stage)
            "EachOtherPermanentMatchingPredicateBecomesCopyOfTargetPermanentUntilEndOfTurnEffectHandler", // removes legendary from fresh clone-copy cards
            "BecomeCreatureTypeWithBasePowerToughnessEffectHandler", // replaces subtypes on a fresh runtime copy
            "BecomeAuraReanimateFromGraveyardEffectHandler", // Aura subtype + enchant filter on the fresh runtime copy (Necrotic Plague)
            "BecomeAuraManifestTopCardEffectHandler", // Aura subtype + enchant filter on the fresh runtime copy (Lightform)
            "ReturnSourceAsAuraEffectHandler", // assembles a fresh Aura runtime copy before returning it
            "ReturnSourceAuraToCreatureOrNonAuraOnDeathEffectHandler", // assembles a fresh non-Aura runtime copy
            "LicidBecomeAuraEffectHandler", // Aura face built on the fresh runtime copy (Licid cycle)
            "TokenCardFactory",        // assembles the fresh token card it just instantiated
            "PermanentControlSupport", // adds effects to a fresh token card before creating its Permanent
            "TokenCopySupport",        // assembles fresh token-copy cards for copy-effect handlers
            "GraveyardReturnSupport",
            "MeldWithNamedCreatureEffectHandler", // stamps the set code on the fresh meld-result card it just instantiated
            "TurnFaceUpCopyService", // restores copy exceptions on the fresh runtime copy installed by PermanentCopierService
            "LudevicCopySupport", // decorates the fresh clone-copy card installed by PermanentCopierService
            "RegisterDelayedBeginningOfCombatTriggerEffectHandler", // assembles a fresh runtime copy for the delayed trigger
            "RegisterDelayedEndStepTriggerEffectHandler", // assembles targeting on a fresh runtime copy for the delayed trigger
            "ExileSourceCardFromOpeningHandAndCreateTimeWalkTokenCardsEffectHandler", // assembles and freezes fresh Time Walk token cards
            "PerpetuallyBecomeOnlyCardTypeEffectHandler", // changes a fresh runtime copy
            "ReturnCardAndConjureOpponentGraveyardDuplicateEffectHandler", // decorates a newly conjured copy
            "SeekLibraryAndPerpetuallyReduceSoughtCardEffectHandler", // changes a fresh runtime copy
            "VentureIntoDungeonEffectHandler", // assembles a fresh initiative source card
            "PerpetualChangeContinuation", // applies a perpetual change to a fresh runtime copy
            "LibraryChoiceHandlerService", // marks a fresh runtime copy for end-step sacrifice before casting
            "ExileRandomCardFromEachOpponentGraveyardMayCastFreeEffectHandler", // stamps owner on a fresh runtime copy when missing
            "HandCastCardCharacteristicsService", // assembles a fresh hand-casting face and adventure copy
            "PutCardsBackToBackEffectHandler", // combines two fresh runtime copies
            "DestroyTargetArtifactsThenConjurePerpetualCopiesIntoHandEffectHandler", // decorates a conjured copy
            "SeekLibraryAndConjureDuplicatesInGraveyardEffectHandler", // stamps newly conjured copies
            "UnspecializeLukaminaEffectHandler", // restores a fresh runtime copy of the base face
            "WerewhatSupport", // assembles a fresh back face runtime copy
            "MayCastHandlerService", // evaluates suspend cost on a fresh runtime copy
            "SpellbookCardContinuation", // decorates a newly conjured spellbook card
            "ExileArtifactThenSeekArtifactAndPerpetuallyBecomeCreatureEffectHandler", // alters a fresh runtime copy
            "ExileTargetCreatureCardThenConjureSkeletonDuplicateEffectHandler", // decorates a fresh conjured duplicate
            "PutRandomCreatureFromTargetOpponentLibraryOntoBattlefieldEffectHandler", // alters a fresh runtime copy
            "ReduceCastCostForFirstMatchingSpellEachTurnEffectHandler", // assembles fresh face-down characteristics for cost evaluation
            "BecomeCopyOfSubjectEffectHandler", // retains abilities on a fresh copy
            "LayerSystemService", // assembles a fresh runtime copy for copy effects
            "Permanent", // fresh runtime copies: a token (copied permanent spell), a front face with and without its back face companion
            "CastLegality", // stamps owner on the fresh MDFC back-face copy for graveyard land play
            "ActivatedAbilityExecutionService", // records effective keywords on a fresh runtime copy of the sacrificed equipment
            "BattlefieldPlacementService", // as-enters characteristics, Mystic Reflection and token-Aura mana cost on fresh runtime copies
            "GameQueryService", // effective-characteristics and chosen-X snapshots on fresh runtime copies
            "TriggerCounts", // effective types and subtypes of an entering permanent on a fresh runtime copy
            "MutationSupport", // assembles the fresh merged card and token-status copies for mutate
            "PermanentRemovalService", // last-known-information snapshots on fresh runtime copies
            "CastingPermissionService", // assembles fresh face-down spell characteristics
            "CombatAttackService", // effective-type snapshot of a declared attacker on a fresh runtime copy
            "DamageSupport", // effective-type snapshot of a damaged permanent on a fresh runtime copy
            "DamageRecords", // effective-type snapshot of a damage source on a fresh runtime copy
            "FlipCoinOnEnterEffectHandler", // as-enters P/T and keywords on a fresh runtime copy
            "BronzeTabletAnteExchangeEffectHandler", // changes owner on a fresh runtime copy of the exiled card
            "CreateEmblemEffectHandler", // assembles and freezes the fresh emblem source card
            "EnterChoiceContinuation", // as-enters P/T form on a fresh runtime copy
            "PreEntryChoiceSupport", // effective-subtype snapshot of a devoured creature on a fresh copy
            "KillingChoiceContinuation", // effective-characteristics snapshot of a sacrificed permanent on a fresh copy
            "SpellTriggers", // chosen-X mana cost on a fresh runtime copy of the spell
            "BestowCast", // Aura characteristics of a bestowed spell on a fresh runtime copy
            "PrototypeCast", // prototype characteristics on a fresh runtime copy of the card
            "CastAnnouncer"); // target groups a cast's payments buy, and a division judged alone, on fresh runtime copies

    private static boolean isWhitelisted(JavaClass javaClass) {
        String outermost = javaClass.getName().replaceAll("\\$.*", "");
        String simpleName = outermost.substring(outermost.lastIndexOf('.') + 1);
        return WHITELISTED_CLASSES.contains(simpleName)
                || simpleName.startsWith("CreateToken")
                || simpleName.startsWith("CreateLifeTotal")
                || simpleName.startsWith("Conjure") // assembles new cards or copies
                || simpleName.startsWith("Specialize") // builds a fresh runtime copy for the chosen face
                || simpleName.startsWith("Draft") // assembles new spellbook cards
                || simpleName.startsWith("Perpetually") // replaces live cards with altered runtime copies
                || javaClass.getPackageName().contains(".cards");
    }

    @Test
    @DisplayName("Only card-assembly classes may mutate Card objects")
    void onlyCardAssemblyClassesMutateCards() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(location -> !location.contains("test-fixtures")
                        && !location.contains("testFixtures")
                        && !location.contains("/classes/java/test/"))
                // Card classes are exempt from this rule; importing their bytecode adds no coverage.
                .withImportOption(location -> !location.contains("/com/github/laxika/magicalvibes/cards/"))
                .importPackages("com.github.laxika.magicalvibes");

        noClasses()
                .that(DescribedPredicate.describe("are not whitelisted card-assembly classes",
                        javaClass -> !isWhitelisted(javaClass)))
                .should().callMethodWhere(DescribedPredicate.describe("mutate a Card",
                        (JavaMethodCall call) -> call.getTargetOwner().isAssignableTo(Card.class)
                                && MUTATOR_NAMES.matcher(call.getName()).matches()))
                .because("live Card objects are shared with AI simulation copies — store runtime state on the "
                        + "Permanent, the StackEntry, or GameData (see Card.freeze()). If your class only mutates "
                        + "Card instances it just created, add it to WHITELISTED_CLASSES with a justification")
                .check(classes);
    }
}
