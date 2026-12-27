package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardIdPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardTypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastAsPrepareSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromOwnersHandPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithTeamworkPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColoredManaSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByWatchedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControllerPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCouldTargetAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasAnyTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasOneTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTypeShowingOnSourceTrackerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCopyPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFirstSpellOfKindThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFromSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsLoyaltyAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsModalSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsNthSpellCastThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsSingleTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryKickedPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaSpentLessThanManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueGreaterThanControllerExperienceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueParityMatchesSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotTargetedByNamedCreatureAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPowerOrToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesChosenNameWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesColorOrManaValueWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesNameWithCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySnowManaOfItsColorSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySupertypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsAnyPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySingleCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySinglePermanentOrPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOpponentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouOrCreatureYouControlPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYourPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link StackEntryPredicate} outside targeting. */
@RequiredArgsConstructor
final class StackEntryPredicateEvaluator {

    private final GameQueryService gameQueryService;

    /** {@link PredicateEvaluationService#matchesStackEntryPredicate} on the entry as effects see it (CR 708.4). */
    boolean matches(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId,
                    GameData gameData, Permanent liveSource, Integer xValue) {
        if (predicate == null) return false;
        return switch (predicate) {
            case StackEntryControlledByEnchantedPlayerPredicate ignored ->
                    enchantedPlayerId != null && enchantedPlayerId.equals(entry.getControllerId());
            case StackEntryTypeInPredicate typeIn ->
                    typeIn.spellTypes().contains(entry.getEntryType())
                            || gameQueryService.isSpellOfKind(gameData, entry, typeIn.spellTypes());
            case StackEntryColorInPredicate colorIn -> {
                if (liveSource != null) {
                    yield gameQueryService.getEffectiveColors(gameData, liveSource).stream()
                            .anyMatch(colorIn.colors()::contains);
                }
                if (gameData != null) {
                    yield gameQueryService.getEffectiveSpellColors(gameData, entry).stream()
                            .anyMatch(colorIn.colors()::contains);
                }
                List<CardColor> colors = PredicateEvaluationService.printedColors(entry.getCard());
                if (colors == null) yield false;
                for (CardColor color : colors) {
                    if (colorIn.colors().contains(color)) yield true;
                }
                yield false;
            }
            case StackEntryIsLoyaltyAbilityPredicate ignored -> entry.isLoyaltyAbility();
            case StackEntryIsMulticoloredPredicate ignored -> gameData != null
                    ? gameQueryService.getEffectiveSpellColors(gameData, entry).size() >= 2
                    : PredicateEvaluationService.printedColors(entry.getCard()) != null
                            && PredicateEvaluationService.printedColors(entry.getCard()).size() >= 2;
            case StackEntryCardTypeInPredicate cardTypeIn -> liveSource != null
                    ? gameQueryService.getEffectiveCardTypes(gameData, liveSource).stream()
                    .anyMatch(cardTypeIn.cardTypes()::contains)
                    : cardTypeIn.cardTypes().stream().anyMatch(type -> gameQueryService.cardHasType(
                    entry.getCard(), type, gameData, entry.getControllerId()));
            case StackEntrySubtypeInPredicate subtypeIn ->
                    subtypeIn.subtypes().stream().anyMatch(subtype -> entry.getGrantedSubtypesOnEntry().contains(subtype)
                            || gameQueryService.cardHasSubtype(entry.getCard(), subtype, gameData, entry.getControllerId()));
            case StackEntrySupertypeInPredicate supertypeIn ->
                    PredicateEvaluationService.cardSupertypes(entry.isCastFaceDown() ? null : gameData, entry.getCard())
                            .stream()
                            .anyMatch(supertypeIn.supertypes()::contains);
            case StackEntryAllOfPredicate allOf -> {
                for (StackEntryPredicate nested : allOf.predicates()) {
                    if (!matches(entry, nested, enchantedPlayerId, gameData, liveSource, xValue)) yield false;
                }
                yield true;
            }
            case StackEntryAnyOfPredicate anyOf -> {
                for (StackEntryPredicate nested : anyOf.predicates()) {
                    if (matches(entry, nested, enchantedPlayerId, gameData, liveSource, xValue)) yield true;
                }
                yield false;
            }
            case StackEntryNotPredicate not ->
                    !matches(entry, not.predicate(), enchantedPlayerId, gameData, liveSource, xValue);
            case StackEntryCastFromZonePredicate castFrom -> entry.wasCastFrom(castFrom.sourceZone());
            case StackEntryCastFromOwnersHandPredicate ignored -> entry.getSourceZone() == Zone.HAND;
            case StackEntryCastWithAdventurePredicate ignored -> entry.isCastWithAdventure();
            case StackEntryCardIdPredicate cardId ->
                    entry.getCard() != null && cardId.cardId().equals(entry.getCard().getId());
            case StackEntryCastWithWarpCostPredicate ignored -> entry.isCastWithWarp();
            case StackEntryCastAsPrepareSpellPredicate ignored -> entry.isCastAsPrepareSpell();
            case StackEntryCastWithTeamworkPredicate ignored -> entry.isTeamworkCostPaid();
            case StackEntryIsCopyPredicate copyPredicate -> copyPredicate.castCopy()
                    ? entry.isCopy() && entry.isCastCopy()
                    : entry.isCopy() && !entry.isCastCopy();
            case StackEntryKickedPredicate ignored -> entry.wasKicked();
            case StackEntryControllerPoisonCountersAtLeastPredicate poisoned -> gameData != null
                    && gameData.playerPoisonCounters.getOrDefault(entry.getControllerId(), 0)
                    >= poisoned.minimumPoisonCounters();
            case StackEntryIsModalSpellPredicate ignored -> entry.getModalModeCount() != null;
            case StackEntryTruePredicate ignored -> true;
            case StackEntryIsSingleTargetPredicate ignored -> false;
            case StackEntryHasAnyTargetPredicate ignored -> false;
            case StackEntryHasTargetPredicate ignored -> false;
            case StackEntryHasXInManaCostPredicate ignored ->
                    !entry.isCastFaceDown()
                            && PredicateEvaluationService.cardManaCost(gameData, entry.getCard()) != null
                            && PredicateEvaluationService.cardManaCost(gameData, entry.getCard()).hasX();
            case StackEntryIsFirstSpellOfKindThisTurnPredicate ignored -> false;
            case StackEntryIsNthSpellCastThisTurnPredicate ignored -> false;
            case StackEntryManaValuePredicate manaValue ->
                    spellManaValue(gameData, entry) == manaValue.manaValue();
            case StackEntryMaxManaValuePredicate maxManaValue ->
                    spellManaValue(gameData, entry) <= maxManaValue.maxManaValue();
            case StackEntryManaSpentLessThanManaValuePredicate ignored ->
                    entry.getManaSpentToCast() < spellManaValue(gameData, entry);
            case StackEntryManaValueEqualsXPredicate ignored ->
                    xValue != null && spellManaValue(gameData, entry) == xValue;
            // Targeting-only predicates: evaluated by TargetLegalityService, never in this context.
            case StackEntryColoredManaSpentPredicate ignored -> false;
            case StackEntrySnowManaOfItsColorSpentPredicate ignored -> false;
            case StackEntryManaValueEqualsSourceChosenNumberPredicate ignored -> false;
            case StackEntryManaValueEqualsSourceCountersPredicate ignored -> false;
            case StackEntryManaValueGreaterThanControllerExperienceCountersPredicate ignored -> false;
            case StackEntryManaValueEqualsSourcePowerPredicate ignored -> false;
            case StackEntryManaValueAtMostSourcePowerPredicate ignored -> false;
            case StackEntryManaValuePowerOrToughnessEqualsPredicate ignored -> false;
            case StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate ignored -> false;
            case StackEntryPowerOrToughnessAtMostPredicate ignored -> false;
            case StackEntryManaValueParityMatchesSourceChosenParityPredicate ignored -> false;
            case StackEntryManaValueAtMostAmountPredicate ignored -> false;
            case StackEntryManaValueAtMostControlledCountPredicate ignored -> false;
            case StackEntryManaValueAtMostControllerGraveyardCountPredicate ignored -> false;
            case StackEntrySharesColorOrManaValueWithImprintedCardPredicate ignored -> false;
            case StackEntryControlledByChosenPlayerPredicate ignored -> false;
            case StackEntryControlledByPredicate ignored -> false;
            case StackEntryNotTargetedByNamedCreatureAbilityPredicate ignored -> false;
            case StackEntryTargetsYourPermanentPredicate ignored -> false;
            case StackEntryTargetsSourcePredicate ignored -> false;
            case StackEntryIsFromSourcePermanentPredicate ignored -> false;
            case StackEntryTargetsYouOrCreatureYouControlPredicate ignored -> false;
            case StackEntryTargetsYouPredicate ignored -> false;
            case StackEntryTargetsAnyPlayerPredicate ignored -> false;
            case StackEntryTargetsOpponentPredicate ignored -> false;
            case StackEntryTargetsOnlySinglePermanentOrPlayerPredicate ignored -> false;
            case StackEntryTargetsOnlySingleCreaturePredicate ignored -> false;
            case StackEntryTargetsPermanentPredicate ignored -> false;
            case StackEntryHasOneTargetPredicate ignored -> false;
            case StackEntryCouldTargetAnotherPermanentPredicate ignored -> false;
            case StackEntrySharesChosenNameWithSourcePredicate ignored -> false;
            case StackEntryIsCardExiledWithSourcePredicate ignored -> false;
            case StackEntryControlledByWatchedPlayerPredicate ignored -> false;
            case StackEntryIsCardEnchantedBySourcePredicate ignored -> false;
            case StackEntryHasTypeShowingOnSourceTrackerPredicate ignored -> false;
            case StackEntrySharesNameWithCardExiledWithSourcePredicate ignored -> false;
            case StackEntrySourceIsColorlessPredicate ignored -> false;
            case StackEntrySourceHasSupertypePredicate ignored -> false;
            case StackEntrySourceIsCommanderPredicate ignored -> false;
        };
    }

    /** {@link GameData#spellManaValueOf(StackEntry)}, or with no game the spell's printed mana value. */
    private static int spellManaValue(GameData gameData, StackEntry entry) {
        if (gameData != null) {
            return gameData.spellManaValueOf(entry);
        }
        if (entry.isCastFaceDown() || entry.getCard() == null) {
            return 0;
        }
        Card card = (entry.isCastWithAdventure() || entry.isCastWithOmen()) && entry.getCard().getBackFaceCard() != null
                ? entry.getCard().getBackFaceCard() : entry.getCard();
        ManaCost cost = card.getParsedManaCost();
        return card.getManaValue() + entry.getXValue() * (cost == null ? 0 : cost.getXSymbolCount());
    }
}
