package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Build-time backstop for perpetual characteristic changes: a card's perpetual colours, mana cost and supertypes are
 * kept in {@code GameData}'s perpetual stores, not on the {@link Card}, so a copy copies the printed values (CR 707.2).
 * A game reader that takes a card's colour, mana cost, mana value or supertypes straight off the {@link Card} misses
 * them; it reads them through {@code GameData.colorsOf}, {@code supertypesOf}, {@code manaCostOf},
 * {@code baseManaCostOf}, {@code manaCostStringOf}, {@code manaValueOf} and {@code spellManaValueOf}, or
 * {@code GameQueryService.getPermanentManaValue}.
 */
class PerpetualCharacteristicReadArchTest {

    private static final Set<String> GUARDED_GETTERS = Set.of(
            "getColor", "getColors", "getManaCost", "getParsedManaCost", "getManaValue",
            "getSmallestSpellManaValue", "getSupertypes");

    /**
     * Methods, as {@code SimpleClassName#method}, that may read the printed values. Each builds a copy (whose values
     * are the printed copiable ones), reads a card outside any game, is the accessor that adds the perpetual stores, or
     * is a printed fallback for a call with no game. Before adding one, make sure the card it reads can't be a card in
     * a game whose perpetual changes matter.
     */
    private static final Set<String> ALLOWED_METHODS = Set.of(
            "Card#*", // its own getters and derived values
            "GameData#*", // the perpetual-aware accessors themselves
            "Permanent#getEffectiveColor", // the printed baseline GameData.colorsOf(Permanent) adds the perpetual stores to
            "Permanent#getEffectiveColors", // the printed baseline GameData.colorsOf(Permanent) adds the perpetual stores to
            "LayerSystemService#hashCard", // fingerprints the card's own fields; the stores are hashed separately
            "CharacteristicState#<init>", // seeds the printed values; LayerSystemService.seedPerpetualCardTypes adds the stores
            "CardViewFactory#build", // the printed view; GameViewProjectionFactory overlays the perpetual values
            "GameViewProjectionFactory#withPerpetualCharacteristics", // keeps the printed primary colour when it is still one of the card's colours
            "GameQueryService#intrinsicCardColors", // printed fallback with no game
            "GameQueryService#cardHasSupertype", // printed fallback with no game
            "GameQueryService#printedPermanentManaValue", // printed fallback with no game
            "GameQueryService#hasEffectiveSupertype", // printed supertypes plus the physical card's perpetual ones, off the layered board
            "GameQueryService#getEffectiveCardColor", // legacy single-colour tie-break among the card's colours
            "PredicateEvaluationService#printedColors", // printed fallback with no game
            "PredicateEvaluationService#cardBaseManaCost", // printed fallback with no game
            "PredicateEvaluationService#cardManaCost", // printed fallback with no game
            "PredicateEvaluationService#cardManaValue", // printed fallback with no game
            "PredicateEvaluationService#cardSupertypes", // printed fallback with no game
            "PredicateEvaluationService#spellManaValue", // printed fallback with no game
            "NonbasicLandsBecomeTypeEffectHandler#apply", // printed supertypes plus the physical card's perpetual ones
            "TargetLegalityService#ownSupertypes", // a face-down spell's own values
            "TariffSupport#resolveForCreature", // keeps the printed cost string when no perpetual change applies
            "UnlessPaysEffectHandler#manaCostString", // keeps the printed cost string when no perpetual change applies
            "SpellCastingService#printedManaCostOf", // the printed cost restored after a mode cost was set on the runtime copy
            "LibraryChoiceHandlerService#castableFaces", // an Adventure or back face, which has none of the physical card's perpetual changes
            "LibraryChoiceHandlerService#canCastSearchedFace", // an Adventure face
            "LibraryChoiceHandlerService#legalModalOptions", // a back face mode
            "CardChoiceHandlerService#handlePerpetualCreatureCardChosen", // perpetual P/T, keyword and blitz writer on a runtime copy (refactors-to-do.md)
            "CounterSupport#findCounterTarget", // a log line
            "CounterlashEffectHandler#resolve", // a log line
            "VisualCueService#of", // a UI colour cue with no game at hand
            "CombatSimulator#buildCreatureInfo", // an unread simulation field
            "CloneService#applyAdditionalColors", // builds a copy (CR 707.2)
            "CloneService#applyAdditionalCopyCharacteristics", // builds a copy (CR 707.2)
            "CloneService#applyAdditionalSupertypes", // builds a copy (CR 707.2)
            "CloneService#applyRemovedSupertypes", // builds a copy (CR 707.2)
            "PermanentCopierService#applyCloneCopy", // builds a copy (CR 707.2)
            "CopySupport#createCopyCard", // builds a copy (CR 707.2)
            "CopySpellEffectHandler#createCopy", // builds a copy (CR 707.2)
            "CopyControllerCastSpellEffectHandler#createCopy", // builds a copy (CR 707.2)
            "CopyDrawnInstantOrSorceryAndMayCastCopyHandler#handle", // builds a copy (CR 707.2)
            "ExileNormalCostCopySupport#beginXValueChoice", // reads a copy's cost
            "TokenCopySupport#buildTokenCopyCard", // builds a copy (CR 707.2)
            "LudevicCopySupport#applyCopy", // builds a copy (CR 707.2)
            "BecomeCopyOfSubjectEffectHandler#applyExceptions", // builds a copy (CR 707.2)
            "BecomeCopyOfTargetCreatureUntilEndOfTurnEffectHandler#resolve", // builds a copy (CR 707.2)
            "BecomeCopyOfTargetPermanentUntilEndOfTurnEffectHandler#resolve", // builds a copy (CR 707.2)
            "EachOtherPermanentMatchingPredicateBecomesCopyOfTargetPermanentUntilEndOfTurnEffectHandler#resolve", // builds a copy (CR 707.2)
            "ExileTargetCreatureCardThenConjureSkeletonDuplicateEffectHandler#resolve", // builds a duplicate
            "TokenCreationReplacementSupport#copyKind", // a token definition
            "ApplejackFamilyGatheringEffectHandler#toyToken", // a token definition from a card outside the game
            "ConjureRandomCardFromSpellbookWithManaValueToBattlefieldEffectHandler#resolve", // a catalog card outside the game
            "ConjureRandomCreatureOfEachManaValueToBattlefieldEffectHandler#findRandomCreaturePrinting", // a catalog card outside the game
            "PlayerInputService#cards", // catalog cards outside the game
            "OutsideGameCardChoiceAiStrategy#answer", // cards outside the game
            "PlayerInputService#nonbasicCardNamesOfferedTo", // catalog cards outside the game
            "PlayerInputService#nonbasicLandCardNamesOfferedTo", // catalog cards outside the game
            "DeckValidationService#copyLimit", // deck building, outside any game
            "DeckValidationService#eligibleCommander", // deck building, outside any game
            "DraftService#generateBoosterPack", // drafting, outside any game
            "DraftService#getBasicLandCollectorNumbers", // drafting, outside any game
            "AiDraftEngine#buildDeck", // drafting, outside any game
            "AiDraftEngine#calculateBasicLands", // drafting, outside any game
            "AiDraftEngine#pickCard", // drafting, outside any game
            "AiDraftEngine#scoreCardForDraft" // drafting, outside any game
    );

    private static boolean isAllowed(JavaAccess<?> access) {
        String outermost = access.getOriginOwner().getName().replaceAll("\\$.*", "");
        String simpleName = outermost.substring(outermost.lastIndexOf('.') + 1);
        String method = access.getOrigin().getName().replaceAll("^lambda\\$(.*)\\$\\d+$", "$1");
        return ALLOWED_METHODS.contains(simpleName + "#" + method)
                || ALLOWED_METHODS.contains(simpleName + "#*");
    }

    @Test
    @DisplayName("Game code reads a card's colour, mana cost and supertypes through the perpetual-aware accessors")
    void gameCodeReadsCardCharacteristicsThroughPerpetualAccessors() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(location -> !location.contains("test-fixtures")
                        && !location.contains("testFixtures")
                        && !location.contains("/classes/java/test/"))
                .withImportOption(location -> !location.contains("/com/github/laxika/magicalvibes/cards/"))
                .importPackages("com.github.laxika.magicalvibes");

        noClasses()
                .should().accessTargetWhere(DescribedPredicate.describe(
                        "read a card's printed colour, mana cost or supertypes (a call or a method reference)",
                        (JavaAccess<?> access) -> access.getTargetOwner().isAssignableTo(Card.class)
                                && GUARDED_GETTERS.contains(access.getName())
                                && access.getTarget() instanceof AccessTarget.CodeUnitAccessTarget target
                                && target.getRawParameterTypes().isEmpty()
                                && !isAllowed(access)))
                .because("perpetual colour, mana cost and supertype changes live in GameData's perpetual stores; read "
                        + "them through GameData.colorsOf / supertypesOf / manaCostOf / baseManaCostOf / manaCostStringOf "
                        + "/ manaValueOf / spellManaValueOf or GameQueryService.getPermanentManaValue. A method that must "
                        + "read printed values (it builds a copy, or reads a card outside any game) goes in ALLOWED_METHODS "
                        + "with a justification")
                .check(classes);
    }
}
