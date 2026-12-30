package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CombatDamageResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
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
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;

/**
 * Judges each {@link StackEntryPredicate}, for targets, triggers, conditions and static abilities alike. The spell or
 * ability judged is the entry as effects see it: one cast face down has only its face-down characteristics (CR 708.4).
 */
@RequiredArgsConstructor
final class StackEntryPredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    /** The arguments of {@link PredicateEvaluationService#matchesStackEntryPredicate}, {@code entry} as effects see it. */
    boolean matches(GameData gameData, StackEntry entry, StackEntryPredicate predicate, UUID controllerId,
                    Permanent source, Integer xValue, String gainLink) {
        return switch (predicate) {
            case StackEntryTruePredicate ignored -> true;
            case StackEntryAllOfPredicate allOf -> {
                for (StackEntryPredicate nested : allOf.predicates()) {
                    if (!matches(gameData, entry, nested, controllerId, source, xValue, gainLink)) yield false;
                }
                yield true;
            }
            case StackEntryAnyOfPredicate anyOf -> {
                for (StackEntryPredicate nested : anyOf.predicates()) {
                    if (matches(gameData, entry, nested, controllerId, source, xValue, gainLink)) yield true;
                }
                yield false;
            }
            case StackEntryNotPredicate not ->
                    !matches(gameData, entry, not.predicate(), controllerId, source, xValue, gainLink);
            // Combat damage put on the stack is not an ability, so it never matches an ability type.
            case StackEntryTypeInPredicate typeIn -> typeIn.spellTypes().contains(entry.getEntryType())
                    ? !isCombatDamage(entry)
                    : gameQueryService.isSpellOfKind(gameData, entry, typeIn.spellTypes());
            case StackEntryColorInPredicate colorIn -> colors(gameData, entry).stream()
                    .anyMatch(colorIn.colors()::contains);
            case StackEntryIsMulticoloredPredicate ignored -> colors(gameData, entry).size() >= 2;
            case StackEntryCardTypeInPredicate cardTypeIn -> {
                Permanent abilitySource = abilitySource(gameData, entry);
                yield abilitySource != null
                        ? gameQueryService.getEffectiveCardTypes(gameData, abilitySource).stream()
                                .anyMatch(cardTypeIn.cardTypes()::contains)
                        : cardTypeIn.cardTypes().stream().anyMatch(type -> gameQueryService.cardHasType(
                                entry.getCard(), type, gameData, entry.getControllerId()));
            }
            // A subtype the spell gained on the stack (Wickerwing Effigy's "it becomes a black Bird") counts too.
            case StackEntrySubtypeInPredicate subtypeIn -> {
                Permanent abilitySource = abilitySource(gameData, entry);
                yield subtypeIn.subtypes().stream().anyMatch(subtype -> abilitySource != null
                        ? gameQueryService.hasEffectiveSubtype(gameData, abilitySource, subtype)
                        : entry.getGrantedSubtypesOnEntry().contains(subtype) || gameQueryService.cardHasSubtype(
                                entry.getCard(), subtype, gameData, entry.getControllerId()));
            }
            case StackEntrySupertypeInPredicate supertypeIn -> ownSupertypes(gameData, entry).stream()
                    .anyMatch(supertypeIn.supertypes()::contains);
            case StackEntryHasXInManaCostPredicate ignored -> {
                ManaCost cost = entry.isCastFaceDown() ? null : gameData.combinedManaCostOf(entry.getCard());
                yield cost != null && cost.hasX();
            }
            case StackEntryIsLoyaltyAbilityPredicate ignored -> entry.isLoyaltyAbility();
            case StackEntryIsModalSpellPredicate ignored -> entry.getModalModeCount() != null;
            case StackEntryIsCopyPredicate copy -> entry.isCopy() && entry.isCastCopy() == copy.castCopy();
            case StackEntryCardIdPredicate cardId ->
                    entry.getCard() != null && cardId.cardId().equals(entry.getCard().getId());

            case StackEntrySourceIsColorlessPredicate ignored ->
                    entry.getSourcePlanarObject() != null
                            || entry.getCard() != null && colors(gameData, entry).isEmpty();
            case StackEntrySourceHasSupertypePredicate sourceSupertype -> {
                Permanent abilitySource = abilitySource(gameData, entry);
                yield abilitySource != null
                        ? gameQueryService.hasEffectiveSupertype(gameData, abilitySource, sourceSupertype.supertype())
                        : entry.getCard() != null
                                && ownSupertypes(gameData, entry).contains(sourceSupertype.supertype());
            }
            case StackEntrySourceIsCommanderPredicate ignored -> {
                Permanent abilitySource = abilitySource(gameData, entry);
                if (abilitySource == null && entry.getSourcePermanentId() == null) {
                    yield entry.getCard() != null && gameData.isCommander(entry.getCard().getId());
                }
                yield abilitySource != null && gameData.isCommander(abilitySource);
            }

            case StackEntryCastFromZonePredicate castFrom -> entry.wasCastFrom(castFrom.sourceZone());
            case StackEntryCastFromOwnersHandPredicate ignored -> entry.getSourceZone() == Zone.HAND;
            case StackEntryCastWithAdventurePredicate ignored -> entry.isCastWithAdventure();
            case StackEntryCastWithWarpCostPredicate ignored -> entry.isCastWithWarp();
            case StackEntryCastAsPrepareSpellPredicate ignored -> entry.isCastAsPrepareSpell();
            case StackEntryCastWithTeamworkPredicate ignored -> entry.isTeamworkCostPaid();
            case StackEntryKickedPredicate ignored -> entry.wasKicked();
            case StackEntryManaSpentLessThanManaValuePredicate ignored ->
                    entry.getManaSpentToCast() < gameData.spellManaValueOf(entry);
            case StackEntryColoredManaSpentPredicate ignored ->
                    !gameData.getSpellCastColorsSpent(entry.getCard().getId()).isEmpty();
            case StackEntrySnowManaOfItsColorSpentPredicate ignored -> colors(gameData, entry).stream()
                    .map(color -> ManaColor.valueOf(color.name()))
                    .anyMatch(color -> gameData.getSpellCastSnowManaSpentByColor(entry.getCard().getId(), color) > 0);
            case StackEntryIsNthSpellCastThisTurnPredicate nthSpell ->
                    gameData.getSpellCastOrdinalThisTurn(entry.getTargetableId()) == nthSpell.spellNumber();
            case StackEntryIsFirstSpellOfKindThisTurnPredicate firstOfKind ->
                    isFirstSpellOfKindThisTurn(gameData, entry, firstOfKind, source);

            case StackEntryManaValuePredicate manaValue ->
                    gameData.spellManaValueOf(entry) == manaValue.manaValue();
            case StackEntryMaxManaValuePredicate maxManaValue ->
                    gameData.spellManaValueOf(entry) <= maxManaValue.maxManaValue();
            // While X is unknown (targets are enumerated before X is chosen) any spell may have mana value X.
            case StackEntryManaValueEqualsXPredicate ignored ->
                    xValue == null || gameData.spellManaValueOf(entry) == xValue;
            case StackEntryManaValueEqualsSourceCountersPredicate equalsCounters -> source != null
                    && gameData.spellManaValueOf(entry) == source.getCounterCount(equalsCounters.counterType());
            case StackEntryManaValueEqualsSourceChosenNumberPredicate ignored -> {
                Integer chosenNumber = chosenNumber(source, gainLink);
                yield chosenNumber != null && gameData.spellManaValueOf(entry) == chosenNumber;
            }
            case StackEntryManaValueParityMatchesSourceChosenParityPredicate ignored -> {
                ManaValueParity parity = source == null ? null : source.choicesFor(gainLink).manaValueParity();
                yield parity != null && parity.matches(gameData.spellManaValueOf(entry));
            }
            case StackEntryManaValueEqualsSourcePowerPredicate ignored -> source != null
                    && gameData.spellManaValueOf(entry) == predicates.sourcePower(gameData, source);
            case StackEntryManaValueAtMostSourcePowerPredicate ignored -> source != null
                    && gameData.spellManaValueOf(entry) <= predicates.sourcePower(gameData, source);
            case StackEntryManaValueGreaterThanControllerExperienceCountersPredicate ignored -> controllerId != null
                    && gameData.spellManaValueOf(entry)
                    > gameData.playerExperienceCounters.getOrDefault(controllerId, 0);
            case StackEntryManaValueAtMostAmountPredicate atMost -> gameData.spellManaValueOf(entry)
                    <= amountEvaluationService.evaluate(gameData, atMost.amount(),
                            AmountContext.forEstimation(controllerId));
            case StackEntryManaValueAtMostControlledCountPredicate atMost -> gameData.spellManaValueOf(entry)
                    <= countControlledMatching(gameData, controllerId, atMost.countFilter());
            case StackEntryManaValueAtMostControllerGraveyardCountPredicate ignored ->
                    entry.getControllerId() != null && gameData.spellManaValueOf(entry)
                            <= countCardsInGraveyard(gameData, entry.getControllerId());
            case StackEntryManaValuePowerOrToughnessEqualsPredicate fixed ->
                    hasManaValuePowerOrToughness(gameData, entry, fixed.number());
            case StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate ignored -> {
                Integer chosenNumber = chosenNumber(source, gainLink);
                yield chosenNumber != null && hasManaValuePowerOrToughness(gameData, entry, chosenNumber);
            }
            case StackEntryPowerOrToughnessAtMostPredicate atMost -> {
                Integer power = power(gameData, entry);
                Integer toughness = toughness(gameData, entry);
                yield power != null && power <= atMost.maxValue()
                        || toughness != null && toughness <= atMost.maxValue();
            }

            case StackEntryControlledByPredicate ignored -> entry.getControllerId().equals(controllerId);
            case StackEntryControlledByChosenPlayerPredicate ignored -> {
                UUID chosenPlayerId = source == null ? null : source.choicesFor(gainLink).player();
                yield chosenPlayerId != null && chosenPlayerId.equals(entry.getControllerId());
            }
            case StackEntryControlledByEnchantedPlayerPredicate ignored ->
                    source != null && source.getAttachedTo() != null
                            && source.getAttachedTo().equals(entry.getControllerId());
            case StackEntryControllerPoisonCountersAtLeastPredicate poisoned ->
                    gameData.playerPoisonCounters.getOrDefault(entry.getControllerId(), 0)
                            >= poisoned.minimumPoisonCounters();

            case StackEntrySharesChosenNameWithSourcePredicate ignored -> source != null && entry.getCard() != null
                    && entry.getCard().hasName(source.choicesFor(gainLink).name());
            case StackEntrySharesNameWithCardExiledWithSourcePredicate ignored -> source != null
                    && gameData.getCardsExiledWith(source.getId(), source.getCard()).stream()
                            .anyMatch(card -> CardNames.share(card, entry.getCard()));
            case StackEntryIsCardExiledWithSourcePredicate ignored -> source != null
                    && gameData.getCardsExiledWith(source.getId(), source.getCard()).stream()
                            .anyMatch(card -> card.getId().equals(entry.getCard().getId()));
            case StackEntryIsCardEnchantedBySourcePredicate ignored ->
                    source != null && source.getAttachedTo() != null && entry.getCard() != null
                            && source.getAttachedTo().equals(entry.getCard().getId());
            case StackEntryHasTypeShowingOnSourceTrackerPredicate showing ->
                    hasTypeShowingOnTracker(gameData, entry, showing, source);
            case StackEntrySharesColorOrManaValueWithImprintedCardPredicate ignored ->
                    sharesColorOrManaValueWithImprintedCard(gameData, entry, source);
            case StackEntryIsFromSourcePermanentPredicate ignored ->
                    source != null && source.getId().equals(entry.getSourcePermanentId());

            case StackEntryIsSingleTargetPredicate ignored -> entry.isSingleTarget();
            case StackEntryHasOneTargetPredicate ignored -> hasOneTarget(entry);
            case StackEntryHasAnyTargetPredicate ignored -> entry.hasAnyTarget();
            // Any spell or ability: one without targets may be targeted too (Spellskite), its resolution handles that.
            case StackEntryHasTargetPredicate ignored -> true;
            case StackEntryTargetsSourcePredicate ignored ->
                    source != null && targets(entry, source.getId()::equals);
            case StackEntryTargetsYouPredicate ignored -> targets(entry, targetId -> targetId.equals(controllerId));
            case StackEntryTargetsAnyPlayerPredicate ignored -> targets(entry, gameData.orderedPlayerIds::contains);
            case StackEntryTargetsOpponentPredicate ignored -> targets(entry,
                    targetId -> !targetId.equals(controllerId) && gameData.orderedPlayerIds.contains(targetId));
            case StackEntryTargetsYourPermanentPredicate ignored -> targets(entry,
                    targetId -> isControlledBy(gameData, targetId, controllerId));
            case StackEntryTargetsYouOrCreatureYouControlPredicate ignored -> targets(entry,
                    targetId -> targetId.equals(controllerId)
                            || isControlledBy(gameData, targetId, controllerId)
                            && gameQueryService.isCreature(gameData,
                                    gameQueryService.findPermanentById(gameData, targetId)));
            case StackEntryTargetsPermanentPredicate targetsPermanent -> targetsMatchingPermanent(gameData, entry,
                    targetsPermanent.filter(), controllerId, source, gainLink);
            case StackEntryTargetsOnlySingleCreaturePredicate ignored -> {
                UUID targetId = onlyTarget(entry);
                Permanent target = targetId == null ? null : gameQueryService.findPermanentById(gameData, targetId);
                yield target != null && gameQueryService.isCreature(gameData, target);
            }
            case StackEntryTargetsOnlySinglePermanentOrPlayerPredicate ignored -> {
                UUID targetId = onlyTarget(entry);
                yield targetId != null && (gameData.playerIds.contains(targetId)
                        || gameQueryService.findPermanentById(gameData, targetId) != null);
            }
            case StackEntryNotTargetedByNamedCreatureAbilityPredicate notTargeted ->
                    source != null && entry.getCard() != null
                            && !isTargetedByNamedCreatureAbility(gameData, entry, notTargeted.creatureName(), source);

            // Judged by the spell-cast trigger collector, which knows the registration's watched player and enumerates
            // the spell's legal targets.
            case StackEntryControlledByWatchedPlayerPredicate ignored -> false;
            case StackEntryCouldTargetAnotherPermanentPredicate ignored -> false;
        };
    }

    private static boolean isCombatDamage(StackEntry entry) {
        return entry.getEffectsToResolve().stream().anyMatch(CombatDamageResolutionEffect.class::isInstance);
    }

    /**
     * The permanent the ability {@code entry} came from, as it is or as it last existed on the battlefield (CR 113.7a),
     * whose characteristics an ability's "from an artifact source" and "of a Chandra planeswalker" ask about;
     * {@code null} for a spell and for an ability of a card in another zone, which are judged by their card.
     */
    private Permanent abilitySource(GameData gameData, StackEntry entry) {
        if (!entry.getEntryType().isAbility()) {
            return null;
        }
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source != null ? source : entry.getSourcePermanentSnapshot();
    }

    /** The colors of a spell, or of an ability's source. */
    private Set<CardColor> colors(GameData gameData, StackEntry entry) {
        Permanent abilitySource = abilitySource(gameData, entry);
        return abilitySource != null ? gameQueryService.getEffectiveColors(gameData, abilitySource)
                : gameQueryService.getEffectiveSpellColors(gameData, entry);
    }

    /** The supertypes of the entry's card; a spell cast face down keeps only its face-down characteristics. */
    private static Set<CardSupertype> ownSupertypes(GameData gameData, StackEntry entry) {
        return entry.isCastFaceDown() ? entry.getCard().getSupertypes() : gameData.supertypesOf(entry.getCard());
    }

    private static Integer chosenNumber(Permanent source, String gainLink) {
        return source == null ? null : source.choicesFor(gainLink).number();
    }

    /**
     * Power of a spell on the stack: the base power an effect set there ("it ... has base power and toughness 1/1",
     * Wickerwing Effigy's cast trigger), which overrides a characteristic-defining one (CR 613.4a, 613.4b), or else
     * the card's, a characteristic-defining power (CR 604.3) judged for the spell's controller.
     */
    private Integer power(GameData gameData, StackEntry entry) {
        return entry.getBasePowerOverrideOnEntry() != null ? entry.getBasePowerOverrideOnEntry()
                : gameQueryService.getCardPowerAsSpell(gameData, entry.getCard(), entry.getControllerId());
    }

    /** Toughness of a spell on the stack, read like {@link #power}. */
    private Integer toughness(GameData gameData, StackEntry entry) {
        return entry.getBaseToughnessOverrideOnEntry() != null ? entry.getBaseToughnessOverrideOnEntry()
                : gameQueryService.getCardToughnessAsSpell(gameData, entry.getCard(), entry.getControllerId());
    }

    private boolean hasManaValuePowerOrToughness(GameData gameData, StackEntry entry, int number) {
        if (gameData.spellManaValueOf(entry) == number) {
            return true;
        }
        Integer power = power(gameData, entry);
        Integer toughness = toughness(gameData, entry);
        return power != null && power == number || toughness != null && toughness == number;
    }

    private boolean isFirstSpellOfKindThisTurn(GameData gameData, StackEntry entry,
                                               StackEntryIsFirstSpellOfKindThisTurnPredicate firstOfKind,
                                               Permanent source) {
        UUID casterId = entry.getControllerId();
        if (entry.isUncastCopy() || casterId == null) {
            return false;
        }
        UUID sourceCardId = source == null ? null : source.getOriginalCard().getId();
        List<SpellEvent.Cast> castsThisTurn = gameData.getCastsThisTurn(casterId);
        return firstOfKind.kinds().stream().anyMatch(kind ->
                predicates.matchesCardPredicate(entry.getCard(), kind, sourceCardId, gameData, casterId)
                        && castsThisTurn.stream()
                                .filter(cast -> predicates.matchesCast(cast, kind, sourceCardId, gameData))
                                .count() == 1);
    }

    private int countControlledMatching(GameData gameData, UUID controllerId, PermanentPredicate filter) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(controllerId);
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (predicates.matchesPermanentPredicate(permanent, filter, context)) {
                count++;
            }
        }
        return count;
    }

    private static int countCardsInGraveyard(GameData gameData, UUID playerId) {
        return (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.isToken())
                .count();
    }

    private boolean hasTypeShowingOnTracker(GameData gameData, StackEntry entry,
                                            StackEntryHasTypeShowingOnSourceTrackerPredicate showing,
                                            Permanent source) {
        if (source == null || entry.getCard() == null) {
            return false;
        }
        // A tracker list kept for another object (the permanent was a copy of a different Bucket List) is empty.
        Set<CardType> covered = source.getCard().getId().equals(source.getTrackedSpellCardTypesSourceCardId())
                ? source.getTrackedSpellCardTypes() : Set.of();
        return showing.trackedTypes().stream()
                .anyMatch(type -> !covered.contains(type) && gameQueryService.cardHasType(
                        entry.getCard(), type, gameData, entry.getControllerId()));
    }

    private boolean sharesColorOrManaValueWithImprintedCard(GameData gameData, StackEntry entry, Permanent source) {
        Card imprinted = source == null ? null : gameData.getImprintedCard(source.getCard());
        if (imprinted == null || gameData.findExiledCard(imprinted.getId()) == null) {
            return false;
        }
        return gameData.spellManaValueOf(entry) == gameData.manaValueOf(imprinted)
                || gameQueryService.getEffectiveCardColors(gameData, imprinted).stream()
                        .anyMatch(colors(gameData, entry)::contains);
    }

    private boolean isControlledBy(GameData gameData, UUID permanentId, UUID playerId) {
        return playerId != null && playerId.equals(gameQueryService.findPermanentController(gameData, permanentId));
    }

    /** Whether one of the targets {@code entry} still has matches {@code target}. */
    private static boolean targets(StackEntry entry, Predicate<UUID> target) {
        if (entry.getTargetId() != null && target.test(entry.getTargetId())) {
            return true;
        }
        for (UUID targetId : entry.getTargetIds()) {
            if (target.test(targetId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether {@code entry} targets a permanent matching {@code filter}, judged from {@code controllerId} and the
     * ability's {@code source} ("other permanents you control": not the source itself).
     */
    private boolean targetsMatchingPermanent(GameData gameData, StackEntry entry, PermanentPredicate filter,
                                             UUID controllerId, Permanent source, String gainLink) {
        if (!entry.hasAnyTarget()) {
            return false;
        }
        FilterContext base = FilterContext.of(gameData).withSourceControllerId(controllerId).withGainLink(gainLink);
        FilterContext context = source == null ? base : base.withSourcePermanentId(source.getId())
                .withSourceCardId(source.getOriginalCard().getId());
        return targets(entry, targetId -> {
            Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
            return permanent != null && predicates.matchesPermanentPredicate(permanent, filter, context);
        });
    }

    /**
     * The one permanent, player or spell {@code entry} targets, however often it was chosen; {@code null} for none, for
     * several and when it targets a card.
     */
    private static UUID onlyTarget(StackEntry entry) {
        if (!entry.getTargetCardIds().isEmpty()) {
            return null;
        }
        List<UUID> targetIds = new ArrayList<>(entry.getDeclaredTargetIds());
        if (entry.getTargetId() != null) {
            targetIds.add(entry.getTargetId());
        }
        return targetIds.stream().distinct().count() == 1 ? targetIds.getFirst() : null;
    }

    /**
     * Whether {@code entry} has a single target: one target, chosen once (a permanent, a player, a spell or a card
     * outside the battlefield).
     */
    private static boolean hasOneTarget(StackEntry entry) {
        if (entry.isNonTargeting()) {
            return false;
        }
        if (entry.getTargetId() != null) {
            return entry.getDeclaredTargetIds().isEmpty() && entry.getTargetCardIds().size() <= 1
                    && (entry.getTargetCardIds().isEmpty()
                    || entry.getTargetCardIds().getFirst().equals(entry.getTargetId()));
        }
        return entry.getDeclaredTargetIds().size() + entry.getTargetCardIds().size() == 1;
    }

    /** Whether another creature named {@code creatureName} than {@code source} has an ability targeting {@code entry}. */
    private static boolean isTargetedByNamedCreatureAbility(GameData gameData, StackEntry entry, String creatureName,
                                                            Permanent source) {
        UUID entryId = entry.getTargetableId();
        for (StackEntry ability : gameData.stack) {
            if (ability.getEntryType().isAbility() && ability.getCard() != null
                    && ability.getCard().hasType(CardType.CREATURE) && ability.getCard().hasName(creatureName)
                    && !source.getId().equals(ability.getSourcePermanentId())
                    && (entryId.equals(ability.getTargetId())
                    || ability.getDeclaredTargetIds().contains(entryId))) {
                return true;
            }
        }
        return false;
    }
}
