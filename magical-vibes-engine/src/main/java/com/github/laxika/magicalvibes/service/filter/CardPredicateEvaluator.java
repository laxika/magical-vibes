package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CascadeEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorCountEqualsAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardControllerDoesNotOwnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareColorWithSourceControlledCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareLandTypeWithControlledLandPredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareNameWithControlledRoomPredicate;
import com.github.laxika.magicalvibes.model.filter.CardGenericManaCostAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAllCardNamesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAwakenPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCardTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCascadePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasColorManaSymbolPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasDisturbPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasEmbalmOrEternalizePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyNColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasFlashbackPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasForetellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasHybridManaPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasKickerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasManaAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNameChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNonManaActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSuspendPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasUnearthPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardInStartingDeckPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraEnchantCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSuspendedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsTriggeringCardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledTappedCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostPermanentCardsInControllerGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsSourceIntensityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueGreaterThanControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueGreaterThanSourceManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourceLoyaltyPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMilledThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNameInControllerGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardOwnedByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoExileFromGraveyardThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardFromBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardFromLibraryThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardFromNonBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoHandThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithLibraryCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithAPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithLegendaryControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithSpellCastThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSurveilledThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardThisWayPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessLessThanSourceToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PhyrexianManaPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.room.RoomNameSupport;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;

/** Judges each {@link CardPredicate}. */
@RequiredArgsConstructor
final class CardPredicateEvaluator {

    private static final Pattern AWAKEN_ABILITY_PATTERN = Pattern.compile("(?m)^Awaken\\s+\\d+\\s*\\u2014");

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;
    private final ConditionEvaluationService conditionEvaluationService;

    boolean matches(Card card, CardPredicate predicate, UUID sourceCardId, GameData gameData, UUID cardOwnerId,
                    UUID sourcePermanentId, Integer sourcePowerAtTrigger, Integer xValue,
                    Permanent sourcePermanentSnapshot, String gainLink) {
        if (predicate == null) return true;

        return switch (predicate) {
            case CardTypePredicate p ->
                    gameQueryService.cardHasType(card, p.cardType(), gameData, cardOwnerId);
            case CardSubtypePredicate p ->
                    gameQueryService.cardHasSubtype(card, p.subtype(), gameData, cardOwnerId);
            case CardHasCounterInExilePredicate p ->
                    gameData != null && gameData.exiledCardHasCounter(card.getId(), p.kind());
            case CardIsSuspendedPredicate ignored -> gameData != null && gameData.isSuspended(card.getId());
            case CardHasChosenSpellColorPredicate ignored ->
                    gameData != null && gameData.chosenSpellColor != null
                            && gameQueryService.getEffectiveCardColors(gameData, card).contains(gameData.chosenSpellColor);
            case CardHasCardTypeChosenThisResolutionPredicate ignored -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                CardType chosen = resolving == null ? null : resolving.getChosenCardType();
                yield chosen != null && gameQueryService.cardHasType(card, chosen, gameData, cardOwnerId);
            }
            case CardHasTypeChosenThisResolutionPredicate ignored -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                List<CardSubtype> chosen = resolving == null ? List.of()
                        : PredicateEvaluationService.typesChosenThisResolution(resolving);
                // cardHasSubtype counts changeling, and a Conspiracy-style type override over it (CR 613.3).
                yield chosen.stream().anyMatch(type -> gameQueryService.cardHasSubtype(card, type, gameData, cardOwnerId));
            }
            case CardHasSourceChosenSubtypePredicate p ->
                    hasSourceChosenSubtype(gameData, card, cardOwnerId, sourceCardId, sourcePermanentId,
                            sourcePermanentSnapshot, gainLink, p);
            case CardSharesCreatureTypeWithSourcePredicate ignored ->
                    sharesCreatureTypeWithSource(gameData, card, cardOwnerId, sourceCardId, sourcePermanentId,
                            sourcePermanentSnapshot);
            case CardSharesColorWithControlledPermanentPredicate ignored -> {
                if (gameData == null || cardOwnerId == null) {
                    yield false;
                }
                Set<CardColor> cardColors = gameQueryService.getEffectiveCardColors(gameData, card);
                List<Permanent> battlefield = gameData.playerBattlefields.get(cardOwnerId);
                yield battlefield != null && battlefield.stream()
                        .map(permanent -> gameQueryService.getEffectiveColors(gameData, permanent))
                        .anyMatch(permanentColors -> permanentColors.stream()
                                .anyMatch(cardColors::contains));
            }
            case CardHasSourceChosenCardTypePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                CardType chosenType = source == null ? null : source.choicesFor(gainLink).cardType();
                yield chosenType != null
                        && gameQueryService.cardHasType(card, chosenType, gameData, cardOwnerId);
            }
            case CardHasNameChosenThisResolutionPredicate named -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                if (resolving == null) {
                    yield false;
                }
                if (named.chosenByItsOwner()) {
                    UUID ownerId = cardOwnerId != null ? cardOwnerId : card.getOwnerId();
                    yield ownerId != null && resolving.getResolutionResults().outcome(StepKind.NAME).choices().stream()
                            .anyMatch(choice -> ownerId.equals(choice.chooserId()) && card.hasName(choice.option()));
                }
                String chosen = resolving.getChosenCardName();
                yield chosen != null && card.hasName(chosen);
            }
            case CardHasSourceChosenNamePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = sourcePermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
                if (source == null) {
                    source = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                if (source == null) {
                    source = sourcePermanentSnapshot;
                }
                String chosenName = source == null ? null : source.choicesFor(gainLink).name();
                yield chosenName != null && card.hasName(chosenName);
            }
            case CardSharesNameWithCardExiledWithSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
                yield source != null && gameData.getCardsExiledWith(source.getId(), source.getCard()).stream()
                        .anyMatch(exiled -> CardNames.share(card, exiled));
            }
            case CardHasSourceChosenColorPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                Set<CardColor> chosenColors = source == null ? Set.of() : source.choicesFor(gainLink).colors();
                // Any of the colors the source chose ("at least one of the chosen colors"), against the card's colors
                // as effects leave them, as CardColorPredicate reads them.
                yield !chosenColors.isEmpty() && gameQueryService.getEffectiveCardColors(gameData, card).stream()
                        .anyMatch(chosenColors::contains);
            }
            case CardKeywordPredicate p -> hasKeyword(gameData, card, cardOwnerId, p);
            case CardHasAwakenPredicate ignored ->
                    card.getCardText() != null && AWAKEN_ABILITY_PATTERN.matcher(card.getCardText()).find();
            case CardHasCascadePredicate ignored ->
                    card.getTriggerEffects(Triggers.youCastThisSpell()).stream().anyMatch(CascadeEffect.class::isInstance)
                            || gameData != null && cardOwnerId != null
                            && hasDelayedCascadeFor(gameData, card, cardOwnerId);
            case CardIsCommanderPredicate ignored ->
                    gameData != null && gameData.isCommander(card.getId());
            case CardIsSelfPredicate ignored ->
                    sourceCardId != null && card.getId().equals(sourceCardId);
            case CardColorPredicate p ->
                    cardColors(gameData, card).contains(p.color());
            case CardHasColorManaSymbolPredicate p -> {
                ManaCost manaCost = PredicateEvaluationService.cardManaCost(gameData, card);
                yield manaCost != null && manaCost.countColorSymbols(p.color()) > 0;
            }
            case CardHasHybridManaPredicate ignored -> {
                ManaCost manaCost = PredicateEvaluationService.cardManaCost(gameData, card);
                yield manaCost != null && manaCost.hasAnyHybridMana();
            }
            case CardDoesNotShareColorWithSourceControlledCreaturePredicate ignored ->
                    sharesNoColorWithSourceControllersCreatures(gameData, card, sourceCardId);
            case CardHasExactlyTwoColorsPredicate ignored ->
                    cardColors(gameData, card).size() == 2;
            case CardIdSetPredicate p -> p.cardIds().contains(card.getId())
                    && (p.graveyardVersions().isEmpty() || (gameData != null
                    && p.graveyardVersions().getOrDefault(card.getId(), -1L)
                    == gameData.graveyardEntryVersion(card.getId())));
            case CardHasExactlyNColorsPredicate p ->
                    cardColors(gameData, card).size() == p.colorCount();
            case CardInStartingDeckPredicate ignored -> gameData != null
                    && gameData.startingDeckCardIds.values().stream().anyMatch(ids -> ids.contains(card.getId()));
            case CardIsMulticoloredPredicate ignored ->
                    cardColors(gameData, card).size() >= 2;
            case CardIsColorlessPredicate ignored ->
                    cardColors(gameData, card).isEmpty();
            case CardIsDoubleFacedPredicate ignored ->
                    card.getBackFaceCard() != null
                            && (card.isModalDoubleFaced()
                            || card.hasType(CardType.BATTLE)
                            || card.getKeywords().contains(Keyword.TRANSFORM)
                            || card.getKeywords().contains(Keyword.DISTURB)
                            || card.getActivatedAbilities(Zone.BATTLEFIELD).stream().flatMap(ability -> ability.getEffects().stream())
                                    .anyMatch(CraftMaterialCost.class::isInstance));
            case PhyrexianManaPredicate ignored ->
                    PredicateEvaluationService.cardManaCost(gameData, card) != null
                            && PredicateEvaluationService.cardManaCost(gameData, card).hasPhyrexianMana();
            case CardIsAuraPredicate ignored ->
                    card.isAura();
            case CardIsAuraEnchantCreaturePredicate ignored ->
                    isAuraEnchantingCreature(card);
            case CardHasFlashbackPredicate ignored ->
                    card.getCastingOption(FlashbackCast.class).isPresent()
                            || gameData != null && gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.FLASHBACK);
            case CardHasUnearthPredicate ignored ->
                    gameData != null && gameQueryService.cardHasUnearthAbility(gameData, cardOwnerId, card);
            case CardHasXInManaCostPredicate ignored ->
                    PredicateEvaluationService.cardManaCost(gameData, card) != null
                            && PredicateEvaluationService.cardManaCost(gameData, card).hasX();
            case CardHasAdventurePredicate ignored ->
                    card.getCastingOption(AdventureCast.class).isPresent();
            case CardHasMorphAbilityPredicate ignored ->
                    card.getMorphCost() != null && !card.getKeywords().contains(Keyword.DISGUISE);
            case CardHasDisturbPredicate ignored ->
                    card.getCastingOption(DisturbCast.class).isPresent();
            case CardHasCyclingPredicate ignored ->
                    PredicateEvaluationService.hasCyclingAbility(card);
            case CardHasSuspendPredicate ignored ->
                    card.getActivatedAbilities(Zone.HAND).stream()
                            .anyMatch(ActivatedAbility::isSuspendsSourceFromHand);
            case CardHasEmbalmOrEternalizePredicate ignored ->
                    card.getActivatedAbilities(Zone.GRAVEYARD).stream()
                            .anyMatch(ActivatedAbility::isEmbalmOrEternalize);
            case CardHasForetellPredicate ignored ->
                    card.getCastingOption(ForetellCast.class).isPresent();
            case CardHasKickerPredicate ignored ->
                    KickerEffect.kicksWhenPaid(card)
                            || card.getCastingCosts().stream()
                            .filter(RepeatableAdditionalManaCost.class::isInstance)
                            .map(RepeatableAdditionalManaCost.class::cast)
                            .anyMatch(RepeatableAdditionalManaCost::multikicker);
            case CardHasManaAbilityPredicate ignored ->
                    PredicateEvaluationService.hasTriggeredManaAbility(card)
                            || ManaAbilities.withIntrinsic(card).stream()
                            .anyMatch(AbilityActivationService::isManaAbility)
                            || card.getActivatedAbilities(Zone.GRAVEYARD).stream()
                            .anyMatch(AbilityActivationService::isManaAbility);
            case CardHasNonManaActivatedAbilityPredicate ignored ->
                    card.getActivatedAbilities().stream()
                            .anyMatch(ability -> !AbilityActivationService.isManaAbility(ability));
            case CardHasNoAbilitiesPredicate ignored ->
                    card.hasKeyword(Keyword.DEWORDED)
                            || (card.getCardText() == null && card.getKeywords().isEmpty());
            case CardIsPermanentPredicate ignored ->
                    card.getType() != null && card.getType().isPermanentType();
            case CardIsTokenPredicate ignored ->
                    card.isToken();
            case CardIsHistoricPredicate ignored ->
                    gameQueryService.cardHasType(card, CardType.ARTIFACT, gameData, cardOwnerId)
                            || PredicateEvaluationService.cardSupertypes(gameData, card)
                            .contains(CardSupertype.LEGENDARY)
                            || card.getSubtypes().contains(CardSubtype.SAGA);
            case CardSupertypePredicate p ->
                    gameQueryService.cardHasSupertype(card, p.supertype(), gameData, cardOwnerId);
            case CardManaValueGreaterThanControllerHandSizePredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) > LayerSystemService.handOf(gameData, cardOwnerId).size();
            case CardManaValueEqualsControllerHandSizePredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) == LayerSystemService.handOf(gameData, cardOwnerId).size();
            case CardManaValueAtMostPermanentCardsInControllerGraveyardPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) <= gameData.playerGraveyards
                            .getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(graveyardCard -> !graveyardCard.isToken()
                                    && graveyardCard.getType().isPermanentType())
                            .count();
            case CardManaValueAtMostControlledLandsPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) <= gameData.playerBattlefields
                            .getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                            .count();
            case CardManaValueAtMostControlledTappedCreaturesPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) <= gameData.playerBattlefields
                            .getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(permanent -> permanent.isTapped()
                                    && gameQueryService.isCreature(gameData, permanent))
                            .count();
            case CardManaValueAtMostControlledCountPredicate p ->
                    manaValueIsAtMostControlledCount(gameData, card, cardOwnerId, p);
            case CardManaValueAtMostSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                yield sourcePower != null && cardManaValue(gameData, card) <= sourcePower;
            }
            case CardManaValueEqualsSourceCountersPredicate p -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                if (sourcePermanent == null) {
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) == sourcePermanent.getCounterCount(p.counterType());
            }
            case CardManaValueAtMostSourceCountersPredicate p -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                if (sourcePermanent == null) {
                    // "The number of ingenuity counters on Jhoira" once it left: as it last existed (CR 608.2h).
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) <= sourcePermanent.getCounterCount(p.counterType());
            }
            case CardManaValueEqualsSourceIntensityPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Card sourceCard = gameQueryService.findCardById(gameData, sourceCardId);
                yield sourceCard != null && cardManaValue(gameData, card) == gameData.getCardIntensity(sourceCard);
            }
            case CardManaValueGreaterThanSourceManaValuePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Integer sourceManaValue = predicates.baseManaValueOfCardInAnyZone(gameData, sourceCardId);
                yield sourceManaValue != null && cardManaValue(gameData, card) > sourceManaValue;
            }
            case CardManaValueLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                yield sourcePower != null && cardManaValue(gameData, card) < sourcePower;
            }
            case CardManaValueLessThanSourceCountersPredicate p -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                if (sourcePermanent == null) {
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) < sourcePermanent.getCounterCount(p.counterType());
            }
            case CardManaValueLessThanSourceLoyaltyPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null) {
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) < sourcePermanent.getCounterCount(CounterType.LOYALTY);
            }
            case CardManaValueParityPredicate p -> {
                ManaCost manaCost = PredicateEvaluationService.cardManaCost(gameData, card);
                if (xValue == null && manaCost != null && manaCost.hasX()) {
                    // A spell with X can choose either parity, so playability must not reject it
                    // before the player announces X.
                    yield false;
                }
                int manaValue = cardManaValue(gameData, card);
                if (xValue != null && manaCost != null && manaCost.hasX()) {
                    manaValue += xValue * Math.max(1, manaCost.getXSymbolCount());
                }
                yield p.parity().matches(manaValue);
            }
            case CardMaxManaValuePredicate p ->
                    cardManaValue(gameData, card) + (p.includeXValue() && xValue != null
                            && PredicateEvaluationService.cardManaCost(gameData, card) != null
                            ? xValue * PredicateEvaluationService.cardManaCost(gameData, card).getXSymbolCount() : 0)
                            <= p.maxManaValue();
            case CardGenericManaCostAtMostPredicate p -> {
                String costText = cardBaseManaCost(gameData, card);
                if (costText == null || costText.isBlank()) {
                    yield false;
                }
                ManaCost cost = PredicateEvaluationService.cardManaCost(gameData, card);
                yield cost.getColoredCosts().isEmpty()
                        && !cost.hasHybridMana()
                        && !cost.hasPhyrexianMana()
                        && !cost.hasX()
                        && cost.getGenericCost() <= p.maxGenericCost();
            }
            case CardMaxManaValueXPredicate ignored ->
                    xValue == null || cardManaValue(gameData, card) <= xValue;
            case CardManaValueLessThanXPredicate ignored ->
                    xValue != null && cardManaValue(gameData, card) < xValue;
            case CardManaValueEqualsXPredicate ignored ->
                    xValue == null || cardManaValue(gameData, card) == xValue;
            case CardMinManaValuePredicate p ->
                    cardManaValue(gameData, card) + (p.includeXValue() && xValue != null
                            && PredicateEvaluationService.cardManaCost(gameData, card) != null
                            ? xValue * PredicateEvaluationService.cardManaCost(gameData, card).getXSymbolCount() : 0)
                            >= p.minManaValue();
            case CardPowerAtLeastPredicate p -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield power != null && power >= p.minPower();
            }
            case CardPowerAtMostPredicate p -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield power != null && power <= p.maxPower();
            }
            case CardPowerAtMostXPredicate ignored -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield xValue != null && power != null && power <= xValue;
            }
            case CardPowerAtMostSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield sourcePower != null && power != null && power <= sourcePower;
            }
            case CardPowerLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield sourcePower != null && power != null && power < sourcePower;
            }
            case CardPowerToughnessTotalAtMostPredicate p -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield power != null && toughness != null && power + toughness <= p.maxTotal();
            }
            case CardToughnessAtLeastPredicate p -> {
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield toughness != null && toughness >= p.minToughness();
            }
            case CardToughnessAtMostPredicate p -> {
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield toughness != null && toughness <= p.maxToughness();
            }
            case CardToughnessGreaterThanPowerPredicate ignored -> {
                Permanent onBattlefield = gameData == null || card == null
                        ? null : predicates.findPermanentByOriginalCardId(gameData, card.getId());
                if (onBattlefield != null) {
                    yield gameQueryService.getEffectiveToughness(gameData, onBattlefield)
                            > gameQueryService.getEffectivePower(gameData, onBattlefield);
                }
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield power != null && toughness != null && toughness > power;
            }
            case CardSharesCardTypeWithImprintedCardPredicate imprintedTypePredicate ->
                    sharesCardTypeWithImprintedCard(gameData, card, cardOwnerId, sourceCardId, sourcePermanentId,
                            imprintedTypePredicate);
            case CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate ignored -> {
                if (gameData == null || cardOwnerId == null) {
                    yield false;
                }
                boolean sharesWithControlledCreature = gameQueryService
                        .cardSharesCreatureTypeWithControlledCreature(gameData, card, cardOwnerId);
                boolean sharesWithGraveyardCreature = gameData.playerGraveyards
                        .getOrDefault(cardOwnerId, List.of()).stream()
                        .filter(graveyardCard -> gameQueryService.cardHasType(
                                graveyardCard, CardType.CREATURE, gameData, graveyardCard.getOwnerId()))
                        .anyMatch(graveyardCard -> sharesCreatureType(
                                gameData, card, card.getOwnerId() != null ? card.getOwnerId() : cardOwnerId,
                                graveyardCard, graveyardCard.getOwnerId() != null
                                        ? graveyardCard.getOwnerId() : cardOwnerId));
                yield sharesWithControlledCreature || sharesWithGraveyardCreature;
            }
            case CardSharesCreatureTypeWithLibraryCreaturePredicate p ->
                    sharesCreatureTypeWithLibraryCreature(gameData, card, cardOwnerId, p);
            case CardSharesCreatureTypeWithCommanderPredicate ignored -> {
                if (gameData == null || cardOwnerId == null
                        || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
                    yield false;
                }
                yield gameData.playerCommanders.getOrDefault(cardOwnerId, List.of()).stream()
                        .filter(commander -> gameQueryService.cardHasType(
                                commander, CardType.CREATURE, gameData,
                                commander.getOwnerId() != null ? commander.getOwnerId() : cardOwnerId))
                        .anyMatch(commander -> {
                            UUID cardOwner = card.getOwnerId() != null ? card.getOwnerId() : cardOwnerId;
                            // A commander on the battlefield is compared by its current creature types, so
                            // type-changing effects on it (Turn to Frog) count.
                            Permanent commanderPermanent = gameData.playerBattlefields.values().stream()
                                    .flatMap(List::stream)
                                    .filter(permanent -> gameData.commanderCardsOf(permanent).stream()
                                            .anyMatch(component -> component.getId().equals(commander.getId())))
                                    .findFirst().orElse(null);
                            if (commanderPermanent != null) {
                                return gameQueryService.shareCreatureType(gameData, commanderPermanent, card, cardOwner);
                            }
                            return sharesCreatureType(gameData, card, cardOwner, commander,
                                    commander.getOwnerId() != null ? commander.getOwnerId() : cardOwnerId);
                        });
            }
            case CardToughnessLessThanSourceToughnessPredicate ignored ->
                    toughnessIsLessThanSources(gameData, card, sourceCardId, sourcePermanentId,
                            sourcePermanentSnapshot);
            case CardHasAllCardNamesPredicate ignored -> card.hasAllCardNames();
            case CardNamedPredicate p ->
                    card.hasName(p.cardName());
            case CardSurveilledThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && card != null
                            && LibraryHistory.surveilledIntoGraveyard(gameData.turnHistory(), cardOwnerId,
                            card.getId());
            case CardPutIntoHandThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && (ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.HAND,
                            move -> cardOwnerId.equals(move.ownerId()))
                            || ZoneMoveHistory.castSinceArrival(gameData.turnHistory(), card.getId(), Zone.HAND,
                            move -> cardOwnerId.equals(move.ownerId())));
            case CardPutIntoGraveyardFromBattlefieldThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                            .contains(card.getId());
            case CardMilledThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()) && move.cause() == ZoneChangeCause.MILL);
            case CardPutIntoGraveyardFromLibraryThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()) && move.from() == Zone.LIBRARY);
            case CardPutIntoGraveyardThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()));
            case CardPutIntoExileFromGraveyardThisTurnPredicate ignored ->
                    gameData != null && card != null && gameData.findExiledCard(card.getId()) != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.EXILE,
                            move -> move.from() == Zone.GRAVEYARD);
            case CardPutIntoGraveyardFromNonBattlefieldThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()) && move.from() != Zone.BATTLEFIELD);
            case CardNameInControllerGraveyardPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && gameData.playerGraveyards.getOrDefault(cardOwnerId, List.of()).stream()
                            .anyMatch(graveyardCard -> CardNames.share(graveyardCard, card));
            case CardSharesNameWithAPermanentPredicate ignored ->
                    gameData != null && gameData.playerBattlefields.values().stream()
                            .flatMap(java.util.List::stream)
                            .anyMatch(perm -> CardNames.share(gameQueryService.namesOf(gameData, perm), CardNames.of(card)));
            case CardSharesNameWithSpellCastThisTurnPredicate ignored ->
                    gameData != null && gameData.orderedPlayerIds.stream()
                            .flatMap(playerId -> gameData.getSpellsCastThisTurn(playerId).stream())
                            .anyMatch(spell -> CardNames.share(card, spell));
            // Only the graveyard count that has the resolving entry knows the triggering spell (AmountEvaluationService).
            case CardSharesNameWithTriggeringSpellPredicate ignored -> false;
            // Bound to the resolving entry's triggering spell by AmountEvaluationService.bindTriggeringSpellCardTypes.
            case CardSharesCardTypeWithTriggeringSpellPredicate ignored -> false;
            case CardSharesNameWithTriggeringPermanentPredicate ignored -> false;
            case CardIsTriggeringCardPredicate ignored -> false;
            // Bound to the event's player and the card's owner by bindTriggeringPlayerOwner.
            case CardOwnedByTriggeringPlayerPredicate ignored -> false;
            // Bound to the judging entry's step results and the card by bindCardsThisWay.
            case CardThisWayPredicate ignored -> false;
            // Bound to the resolving entry's triggering spell by AmountEvaluationService.bindTriggeringSpellManaValue.
            case CardManaValueEqualsTriggeringSpellPredicate ignored -> false;
            // Bound to the event's value by the matchesCardPredicate overload that is given one (bindEventValue).
            case CardManaValueEqualsEventValuePredicate ignored -> false;
            // Bound to the spell's colors where its alternative cost is offered (bindSpellColors).
            case CardSharesColorWithSpellPredicate ignored -> false;
            case CardManaValueAtMostEventValuePredicate ignored -> false;
            // Bound to its amount by the handler that has the resolving entry (AmountEvaluationService.bindAmounts).
            case CardManaValueAtMostAmountPredicate ignored -> false;
            case CardColorCountEqualsAmountPredicate ignored -> false;
            // Bound to its cards' card types by the handler that has the resolving entry
            // (SubjectResolutionService.bindCardSubjects).
            case CardSharesCardTypeWithCardsPredicate ignored -> false;
            case CardSharesNameWithPermanentsPredicate ignored -> false;
            case CardSharesCardTypeWithPermanentsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardSharesColorWithPermanentsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardIsAmongCardsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardHasGreatestManaValueAmongCardsPredicate ignored -> false;
            // Bound to the matching library cards by the search that has the resolving entry (SearchLibraryEffectHandler).
            case CardCouldEnchantPredicate ignored -> false;
            case CardSharesNameWithLegendaryControlledPermanentPredicate ignored -> {
                if (gameData == null || cardOwnerId == null
                        || !gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY)) {
                    yield false;
                }
                List<Permanent> controlledBattlefield = gameData.playerBattlefields.get(cardOwnerId);
                yield controlledBattlefield != null
                        && controlledBattlefield.stream().anyMatch(permanent ->
                        gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.LEGENDARY)
                                && CardNames.share(CardNames.of(card), gameQueryService.namesOf(gameData, permanent)));
            }
            case CardNotPredicate p ->
                    !matches(card, p.predicate(), sourceCardId, gameData, cardOwnerId,
                            sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink);
            case CardAllOfPredicate p ->
                    p.predicates().stream().allMatch(sub -> matches(
                            card, sub, sourceCardId, gameData, cardOwnerId,
                            sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink));
            case CardAnyOfPredicate p ->
                    p.predicates().stream().anyMatch(sub -> matches(
                            card, sub, sourceCardId, gameData, cardOwnerId,
                            sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink));
            case CardControllerDoesNotOwnPredicate ignored ->
                    card.getOwnerId() != null && cardOwnerId != null && !card.getOwnerId().equals(cardOwnerId);
            case CardDoesNotShareNameWithControlledRoomPredicate ignored ->
                    cardOwnerId != null && gameData != null
                            && gameData.playerBattlefields.getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(permanent -> gameQueryService.hasEffectiveSubtype(
                                    gameData, permanent, CardSubtype.ROOM))
                            .noneMatch(room -> CardNames.share(RoomNameSupport.allDoorNames(card),
                                    gameQueryService.namesOf(gameData, room)));
            case CardDoesNotShareLandTypeWithControlledLandPredicate ignored -> {
                if (gameData == null || cardOwnerId == null) {
                    yield false;
                }
                Set<CardSubtype> cardLandTypes = gameQueryService.landTypesOf(card);
                yield gameData.playerBattlefields.getOrDefault(cardOwnerId, List.of()).stream()
                        .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                        .map(permanent -> gameQueryService.effectiveLandTypes(gameData, permanent))
                        .noneMatch(landTypes -> landTypes.stream().anyMatch(cardLandTypes::contains));
            }
            case CardTruePredicate ignored ->
                    true;
        };
    }

    /**
     * {@link CardKeywordPredicate}: whether the card has the keyword, printed or granted to it where it is, or the
     * restricted hexproof the predicate describes.
     */
    private boolean hasKeyword(GameData gameData, Card card, UUID cardOwnerId, CardKeywordPredicate predicate) {
        if (predicate.restriction() != null) {
            return card.getStaticEffects().stream()
                    .filter(TargetingRestrictionEffect.class::isInstance)
                    .map(TargetingRestrictionEffect.class::cast)
                    .anyMatch(restriction -> restriction.hexproofLike()
                            && restriction.kind() == predicate.restriction().kind()
                            && restriction.opponentOnly() == predicate.restriction().opponentOnly()
                            && restriction.mode() == predicate.restriction().mode()
                            && restriction.colors().containsAll(predicate.restriction().colors())
                            && restriction.sourceCardTypes().containsAll(predicate.restriction().sourceCardTypes()));
        }
        boolean removed = gameData != null
                && gameData.perpetualCardRemovedKeywords
                .getOrDefault(card.getId(), java.util.Set.of())
                .contains(predicate.keyword());
        boolean granted = gameData != null
                && (gameData.perpetualCardKeywords
                .getOrDefault(card.getId(), java.util.Set.of())
                .contains(predicate.keyword()));
        if (predicate.keyword() == Keyword.CONVOKE && gameData != null
                && gameData.spellWasCastWithConvokeGrant(card.getId())) {
            granted = true;
        }
        if (predicate.keyword() == Keyword.CONVOKE && gameData != null && cardOwnerId != null
                && gameQueryService.hasSpellCastingAbilityGrant(gameData, cardOwnerId, card, Keyword.CONVOKE)) {
            granted = true;
        }
        if (predicate.keyword() == Keyword.MADNESS && gameData != null && cardOwnerId != null
                && gameQueryService.findGrantedMadnessCost(gameData, cardOwnerId, card).isPresent()) {
            granted = true;
        }
        if (predicate.keyword() == Keyword.FLASH && gameData != null && cardOwnerId != null
                && card.getFlashCastCondition() != null && card.getCardText() != null
                && card.getCardText().contains("has flash")) {
            // "This spell has flash as long as ..." is a static ability that grants the keyword;
            // "you may cast this spell as though it had flash" does not.
            granted |= conditionEvaluationService.isMet(gameData, card.getFlashCastCondition(),
                    ConditionContext.forCasting(cardOwnerId));
        }
        if (predicate.keyword() == Keyword.FLASH && gameData != null && cardOwnerId != null) {
            granted |= gameData.playerBattlefields.entrySet().stream()
                    .flatMap(battlefield -> battlefield.getValue().stream()
                            .filter(permanent -> !permanent.isFaceDown()
                                    && !gameQueryService.hasLostPrintedAbilities(gameData, permanent))
                            .flatMap(permanent -> permanent.getCard().getStaticEffects().stream()
                                    .filter(GrantFlashToCardTypeEffect.class::isInstance)
                                    .map(GrantFlashToCardTypeEffect.class::cast)
                                    .filter(grant -> grant.grantsKeyword()
                                            && (grant.appliesToAllPlayers() || battlefield.getKey().equals(cardOwnerId)))
                                    .filter(grant -> grant.filter() == null
                                            || predicates.matchesCardPredicate(card, grant.filter(),
                                            permanent.getCard().getId(), gameData, cardOwnerId))))
                    .findAny().isPresent();
        }
        return !removed && (card.getKeywords().contains(predicate.keyword()) || granted);
    }

    /**
     * {@link CardSharesCreatureTypeWithSourcePredicate}: only a creature or kindred card has creature types, and only
     * a source that is a creature is compared with.
     */
    private boolean sharesCreatureTypeWithSource(GameData gameData, Card card, UUID cardOwnerId, UUID sourceCardId,
                                                 UUID sourcePermanentId, Permanent sourcePermanentSnapshot) {
        if (gameData == null || !card.hasType(CardType.KINDRED)
                && !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
            return false;
        }
        Permanent source = sourcePermanentSnapshot;
        if (source == null) {
            source = sourcePermanentId != null
                    ? gameQueryService.findPermanentById(gameData, sourcePermanentId)
                    : sourceCardId == null ? null : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        }
        return source != null && gameQueryService.isCreature(gameData, source)
                && gameQueryService.shareCreatureType(gameData, source, card,
                cardOwnerId != null ? cardOwnerId : card.getOwnerId());
    }

    /**
     * {@link CardHasSourceChosenSubtypePredicate}: the type chosen for the ability asking, also once its source left.
     */
    private boolean hasSourceChosenSubtype(GameData gameData, Card card, UUID cardOwnerId, UUID sourceCardId,
                                           UUID sourcePermanentId, Permanent sourcePermanentSnapshot, String gainLink,
                                           CardHasSourceChosenSubtypePredicate predicate) {
        if (gameData == null || sourceCardId == null) {
            return false;
        }
        Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
        if (source == null) {
            source = sourcePermanentSnapshot;
        }
        CardSubtype chosenSubtype = source == null ? null : source.choicesFor(gainLink).subtype();
        if (chosenSubtype == null || predicate.creatureOnly()
                && !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
            return false;
        }
        return gameQueryService.cardHasSubtype(card, chosenSubtype, gameData, cardOwnerId);
    }

    /**
     * {@link CardDoesNotShareColorWithSourceControlledCreaturePredicate}: compared with every creature the source's
     * controller controls.
     */
    private boolean sharesNoColorWithSourceControllersCreatures(GameData gameData, Card card, UUID sourceCardId) {
        if (gameData == null || sourceCardId == null) {
            return false;
        }
        Permanent source = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        if (source == null) {
            return false;
        }
        UUID sourceControllerId = gameData.findControllerOf(source);
        if (sourceControllerId == null) {
            return false;
        }
        Set<CardColor> cardColors = gameQueryService.getEffectiveCardColors(gameData, card);
        List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
        return battlefield != null && battlefield.stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .map(permanent -> gameQueryService.getEffectiveColors(gameData, permanent))
                .noneMatch(creatureColors -> creatureColors.stream().anyMatch(cardColors::contains));
    }

    /**
     * {@link CardManaValueAtMostControlledCountPredicate}: the card's mana value against the count of its owner's
     * matching permanents.
     */
    private boolean manaValueIsAtMostControlledCount(GameData gameData, Card card, UUID cardOwnerId,
                                                     CardManaValueAtMostControlledCountPredicate predicate) {
        if (gameData == null || cardOwnerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(cardOwnerId);
        int matchingCount = 0;
        if (battlefield != null) {
            FilterContext context = new FilterContext(gameData, null, cardOwnerId, null, null);
            for (Permanent permanent : battlefield) {
                if (predicates.matchesPermanentPredicate(permanent, predicate.countFilter(), context)) {
                    matchingCount++;
                }
            }
        }
        return cardManaValue(gameData, card) <= matchingCount;
    }

    /**
     * {@link CardSharesCardTypeWithImprintedCardPredicate}: compared with the card imprinted on the source, or with
     * every card still exiled with it when an imprint is required.
     */
    private boolean sharesCardTypeWithImprintedCard(GameData gameData, Card card, UUID cardOwnerId, UUID sourceCardId,
                                                    UUID sourcePermanentId,
                                                    CardSharesCardTypeWithImprintedCardPredicate imprintedTypePredicate) {
        if (gameData == null || sourceCardId == null) {
            return !imprintedTypePredicate.requireImprintedCard();
        }
        if (imprintedTypePredicate.requireImprintedCard()) {
            Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
            UUID linkedSourceId = sourcePermanentId != null ? sourcePermanentId
                    : source == null ? null : source.getId();
            if (linkedSourceId != null) {
                // Every card still exiled with the permanent by its abilities' copy effect (CR 707.7; one that
                // left the battlefield: every card exiled with it), and the recorded imprint while it is still
                // exiled (the pointer is cleared as a permanent enters, so it never names an older object's).
                List<Card> exiledWith = source != null
                        ? gameData.getCardsExiledWith(linkedSourceId, source.getCard())
                        : gameData.getCardsExiledByPermanent(linkedSourceId);
                Card recorded = imprintedOn(gameData, sourceCardId);
                if (recorded != null && gameData.findExiledCard(recorded.getId()) != null
                        && exiledWith.stream().noneMatch(exiled -> exiled.getId().equals(recorded.getId()))) {
                    exiledWith.add(recorded);
                }
                return exiledWith.stream()
                        .anyMatch(exiled -> java.util.Arrays.stream(CardType.values())
                                .anyMatch(type -> gameQueryService.cardHasType(card, type, gameData, cardOwnerId)
                                        && gameQueryService.cardHasType(exiled, type, gameData,
                                        exiled.getOwnerId())));
            }
        }
        Card imprintedCard = imprintedOn(gameData, sourceCardId);
        if (imprintedCard == null || imprintedTypePredicate.requireImprintedCard()
                && gameData.findExiledCard(imprintedCard.getId()) == null) {
            return !imprintedTypePredicate.requireImprintedCard();
        }
        return java.util.Arrays.stream(CardType.values())
            .anyMatch(type -> gameQueryService.cardHasType(card, type, gameData, cardOwnerId)
                    && gameQueryService.cardHasType(imprintedCard, type, gameData,
                    imprintedCard.getOwnerId()));
    }

    /**
     * {@link CardSharesCreatureTypeWithLibraryCreaturePredicate}: compared with the creature cards in the library, or
     * only with the creature type most of them have.
     */
    private boolean sharesCreatureTypeWithLibraryCreature(GameData gameData, Card card, UUID cardOwnerId,
                                                          CardSharesCreatureTypeWithLibraryCreaturePredicate predicate) {
        if (gameData == null || cardOwnerId == null
                || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
            return false;
        }
        UUID cardOwner = card.getOwnerId() != null ? card.getOwnerId() : cardOwnerId;
        if (predicate.mostPrevalentOnly()) {
            return !java.util.Collections.disjoint(gameQueryService.getCardCreatureTypes(card, gameData, cardOwner),
                    gameQueryService.mostPrevalentCreatureTypesInLibrary(gameData, cardOwnerId));
        }
        return gameData.playerDecks.getOrDefault(cardOwnerId, List.of()).stream()
                .filter(libraryCard -> gameQueryService.cardHasType(
                        libraryCard, CardType.CREATURE, gameData,
                        libraryCard.getOwnerId() != null ? libraryCard.getOwnerId() : cardOwnerId))
                .anyMatch(libraryCard -> sharesCreatureType(
                        gameData, card, cardOwner, libraryCard,
                        libraryCard.getOwnerId() != null ? libraryCard.getOwnerId() : cardOwnerId));
    }

    /**
     * {@link CardToughnessLessThanSourceToughnessPredicate}: against the source's toughness as it is, or as it last
     * existed on the battlefield.
     */
    private boolean toughnessIsLessThanSources(GameData gameData, Card card, UUID sourceCardId, UUID sourcePermanentId,
                                               Permanent sourcePermanentSnapshot) {
        if (gameData == null || sourceCardId == null || card.getToughness() == null) {
            return false;
        }
        Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
        if (source != null) {
            return card.getToughness() < gameQueryService.getEffectiveToughness(gameData, source);
        }
        // The source left the battlefield: use its last known toughness (CR 113.7a).
        Integer lastKnownToughness = sourcePermanentSnapshot == null ? null
                : sourcePermanentSnapshot.getLastKnownToughness() != null
                ? sourcePermanentSnapshot.getLastKnownToughness()
                : gameQueryService.ownToughness(gameData, sourcePermanentSnapshot);
        return lastKnownToughness != null && card.getToughness() < lastKnownToughness;
    }

    private boolean sharesCreatureType(GameData gameData, Card first, UUID firstOwnerId,
                                       Card second, UUID secondOwnerId) {
        return !java.util.Collections.disjoint(gameQueryService.getCardCreatureTypes(first, gameData, firstOwnerId),
                gameQueryService.getCardCreatureTypes(second, gameData, secondOwnerId));
    }

    /**
     * The card imprinted on the source {@code sourceCardId} names: recorded under the card it shows, which for a copy
     * isn't its physical card.
     */
    private Card imprintedOn(GameData gameData, UUID sourceCardId) {
        Card recorded = gameData.imprintedCards.get(sourceCardId);
        Permanent source = recorded != null ? null : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        return source == null ? recorded : gameData.getImprintedCard(source.getCard());
    }

    /** The source permanent by its own id where that is known, else by its card's; null once it left. */
    private Permanent findSource(GameData gameData, UUID sourceCardId, UUID sourcePermanentId) {
        return sourcePermanentId == null
                ? predicates.findPermanentByOriginalCardId(gameData, sourceCardId)
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);
    }

    /**
     * The power of an ability's source that a filter compares with: the live source's, else its last known power
     * (CR 608.2h), else the power recorded as the ability triggered, else the snapshot's own, else, for a source that is
     * not a permanent yet, its card's base power. {@code null} when nothing is known.
     */
    private Integer sourcePower(GameData gameData, Permanent live, Permanent snapshot, Integer powerAtTrigger,
                                UUID sourceCardId) {
        if (live != null) {
            return predicates.sourcePower(gameData, live);
        }
        if (snapshot != null && snapshot.getLastKnownPower() != null) {
            return snapshot.getLastKnownPower();
        }
        if (powerAtTrigger != null) {
            return powerAtTrigger;
        }
        return snapshot != null ? Integer.valueOf(gameQueryService.ownPower(gameData, snapshot))
                : predicates.basePowerOfCardInAnyZone(gameData, sourceCardId);
    }

    /** {@link GameQueryService#getEffectiveCardColors}, or the printed colours when no game is given. */
    private Set<CardColor> cardColors(GameData gameData, Card card) {
        return gameData != null ? gameQueryService.getEffectiveCardColors(gameData, card)
                : Set.copyOf(PredicateEvaluationService.printedColors(card));
    }

    /** {@link GameData#baseManaCostOf(Card)}, or the printed mana cost when no game is given. */
    private static String cardBaseManaCost(GameData gameData, Card card) {
        return gameData != null ? gameData.baseManaCostOf(card) : card.getManaCost();
    }

    /** {@link GameData#manaValueOf(Card)}, or the printed mana value when no game is given. */
    private static int cardManaValue(GameData gameData, Card card) {
        return gameData != null ? gameData.manaValueOf(card) : card.getManaValue();
    }

    /**
     * Returns true if the card is an Aura whose enchant ability restricts it to creatures. An
     * Aura's enchant restriction lives in its spell target filter, so a creature restriction is
     * detected by looking for a creature requirement in that filter's predicate.
     */
    private boolean isAuraEnchantingCreature(Card card) {
        if (!card.isAura() || card.isEnchantPlayer()) return false;
        TargetFilter filter = card.getTargetFilter();
        if (filter == null) return false;
        PermanentPredicate predicate = switch (filter) {
            case ControlledPermanentPredicateTargetFilter f -> f.predicate();
            case OwnedPermanentPredicateTargetFilter f -> f.predicate();
            case PermanentPredicateTargetFilter f -> f.predicate();
            default -> null;
        };
        return requiresCreature(predicate);
    }

    private boolean requiresCreature(PermanentPredicate predicate) {
        if (predicate instanceof PermanentIsCreaturePredicate) return true;
        return false;
    }

    /**
     * Whether {@code playerId} has a delayed triggered ability that cascades for {@code card} as a spell they cast ("the
     * next noncreature spell you cast this turn has cascade", Dark Apostle): its "whenever you cast" trigger's spell
     * filter matches the card and one of its effects is cascade.
     */
    private boolean hasDelayedCascadeFor(GameData gameData, Card card, UUID playerId) {
        for (TemporaryGlobalTriggeredAbility delayed : List.copyOf(gameData.temporaryGlobalTriggeredAbilities)) {
            if (!playerId.equals(delayed.controllerId())
                    || delayed.ability().effects().stream()
                    .noneMatch(registration -> registration.effect() instanceof CascadeEffect)) {
                continue;
            }
            for (TriggerCondition condition : delayed.ability().conditions()) {
                if (condition.trigger() instanceof SpellTrigger cast
                        && cast.event() == SpellTrigger.SpellEvent.CAST && cast.player() == com.github.laxika.magicalvibes.model.trigger.PlayerRelation.YOU
                        && (cast.filter() == null || cast.filter().spell() == null
                        || predicates.matchesCardPredicate(card, cast.filter().spell(), null, gameData, playerId))) {
                    return true;
                }
            }
        }
        return false;
    }
}
