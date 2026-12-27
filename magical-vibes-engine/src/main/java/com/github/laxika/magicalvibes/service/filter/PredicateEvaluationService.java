package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.filter.CombinedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCharacteristicPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHistoryPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentRelationPredicate;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AddOneOfEachManaTypeProducedByLandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.AddManaOfTypeProducedByTappedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyNColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardOwnedByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardThisWayPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LandManaTypeSupport;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ExiledCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.HandCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * The single evaluation point for the predicate and target-filter hierarchies
 * ({@link CardPredicate}, {@link PermanentPredicate}, {@link StackEntryPredicate},
 * {@link TargetFilter}).
 *
 * <p>Card and stack entry predicates have an evaluator each, the permanent predicates one for each of their families
 * ({@link PermanentCharacteristicPredicateEvaluator} and the others), and {@link StaticFilterEvaluator} judges the
 * permanent predicates asked while static bonuses are put together. This service chooses the family and judges the
 * {@link CombinedPermanentPredicate}s, which are about other predicates, and the target filters itself. Every switch
 * over a hierarchy or a family is exhaustive: adding a predicate without an evaluation is a compile error, never a
 * silent {@code false}. An evaluator has what only it uses; what several use is here, for all of them.
 * Predicates are pure data in the domain; anything that needs engine-computed state (effective
 * power/toughness with static bonuses, changeling-aware subtype checks, animation-aware
 * creature checks) delegates to {@link GameQueryService}.</p>
 *
 * <p>Several evaluations have an explicit {@code gameData == null} fallback that uses only the
 * permanent's intrinsic values — these are relied on by callers that match predicates outside
 * a full game context and must be preserved.</p>
 */
@Service
public class PredicateEvaluationService {

    private final GameQueryService gameQueryService;

    private final PermanentCharacteristicPredicateEvaluator characteristics;
    private final PermanentRelationPredicateEvaluator relations;
    private final PermanentStatePredicateEvaluator states;
    private final PermanentCombatPredicateEvaluator combat;
    private final PermanentPowerToughnessPredicateEvaluator powersAndToughnesses;
    private final PermanentManaValuePredicateEvaluator manaValues;
    private final PermanentHistoryPredicateEvaluator histories;
    private final CardPredicateEvaluator cardPredicates;
    private final StackEntryPredicateEvaluator stackEntryPredicates;
    private final StaticFilterEvaluator staticFilters;

    /** For a caller that builds its own; it judges no predicate that needs one of the services left out. */
    public PredicateEvaluationService(GameQueryService gameQueryService) {
        this(gameQueryService, null, null);
    }

    @Autowired
    public PredicateEvaluationService(GameQueryService gameQueryService,
                                      @Lazy LandManaTypeSupport landManaTypeSupport,
                                      @Lazy ConditionEvaluationService conditionEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.characteristics = new PermanentCharacteristicPredicateEvaluator(
                this, gameQueryService, landManaTypeSupport);
        this.relations = new PermanentRelationPredicateEvaluator(this, gameQueryService);
        this.states = new PermanentStatePredicateEvaluator(this, gameQueryService);
        this.combat = new PermanentCombatPredicateEvaluator(this, gameQueryService);
        this.powersAndToughnesses = new PermanentPowerToughnessPredicateEvaluator(this, gameQueryService);
        this.manaValues = new PermanentManaValuePredicateEvaluator(this, gameQueryService);
        this.histories = new PermanentHistoryPredicateEvaluator(this, gameQueryService);
        this.cardPredicates = new CardPredicateEvaluator(this, gameQueryService, conditionEvaluationService);
        this.stackEntryPredicates = new StackEntryPredicateEvaluator(gameQueryService);
        this.staticFilters = new StaticFilterEvaluator(
                this, gameQueryService, characteristics, relations, states, combat, manaValues, histories);
    }

    /**
     * The keywords printed on {@code permanent}: its physical card's, whatever it copies, or a token's own. A
     * face-down permanent has none (CR 708.2a).
     */
    public static Set<Keyword> printedKeywords(Permanent permanent) {
        if (permanent.isFaceDown()) {
            return Set.of();
        }
        Card printed = !permanent.getCard().isToken() && permanent.getOriginalCard() != null
                ? permanent.getOriginalCard() : permanent.getCard();
        return printed.getKeywords();
    }

    /**
     * Tests whether a card satisfies the given {@link CardPredicate}. Supports composite predicates
     * ({@link CardAllOfPredicate}, {@link CardAnyOfPredicate}, {@link CardNotPredicate}) as well as
     * leaf predicates for type, subtype, keyword, color, aura status, and self-identity.
     *
     * @param card         the card to test
     * @param predicate    the predicate to evaluate, or {@code null} (always matches)
     * @param sourceCardId the ID of the source card, used by {@link CardIsSelfPredicate}
     * @param gameData     the game the card is in, whose perpetual changes and effects the card has; {@code null}
     *                     only for a card outside any game (a catalog card), which is judged by its printed values
     * @return {@code true} if the card matches the predicate
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId, GameData gameData) {
        return cardPredicates.matches(card, predicate, sourceCardId, gameData,
                card == null ? null : card.getOwnerId(), null, null, null, null, null);
    }

    /**
     * Overload that accounts for Arcane Adaptation-style effects: when a {@link GameData} and
     * card owner are provided, {@link CardSubtypePredicate} checks also include subtypes
     * granted by all-zone subtype grants (see {@link GameQueryService#cardHasSubtype}).
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId) {
        return cardPredicates.matches(card, predicate, sourceCardId, gameData, cardOwnerId, null, null, null, null,
                null);
    }

    /**
     * Card-predicate matching for a resolution-time target re-check that can use the source
     * permanent's exact identity and last-known power if that permanent has left the battlefield.
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger) {
        return cardPredicates.matches(card, predicate, sourceCardId, gameData, cardOwnerId,
                sourcePermanentId, sourcePowerAtTrigger, null, null, null);
    }

    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue) {
        return cardPredicates.matches(card, predicate, sourceCardId, gameData, cardOwnerId,
                sourcePermanentId, sourcePowerAtTrigger, xValue, null, null);
    }

    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue,
                                        Permanent sourcePermanentSnapshot) {
        return cardPredicates.matches(card, predicate, sourceCardId, gameData, cardOwnerId,
                sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, null);
    }

    /**
     * Card-predicate matching for the graveyard target of a triggered ability, with {@code eventValue}, the value of
     * the event the ability triggered on (the trigger record's as the target is chosen, the stack entry's as the
     * ability resolves), which {@link CardManaValueEqualsEventValuePredicate} compares with; {@code null} where
     * there is no event.
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue,
                                        Permanent sourcePermanentSnapshot, Integer eventValue) {
        return matchesCardPredicate(card, predicate, sourceCardId, gameData, cardOwnerId, sourcePermanentId,
                sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, eventValue, null);
    }

    /**
     * As the overload above, judged for an ability of the source that it gained through {@code gainLink}
     * ({@code null}: one of its own or a spell), so "the chosen color / name / type / card type" is what was chosen
     * for that ability's linked abilities, and nothing for a gained ability whose choice wasn't gained with it
     * (CR 607.5a).
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue,
                                        Permanent sourcePermanentSnapshot, Integer eventValue, String gainLink) {
        return cardPredicates.matches(card, bindEventValue(predicate, eventValue), sourceCardId, gameData,
                cardOwnerId, sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink);
    }

    /**
     * Card-predicate matching for an ability of the source that it gained through {@code gainLink} ({@code null}: one
     * of its own), as a spell filter of a cast trigger reads it: "the chosen color / name / type / card type" is what
     * was chosen for that ability's linked abilities, and nothing for a gained ability whose choice wasn't gained with
     * it (CR 607.5a).
     */
    public boolean matchesCardPredicateForAbility(Card card, CardPredicate predicate, UUID sourceCardId,
                                                  GameData gameData, UUID cardOwnerId, Integer xValue,
                                                  String gainLink) {
        return cardPredicates.matches(card, predicate, sourceCardId, gameData, cardOwnerId, null, null, xValue,
                null, gainLink);
    }

    /**
     * Whether the spell {@code cast} matched {@code predicate} as it became cast (CR 601.2i): its card types, subtypes
     * and colors are those the cast recorded ({@link SpellEvent.AsCast}), whatever its card is and wherever it is now,
     * and its mana value includes the X it was cast with (CR 202.3e). "The first artifact spell you cast each turn",
     * "if you've cast another blue spell this turn" and every other count of spells cast this turn are judged so.
     */
    public boolean matchesCast(SpellEvent.Cast cast, CardPredicate predicate, UUID sourceCardId, GameData gameData) {
        if (predicate == null) {
            return true;
        }
        Card spell = cast.spellCard();
        ManaCost manaCost = gameData == null ? null : gameData.manaCostOf(spell);
        int xSymbols = manaCost == null ? 0 : manaCost.getXSymbolCount();
        Integer xValue = xSymbols == 0 || cast.asCast().stackManaValue() == null ? null
                : (cast.asCast().stackManaValue() - gameData.manaValueOf(spell)) / xSymbols;
        return cardPredicates.matches(spell, asCast(predicate, cast.asCast()), sourceCardId, gameData,
                cast.castingPlayerId(), null, null, xValue, null, null);
    }

    /**
     * {@code predicate} with each check of a card type, subtype or color answered from {@code asCast}, what a spell was
     * as it became cast; a characteristic that wasn't recorded is still read from the spell's card.
     */
    private static CardPredicate asCast(CardPredicate predicate, SpellEvent.AsCast asCast) {
        Set<CardType> types = asCast.cardTypes();
        Set<CardSubtype> subtypes = asCast.subtypes();
        Set<CardColor> colors = asCast.colors();
        return switch (predicate) {
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> asCast(part, asCast)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> asCast(part, asCast)).toList());
            case CardNotPredicate not -> new CardNotPredicate(asCast(not.predicate(), asCast));
            case CardTypePredicate p when types != null -> answered(types.contains(p.cardType()));
            case CardIsPermanentPredicate ignored when types != null ->
                    answered(types.stream().anyMatch(CardType::isPermanentType));
            case CardSubtypePredicate p when subtypes != null -> answered(subtypes.contains(p.subtype()));
            case CardIsHistoricPredicate ignored when types != null && subtypes != null ->
                    types.contains(CardType.ARTIFACT) || subtypes.contains(CardSubtype.SAGA)
                            ? answered(true) : new CardSupertypePredicate(CardSupertype.LEGENDARY);
            case CardColorPredicate p when colors != null -> answered(colors.contains(p.color()));
            case CardIsMulticoloredPredicate ignored when colors != null -> answered(colors.size() >= 2);
            case CardIsColorlessPredicate ignored when colors != null -> answered(colors.isEmpty());
            case CardHasExactlyTwoColorsPredicate ignored when colors != null -> answered(colors.size() == 2);
            case CardHasExactlyNColorsPredicate p when colors != null -> answered(colors.size() == p.colorCount());
            default -> predicate;
        };
    }

    private static CardPredicate answered(boolean matches) {
        return matches ? new CardTruePredicate() : new CardNotPredicate(new CardTruePredicate());
    }

    /**
     * {@code filter} with "a card they own" ({@link CardOwnedByTriggeringPlayerPredicate}) judged for a card owned by
     * {@code ownerId}: it matches when {@code triggeringPlayerId}, the player the triggered ability's event was about
     * (the trigger's as the target is chosen, the stack entry's as it resolves), owns the card, and nothing without
     * one. A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindTriggeringPlayerOwner(CardPredicate filter, UUID triggeringPlayerId,
                                                          UUID ownerId) {
        return switch (filter) {
            case null -> null;
            case CardOwnedByTriggeringPlayerPredicate ignored ->
                    triggeringPlayerId != null && triggeringPlayerId.equals(ownerId)
                            ? new CardTruePredicate() : new CardNotPredicate(new CardTruePredicate());
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindTriggeringPlayerOwner(part, triggeringPlayerId, ownerId)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindTriggeringPlayerOwner(part, triggeringPlayerId, ownerId)).toList());
            case CardNotPredicate not -> new CardNotPredicate(
                    bindTriggeringPlayerOwner(not.predicate(), triggeringPlayerId, ownerId));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "a card [exiled] this way" ({@link CardThisWayPredicate}) judged for the card {@code cardId}:
     * it matches when {@code stepResults}, the step results of the stack entry judging it (a reflexive ability's carry
     * those of the resolution that made it, CR 603.12), hold the card among the cards the predicate's step acted on,
     * as the card it became there and still in that stay (CR 400.7), and nothing without step results. A filter
     * without the predicate is returned as it is.
     */
    public static CardPredicate bindCardsThisWay(CardPredicate filter, GameData gameData,
                                                 ResolutionResults stepResults, UUID cardId) {
        return switch (filter) {
            case null -> null;
            case CardThisWayPredicate thisWay ->
                    stepResults != null && cardIdsThisWay(gameData, stepResults.outcome(thisWay.kind())).contains(cardId)
                            ? new CardTruePredicate() : new CardNotPredicate(new CardTruePredicate());
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindCardsThisWay(part, gameData, stepResults, cardId)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindCardsThisWay(part, gameData, stepResults, cardId)).toList());
            case CardNotPredicate not -> new CardNotPredicate(
                    bindCardsThisWay(not.predicate(), gameData, stepResults, cardId));
            default -> filter;
        };
    }

    /**
     * The cards a step acted on: for each object it recorded the cards it became in the zone the step put it in, those
     * still in the stay they were bound to ({@link StepOutcome#movedCards()}), else the object itself, a card that kept
     * its id (a card exiled from a graveyard).
     */
    private static Set<UUID> cardIdsThisWay(GameData gameData, StepOutcome outcome) {
        Set<UUID> ids = new HashSet<>();
        for (UUID objectId : outcome.objectIds()) {
            List<MovedCard> moved = outcome.movedCards().stream()
                    .filter(card -> card.objectId().equals(objectId)).toList();
            if (moved.isEmpty()) {
                ids.add(objectId);
            }
            moved.stream().filter(card -> gameData == null || gameData.isInStay(card))
                    .forEach(card -> ids.add(card.cardId()));
        }
        return ids;
    }

    /**
     * {@code filter} with "mana value equal to [the event's value]" ({@link CardManaValueEqualsEventValuePredicate})
     * and "mana value less than or equal to" it ({@link CardManaValueAtMostEventValuePredicate})
     * read from {@code eventValue}; with none it matches no card. A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindEventValue(CardPredicate filter, Integer eventValue) {
        return switch (filter) {
            case null -> null;
            case CardManaValueEqualsEventValuePredicate ignored -> eventValue == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardAllOfPredicate(List.of(new CardMinManaValuePredicate(eventValue, false),
                            new CardMaxManaValuePredicate(eventValue, false)));
            case CardManaValueAtMostEventValuePredicate ignored -> eventValue == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardMaxManaValuePredicate(eventValue, false);
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindEventValue(part, eventValue)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindEventValue(part, eventValue)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindEventValue(not.predicate(), eventValue));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "a card that shares a color with that spell" ({@link CardSharesColorWithSpellPredicate})
     * fixed to {@code spellColors}, the colors of the spell the cost is paid for: a card of any of them. A colorless
     * spell shares a color with no card (CR 105.2c). A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindSpellColors(CardPredicate filter, Set<CardColor> spellColors) {
        return switch (filter) {
            case null -> null;
            case CardSharesColorWithSpellPredicate ignored -> spellColors.isEmpty()
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardAnyOfPredicate(spellColors.stream()
                            .sorted()
                            .<CardPredicate>map(CardColorPredicate::new)
                            .toList());
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindSpellColors(part, spellColors)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindSpellColors(part, spellColors)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindSpellColors(not.predicate(), spellColors));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "the chosen name" ({@link CardHasSourceChosenNamePredicate}) fixed to {@code chosenName}, the
     * name its source has now, for an ability that keeps the name it was made with (a delayed ability, CR 603.7a); with
     * none chosen it matches no card. A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindSourceChosenName(CardPredicate filter, String chosenName) {
        return switch (filter) {
            case null -> null;
            case CardHasSourceChosenNamePredicate ignored -> chosenName == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardNamedPredicate(chosenName);
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindSourceChosenName(part, chosenName)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindSourceChosenName(part, chosenName)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindSourceChosenName(not.predicate(), chosenName));
            default -> filter;
        };
    }

    /**
     * The creature types chosen while {@code entry} resolved: the controller's, or each player's after "each player
     * chooses a creature type". Also the one chosen to pay its additional cost ("choose a creature type and behold two
     * creatures of that type").
     */
    public static List<CardSubtype> typesChosenThisResolution(StackEntry entry) {
        Set<CardSubtype> chosen = new LinkedHashSet<>();
        if (entry.getChosenSubtype() != null) {
            chosen.add(entry.getChosenSubtype());
        }
        chosen.addAll(entry.getChosenSubtypes().values());
        if (entry.getBeholdChosenSubtype() != null) {
            chosen.add(entry.getBeholdChosenSubtype());
        }
        return List.copyOf(chosen);
    }

    /** The spell or ability resolving, parked for a choice or not; what it chose so far is on it. */
    static StackEntry resolving(GameData gameData) {
        if (gameData == null) {
            return null;
        }
        return gameData.resolvingEntry != null ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
    }

    /**
     * Tests whether a permanent satisfies the given {@link PermanentPredicate},
     * using game data for keyword/stat resolution.
     *
     * @see #matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)
     */
    public boolean matchesPermanentPredicate(GameData gameData, Permanent permanent, PermanentPredicate predicate) {
        return matchesPermanentPredicate(permanent, predicate, FilterContext.of(gameData));
    }

    /** A departed permanent's own power, for a last-known read that recorded none: see
     *  {@link GameQueryService#ownPower(GameData, Permanent)}. */
    public int ownPower(GameData gameData, Permanent permanent) {
        return gameQueryService.ownPower(gameData, permanent);
    }

    /**
     * Tests whether a permanent satisfies the given {@link PermanentPredicate}. Supports
     * composite predicates (all-of, any-of, not) and leaf predicates for card type, subtype,
     * keyword, color, tapped/attacking/blocking status, token status, power threshold, and
     * source identity. When a {@link FilterContext} is provided, keyword and power checks
     * include static bonuses; otherwise they use only intrinsic values.
     *
     * @param permanent     the permanent to test
     * @param predicate     the predicate to evaluate, or {@code null} (never matches)
     * @param filterContext context providing game data, source card ID, and source controller ID
     * @return {@code true} if the permanent matches the predicate
     */
    public boolean matchesPermanentPredicate(Permanent permanent,
                                             PermanentPredicate predicate,
                                             FilterContext filterContext) {
        if (predicate == null) return false;
        // The family most often asked about comes first, as a switch tries its cases in order.
        return switch (predicate) {
            case PermanentCharacteristicPredicate p -> characteristics.matches(permanent, p, filterContext);
            case CombinedPermanentPredicate p -> matchesCombinedPredicate(permanent, p, filterContext);
            case PermanentRelationPredicate p -> relations.matches(permanent, p, filterContext);
            case PermanentStatePredicate p -> states.matches(permanent, p, filterContext);
            case PermanentCombatPredicate p -> combat.matches(permanent, p, filterContext);
            case PermanentPowerToughnessPredicate p -> powersAndToughnesses.matches(permanent, p, filterContext);
            case PermanentManaValuePredicate p -> manaValues.matches(permanent, p, filterContext);
            case PermanentHistoryPredicate p -> histories.matches(permanent, p, filterContext);
        };
    }

    private boolean matchesCombinedPredicate(Permanent permanent, CombinedPermanentPredicate predicate,
                                             FilterContext filterContext) {
        return switch (predicate) {
            case PermanentAnyOfPredicate anyOfPredicate -> {
                for (PermanentPredicate nested : anyOfPredicate.predicates()) {
                    if (matchesPermanentPredicate(permanent, nested, filterContext)) {
                        yield true;
                    }
                }
                yield false;
            }
            case PermanentAllOfPredicate allOfPredicate -> {
                for (PermanentPredicate nested : allOfPredicate.predicates()) {
                    if (!matchesPermanentPredicate(permanent, nested, filterContext)) {
                        yield false;
                    }
                }
                yield true;
            }
            case PermanentNotPredicate notPredicate ->
                    !matchesPermanentPredicate(permanent, notPredicate.predicate(), filterContext);
            case PermanentTruePredicate ignored ->
                    true;
        };
    }

    /** The permanent {@link FilterContext#triggeringPermanentId()} names, while it is on the battlefield. */
    Permanent liveTriggeringPermanent(FilterContext filterContext) {
        if (filterContext == null || filterContext.gameData() == null || filterContext.triggeringPermanentId() == null) {
            return null;
        }
        return gameQueryService.findPermanentById(filterContext.gameData(), filterContext.triggeringPermanentId());
    }

    /**
     * Recursion-safe variant for callers running inside static-bonus assembly: the static effect
     * handlers and {@link com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService}.
     * The fully layered {@link #matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)}
     * would re-enter {@code GameQueryService.computeStaticBonus}, which is what is currently being
     * computed, so every leaf is answered from the in-flight {@link CharacteristicState} while a
     * pass is active and from the permanent's own stored state otherwise.
     *
     * <p>A {@code null} predicate matches — this evaluates scope filters, where "no filter" means
     * "every permanent in scope", not the "no predicate, no match" of a target predicate.
     *
     * <p>Only the predicates that have a recursion-safe answer are accepted. The rest throw rather
     * than degrading to the {@code null}-GameData fallback, which for a predicate that genuinely
     * needs the board (controlled-by-source, is-blocked) is a silent {@code false} — a wrong answer
     * dressed as a legitimate one.
     *
     * <p>The context supplies the board shape and the source's identity, which some predicates
     * need to answer at all. It is deliberately <em>not</em> passed down to the characteristic
     * leaves: those stay on the recursion-safe path whether or not a {@code GameData} is at hand,
     * because having one is exactly what would let them re-enter the assembly.
     */
    public boolean matchesStaticFilter(Permanent permanent, PermanentPredicate predicate, FilterContext context) {
        return staticFilters.matchesStaticFilter(permanent, predicate, context);
    }

    boolean ownedBySourceController(Permanent permanent, FilterContext context) {
        if (context == null || context.sourceControllerId() == null || context.gameData() == null) {
            return false;
        }
        Card originalCard = permanent.getOriginalCard();
        GameData gameData = context.gameData();
        if (gameData.stolenCreatures.containsKey(permanent.getId())) {
            return gameData.stolenCreatures.get(permanent.getId()).equals(context.sourceControllerId());
        }
        if (originalCard.getOwnerId() != null) {
            return originalCard.getOwnerId().equals(context.sourceControllerId());
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null && battlefield.contains(permanent)) {
                UUID ownerId = gameData.defaultControllerOf(permanent.getId());
                return ownerId.equals(context.sourceControllerId());
            }
        }
        // Death triggers evaluate the last-known permanent after it has left the battlefield.
        return gameData.playerGraveyards.getOrDefault(context.sourceControllerId(), List.of()).stream()
                .anyMatch(card -> card.getId().equals(originalCard.getId()));
    }

    /**
     * One recursion-safe leaf, bypassing the CR 613.6 layer-4 verdict memo that
     * {@link #matchesStaticFilter} consults. Use this for a predicate the evaluator or a caller
     * builds itself rather than one taken from a card's ability: the memo is keyed by filter
     * instance and most leaf predicates are component-less records, so a locally constructed
     * instance compares equal to some unrelated ability's filter and would collect that ability's
     * verdict. Only a filter that really is the ability's own may consult the memo.
     */
    public boolean matchesStaticLeaf(Permanent permanent, PermanentPredicate predicate) {
        return staticFilters.matchesStaticLeaf(permanent, predicate);
    }

    /**
     * The names {@code permanent} has now ({@link GameQueryService#namesOf(GameData, Permanent)}), safe while static
     * effects are being evaluated like {@link #effectiveName}, which gives only the one it is shown by.
     */
    public List<String> names(Permanent permanent, FilterContext context) {
        return GameQueryService.namesOf(permanent, effectiveName(permanent, context));
    }

    /**
     * {@code permanent}'s current name, or null when it has none: face down with no effect setting its name
     * (CR 708.2a, 612.8). Safe while static effects are being evaluated, when it reads the layers applied so far.
     */
    public String effectiveName(Permanent permanent, FilterContext context) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.getName();
        }
        GameData gameData = context == null ? null : context.gameData();
        LayerSystemService.Pass activePass = LayerSystemService.activePass();
        if (gameData != null && activePass != null && activePass.gameData() == gameData) {
            // An entering permanent is not in the layered board yet. Falling back to the
            // fully layered query here would re-enter the same static-bonus assembly.
            return permanent.isFaceDown() ? null : permanent.getCard().getName();
        }
        return gameData == null
                ? permanent.isFaceDown() ? null : permanent.getCard().getName()
                : gameQueryService.getEffectiveName(gameData, permanent);
    }

    /**
     * Returns whether two permanents share a creature type without re-entering static-bonus
     * assembly while a layered characteristic pass is in progress. A permanent with no creature types
     * shares none, whether or not it has changeling.
     */
    public boolean sharesCreatureType(Permanent a, Permanent b) {
        return !java.util.Collections.disjoint(recursionSafeCreatureSubtypes(a), recursionSafeCreatureSubtypes(b));
    }

    /**
     * Creature subtypes of a permanent without consulting {@code computeStaticBonus}. Mirrors the
     * {@code PermanentHasSubtypePredicate} leaf: the in-flight layer-4 state when a pass is running, the permanent's own stored types
     * otherwise.
     */
    private Set<CardSubtype> recursionSafeCreatureSubtypes(Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.getSubtypes().stream()
                    .filter(gameQueryService::isCreatureSubtype)
                    .collect(Collectors.toSet());
        }
        return CardSubtype.creatureTypes().stream()
                .filter(subtype -> GameQueryService.permanentHasSubtype(permanent, subtype))
                .collect(Collectors.toSet());
    }

    /**
     * CR 613 layered-pass variant: answers type/subtype leaf predicates from the given
     * {@link CharacteristicState} (the permanent's characteristics as computed by the layers
     * applied so far) instead of the raw permanent, and delegates every other predicate to
     * {@link #matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)}.
     * Composite predicates recurse with the state so nested type leaves stay state-answered.
     */
    public boolean matchesPermanentPredicate(CharacteristicState state,
                                             Permanent permanent,
                                             PermanentPredicate predicate,
                                             FilterContext filterContext) {
        return staticFilters.matchesPermanentPredicate(state, permanent, predicate, filterContext);
    }

    /** The permanent {@code cardId} is the physical card of, or the card a copy or a back face shows. */
    Permanent findPermanentByOriginalCardId(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                for (Permanent p : battlefield) {
                    if (p.getOriginalCard().getId().equals(cardId)
                            || p.getCard().getId().equals(cardId)) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    /**
     * What {@code source} chose for the abilities the filter is judged for: those gained through the context's gain
     * link, or its own (CR 607.5a).
     */
    static ScopedChoices sourceChoices(Permanent source, FilterContext context) {
        return source.choicesFor(context == null ? null : context.gainLink());
    }

    /**
     * The power of {@code source}, an ability's source on the battlefield or its last-known copy, as "this creature's
     * power" reads it: 0 while it isn't a creature, whatever is printed on it (CR 208.3).
     */
    public int sourcePower(GameData gameData, Permanent source) {
        if (source.getLastKnownPower() != null
                && gameQueryService.findPermanentById(gameData, source.getId()) == null) {
            return source.getLastKnownPower();
        }
        return gameQueryService.isCreature(gameData, source)
                ? gameQueryService.getEffectivePower(gameData, source) : 0;
    }

    /**
     * Base (printed) power of a card identified by id, searched across the hand, graveyard, and exile
     * zones. Used by source-relative power filters (e.g. Earthshaker Khenra's ETB) during cast-time
     * target validation, when the source is not yet a battlefield permanent. Returns {@code null} when
     * the card can't be found or has no power (non-creature).
     */
    Integer basePowerOfCardInAnyZone(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            Integer fromHand = basePowerOfCardInList(LayerSystemService.handOf(gameData, playerId), cardId);
            if (fromHand != null) {
                return fromHand;
            }
            Integer fromGraveyard = basePowerOfCardInList(gameData.playerGraveyards.get(playerId), cardId);
            if (fromGraveyard != null) {
                return fromGraveyard;
            }
            Integer fromExile = basePowerOfCardInList(gameData.getPlayerExiledCards(playerId), cardId);
            if (fromExile != null) {
                return fromExile;
            }
        }
        return null;
    }

    Integer baseManaValueOfCardInAnyZone(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            Integer fromHand = baseManaValueOfCardInList(gameData, LayerSystemService.handOf(gameData, playerId), cardId);
            if (fromHand != null) {
                return fromHand;
            }
            Integer fromGraveyard = baseManaValueOfCardInList(gameData, gameData.playerGraveyards.get(playerId), cardId);
            if (fromGraveyard != null) {
                return fromGraveyard;
            }
            Integer fromExile = baseManaValueOfCardInList(gameData, gameData.getPlayerExiledCards(playerId), cardId);
            if (fromExile != null) {
                return fromExile;
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                for (Permanent permanent : battlefield) {
                    if (permanent.getOriginalCard() != null
                            && permanent.getOriginalCard().getId().equals(cardId)) {
                        return gameData.manaValueOf(permanent.getOriginalCard());
                    }
                }
            }
        }
        return null;
    }

    private Integer baseManaValueOfCardInList(GameData gameData, List<Card> cards, UUID cardId) {
        if (cards == null) {
            return null;
        }
        for (Card card : cards) {
            if (card.getId().equals(cardId)) {
                return gameData.manaValueOf(card);
            }
        }
        return null;
    }

    private Integer basePowerOfCardInList(List<Card> cards, UUID cardId) {
        if (cards == null) {
            return null;
        }
        for (Card card : cards) {
            if (card.getId().equals(cardId)) {
                return card.getPower();
            }
        }
        return null;
    }

    /** The colours printed on {@code card}: the fallback of a predicate judged with no game. */
    static List<CardColor> printedColors(Card card) {
        return card.getColors();
    }

    /** {@link GameData#combinedManaCostOf(Card)}, or the printed mana cost when no game is given. */
    static ManaCost cardManaCost(GameData gameData, Card card) {
        return gameData != null ? gameData.combinedManaCostOf(card) : card.getParsedManaCost();
    }

    /** {@link GameData#supertypesOf(Card)}, or the printed supertypes when no game is given. */
    static Set<CardSupertype> cardSupertypes(GameData gameData, Card card) {
        return gameData != null ? gameData.supertypesOf(card) : card.getSupertypes();
    }

    /**
     * Evaluates a {@link StackEntryPredicate} against a stack entry, supporting predicates that
     * reference the "enchanted player" — the player the evaluating source permanent is attached to.
     *
     * <p>This is the static-effect-context evaluation (e.g. damage multipliers). Targeting-context
     * predicates (single-target, has-target, mana-value, controlled-by, targets-your-permanent,
     * targets-you-or-creature-you-control) are evaluated by
     * {@code TargetLegalityService#matchesStackEntryPredicate} instead and never match here.</p>
     *
     * @param enchantedPlayerId the player the source aura is attached to, or {@code null} when no
     *                          such context applies (e.g. damage-multiplier evaluation)
     */
    public boolean matchesStackEntryPredicate(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId) {
        return matchesStackEntryPredicate(entry, predicate, enchantedPlayerId, null, null);
    }

    /**
     * Same as {@link #matchesStackEntryPredicate(StackEntry, StackEntryPredicate, UUID)}, but color and
     * card type predicates read the current characteristics of {@code liveSource} (the permanent an
     * ability came from, CR 113.7a) instead of the printed card, so a planeswalker that is now a
     * colorless Forest no longer counts as a red planeswalker.
     *
     * @param liveSource the battlefield permanent the ability came from, or {@code null} to use the card
     */
    public boolean matchesStackEntryPredicate(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId,
                                              GameData gameData, Permanent liveSource) {
        return matchesStackEntryPredicate(entry, predicate, enchantedPlayerId, gameData, liveSource, null);
    }

    /**
     * Same as {@link #matchesStackEntryPredicate(StackEntry, StackEntryPredicate, UUID, GameData, Permanent)}, with the
     * X of the spell or ability doing the checking, so {@link StackEntryManaValueEqualsXPredicate} can be answered as it
     * resolves ("counter target spell if its mana value is X", Disrupting Shoal).
     *
     * @param xValue the checking spell's or ability's X, or {@code null} when there is none; with no X the
     *               mana-value-equals-X predicate never matches
     */
    public boolean matchesStackEntryPredicate(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId,
                                              GameData gameData, Permanent liveSource, Integer xValue) {
        if (predicate == null) return false;
        return stackEntryPredicates.matches(CastingPermissionService.spellAsEffectsSeeIt(entry), predicate,
                enchantedPlayerId, gameData, liveSource, xValue);
    }

    /**
     * Returns {@code true} if the permanent passes all of the given target filters.
     *
     * @see #matchesFilters(Permanent, Set, FilterContext)
     */
    public boolean matchesFilters(GameData gameData, Permanent permanent, Set<TargetFilter> filters) {
        return matchesFilters(permanent, filters, FilterContext.of(gameData));
    }

    /**
     * Returns {@code true} if the permanent passes all of the given target filters,
     * using the provided {@link FilterContext} for source-aware checks (e.g. "controlled
     * by source's controller" or "owned by source's controller").
     */
    public boolean matchesFilters(Permanent permanent,
                                  Set<TargetFilter> filters,
                                  FilterContext filterContext) {
        for (TargetFilter filter : filters) {
            if (!matchesSingleFilter(filter, permanent, filterContext)) return false;
        }
        return true;
    }

    /** Why {@code target} doesn't pass {@code filter} (the filter's own message); empty when it does. */
    public Optional<GameText> checkTargetFilter(TargetFilter filter,
                                                Permanent target,
                                                FilterContext filterContext) {
        if (!matchesSingleFilter(filter, target, filterContext)) {
            return Optional.of(GameText.plain(getFilterErrorMessage(filter)));
        }
        return Optional.empty();
    }

    /**
     * The player who controlled {@code permanent}, a snapshot of a permanent that has left the battlefield, as it last
     * existed there (CR 608.2h), or {@code null} while it is on the battlefield.
     */
    static UUID lastKnownController(GameData gameData, Permanent permanent) {
        UUID cardId = permanent.getCard().getId();
        Permanent departed = gameData.turnRecords.departedPermanentSnapshots.get(cardId);
        return departed == null || !departed.getId().equals(permanent.getId())
                || gameData.findControllerOf(permanent) != null
                ? null : gameData.turnRecords.departedPermanentControllerIds.get(cardId);
    }

    private boolean matchesSingleFilter(TargetFilter filter, Permanent target, FilterContext filterContext) {
        if (filter == null) return true;
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;

        return switch (filter) {
            case ControlledPermanentPredicateTargetFilter controlledFilter -> {
                if (sourceControllerId == null || gameData == null) yield false;
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                if ((controllerBattlefield == null || !controllerBattlefield.contains(target))
                        && !sourceControllerId.equals(lastKnownController(gameData, target))) yield false;
                yield matchesPermanentPredicate(target, controlledFilter.predicate(), filterContext);
            }
            case OwnedPermanentPredicateTargetFilter ownedFilter -> {
                if (gameData == null || sourceControllerId == null) yield false;
                boolean ownedByController = false;
                for (UUID playerId : gameData.orderedPlayerIds) {
                    List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                    if (battlefield != null && battlefield.contains(target)) {
                        UUID ownerId = gameData.stolenCreatures.getOrDefault(target.getId(), playerId);
                        ownedByController = ownerId.equals(sourceControllerId);
                        break;
                    }
                }
                if (!ownedByController && lastKnownController(gameData, target) != null) {
                    ownedByController = ownedBySourceController(target, filterContext);
                }
                if (!ownedByController) yield false;
                yield matchesPermanentPredicate(target, ownedFilter.predicate(), filterContext);
            }
            case PermanentPredicateTargetFilter f ->
                    matchesPermanentPredicate(target, f.predicate(), filterContext);
            // Any-target restriction: the permanent side is checked against the permanent predicate.
            case AnyTargetPredicateTargetFilter f ->
                    matchesPermanentPredicate(target, f.permanentPredicate(), filterContext);
            case PlayerPredicateTargetFilter ignored -> false;
            // A graveyard-card group never matches a permanent target.
            case GraveyardCardPredicateTargetFilter ignored -> false;
            // An exiled-card group never matches a permanent target.
            case ExiledCardPredicateTargetFilter ignored -> false;
            // A hand-card group never matches a permanent target.
            case HandCardPredicateTargetFilter ignored -> false;
            // Stack-entry filters never restrict a permanent target.
            case StackEntryPredicateTargetFilter ignored -> true;
        };
    }

    private String getFilterErrorMessage(TargetFilter filter) {
        return switch (filter) {
            case ControlledPermanentPredicateTargetFilter f -> f.errorMessage();
            case OwnedPermanentPredicateTargetFilter f -> f.errorMessage();
            case PermanentPredicateTargetFilter f -> f.errorMessage();
            case AnyTargetPredicateTargetFilter f -> f.errorMessage();
            case PlayerPredicateTargetFilter f -> f.errorMessage();
            case GraveyardCardPredicateTargetFilter ignored -> "Target must be a card in a graveyard";
            case ExiledCardPredicateTargetFilter f -> f.errorMessage();
            case HandCardPredicateTargetFilter f -> f.errorMessage();
            case StackEntryPredicateTargetFilter f -> f.errorMessage();
        };
    }

    /**
     * Triggered mana abilities (CR 605.1b) that fire when a land is tapped for mana, or a land's ability adds mana,
     * and add mana on resolution, such as Caged Sun's extra-mana trigger, alone or as the first step of the
     * ability's sequence (Overabundance, Winter's Night).
     */
    static boolean hasTriggeredManaAbility(Card card) {
        return java.util.stream.Stream.concat(
                        WatchedAbilities.rawEffects(WatchedAbilities.printed(card, Triggers.playerTapsLandForMana(),
                                Zone.BATTLEFIELD)).stream(),
                        WatchedAbilities.rawEffects(WatchedAbilities.printed(card,
                                Triggers.landAbilityCausesYouToAddMana(), Zone.BATTLEFIELD)).stream())
                .map(effect -> effect instanceof SequenceEffect sequence ? sequence.steps().getFirst() : effect)
                .anyMatch(effect -> effect instanceof AddManaOfTypeProducedByTappedPermanentEffect
                        || effect instanceof AddOneOfEachManaTypeProducedByLandEffect
                        || effect instanceof AddManaOnEnchantedLandTapEffect);
    }

    static boolean hasCyclingAbility(Card card) {
        return card.getActivatedAbilities(Zone.HAND).stream().anyMatch(ActivatedAbility::isCyclingAbility);
    }
}
