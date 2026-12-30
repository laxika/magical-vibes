package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardCostReduction;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileXCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.cost.OptionCosts;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * What each cost of a cast may take or choose, and how many of it (CR 601.2b, 601.2h): the one source of the
 * candidates and bounds the cast session's prompts carry ({@link CastAnnouncer} builds each prompt from them) and that
 * {@link CastingCostService#costCandidates} answers before a cast, so a player answering the prompts and one naming
 * every object up front pick from the same objects.
 *
 * <p>Every method is a pure read: it neither writes {@link GameData} nor begins a prompt. The bounds that depend on
 * mana (the fewest cards or creatures a cost must take for its caster's mana and mana abilities to pay the rest) are
 * judged against the mana window, as the cast pays.
 */
@Component
public class CastCostQuestions {

    @Autowired @Lazy private AdditionalSpellCostService additionalSpellCostService;
    @Autowired @Lazy private CastingCostService castingCostService;
    @Autowired @Lazy private OptionCosts optionCosts;
    @Autowired @Lazy private CastPayability castPayability;
    @Autowired @Lazy private CastCosts castCosts;
    @Autowired @Lazy private CastTargetSupport castTargetSupport;
    @Autowired @Lazy private PotentialManaService potentialManaService;
    @Autowired @Lazy private GameQueryService gameQueryService;
    @Autowired @Lazy private AmountEvaluationService amountEvaluationService;
    @Autowired @Lazy private PredicateEvaluationService predicateEvaluationService;
    @Autowired(required = false) @Lazy private ManaSpendRules manaSpendRules;

    /**
     * The cast a question is asked for: {@code face}, the characteristics cast, of {@code physicalCard} in
     * {@code zone}, as its {@code request} announces it so far.
     *
     * @param paysManaCost whether the cast pays {@code face}'s mana cost
     * @param price        the mana of the alternative cost the cast pays instead of the mana cost, "" for one without
     *                     mana, or the price with {X} a resolution cast pays; {@code null} for none given
     * @param alternative  the alternative cost the cast pays, whose objects are asked and whose sacrifice may reduce
     *                     the total cost (emerge, CR 702.119a); {@code null} for none
     */
    public record Cast(Zone zone, Card physicalCard, Card face, CastRequest request, boolean paysManaCost,
                       String price, HandAlternativeCost alternative) {

        /** The cast with {@code request} announced instead. */
        Cast with(CastRequest request) {
            return new Cast(zone, physicalCard, face, request, paysManaCost, price, alternative);
        }
    }

    /**
     * The permanents a spell with {@code keywords}, convoke or improvise or both, may tap for its total cost
     * (CR 702.51a, 702.126a): {@code candidates}, at least {@code minimum} and at most {@code maximum} of them;
     * {@code fewest} is a set of {@code minimum} of them that, with their controller's mana and mana abilities, pays
     * it. {@code totalCost}, {@code additionalGeneric} and {@code spendContext} are the total cost they and that mana
     * pay together.
     */
    public record ConvokeCandidates(Set<Keyword> keywords, List<UUID> candidates, int minimum, int maximum,
                                    List<UUID> fewest, String totalCost, int additionalGeneric,
                                    ManaSpendContext spendContext, String prompt) {

        public ConvokeCandidates {
            candidates = List.copyOf(candidates);
            fewest = List.copyOf(fewest);
        }
    }

    /**
     * What {@code part}, one of the costs of {@code cast} by {@code playerId}, may take or choose
     * ({@link CastCosts#payableCosts}), or {@code null} when it takes no object a player names: the cards each payment
     * of a repeatable cost takes; a kicker's, a buyback's, an escalate's or a forage's objects; the creature a casualty
     * the spell is granted sacrifices and the sacrifices a permanent imposes on it (Drought); the objects a cost of the
     * permission it is cast through or of the alternative cost it pays takes ({@link #castingCostObjects}); the
     * creatures it may sacrifice, or the creature it may remove the next counter from, to reduce its cost; a delve's
     * graveyard cards; the objects the costs step asks for ({@link #choosingCost}, {@link #cardCost},
     * {@link #permanentCost}), and the creature type a behold of a type chosen chooses first; the card a reveal
     * reveals; and the one permanent, hand card or object a single sacrifice, discard or behold that is asked as the
     * cast pays takes ({@link #singleObject}). The choices a cast makes that no part lists are {@link #costChoices}.
     */
    public CostCandidates candidates(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part) {
        CostKey key = part.key();
        Card face = cast.face();
        switch (key.group()) {
            case REPEATED -> {
                return repeatedCards(gameData, playerId, cast, part);
            }
            case KICKER -> {
                if (!(part.cost() instanceof KickerEffect kicker)) {
                    return null;
                }
                CostEffect cost = kickerCost(part, kicker);
                return cost instanceof ForageCost forage ? forage(gameData, playerId, cast, key, forage)
                        : kickerObjects(gameData, playerId, cast, part, kicker);
            }
            case BUYBACK -> {
                return part.cost() instanceof BuybackEffect buyback
                        ? buybackObjects(gameData, playerId, cast, part, buyback) : null;
            }
            case IMPOSED -> {
                return imposedSacrifice(gameData, playerId, face, key);
            }
            case CASUALTY -> {
                return part.cost() instanceof CasualtyCost casualty
                        ? casualty(gameData, playerId, key, casualty, casualty.minimumPower(), face) : null;
            }
            case PERMISSION, ALTERNATIVE -> {
                return castingCostObjects(gameData, playerId, cast, part);
            }
            default -> {
            }
        }
        if (part.cost() instanceof SacrificeCreaturesForCostReductionEffect reduction) {
            return reductionSacrifice(gameData, playerId, cast, key, reduction);
        }
        if (part.cost() instanceof RemoveCountersForCostReductionEffect reduction) {
            return reductionCounter(gameData, playerId, cast, part, reduction);
        }
        if (!(part.cost() instanceof CostEffect cost)) {
            return null;
        }
        return switch (cost) {
            case EscalateCost escalate -> escalateObjects(gameData, playerId, cast, key, escalate);
            case ForageCost forage -> forage(gameData, playerId, cast, key, forage);
            case DelveCost ignored -> delve(gameData, playerId, cast, key);
            case RevealCardFromHandCost reveal -> reveal(gameData, playerId, face, key, reveal);
            case BeholdCost behold when behold.chosenCreatureType() && cast.request().beholdChosenSubtype() == null ->
                    creatureTypes(key, behold.optional(), beholdCreatureTypes(gameData, playerId,
                            cast.physicalCard().getId(), behold.count()), (behold.optional() ? "You may choose"
                            : "Choose") + " a creature type and behold " + behold.count()
                            + " creatures of that type to cast " + face.getName() + ".");
            default -> {
                if (CastAnnouncer.asksChosenObjects(face, cost)) {
                    yield choosingCost(gameData, playerId, cast, key, cost);
                }
                if (CastAnnouncer.asksCards(cost, key.choosesAlternative())) {
                    yield cardCost(gameData, playerId, cast, key, part.action(), cost);
                }
                if (CastAnnouncer.asksPermanents(face, cost)) {
                    yield permanentCost(gameData, playerId, cast, key, part.action(), cost);
                }
                yield singleObject(gameData, playerId, face, key, cost);
            }
        };
    }

    /**
     * The permanents {@code cost}, an additional cost of the cast keyed {@code key} that the costs step asks
     * ({@link CastAnnouncer#asksPermanents}), takes: those that could pay it, an exact count of them, any number (at
     * least as many creatures tapped to pay for {1} each as its caster's mana leaves unpaid, CR 601.2h), half the
     * permanents its filter matches rounded up, or none for a cost that may be declined.
     */
    public CostCandidates permanentCost(GameData gameData, UUID playerId, Cast cast, CostKey key, CostAction action,
                                        CostEffect cost) {
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
        String to = " to cast " + cast.face().getName() + ".";
        return switch (cost) {
            case SacrificePermanentCost sacrifice when sacrifice.halfForm() -> {
                int required = sacrifice.halfOf((int) gameData.playerBattlefields.getOrDefault(playerId, List.of())
                        .stream().filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData,
                                permanent, sacrifice.filter())).count());
                yield CostCandidates.ofPermanents(key, action, candidates, required, required,
                        "Choose " + required + " " + permanents(sacrifice.description()) + " to sacrifice" + to);
            }
            case SacrificePermanentCost sacrifice when EffectResolution.sacrificeSetsTargets(cast.face(), sacrifice) ->
                    CostCandidates.ofPermanents(key, action, candidates, cast.request().xValue(),
                            cast.request().xValue(), "Choose " + cast.request().xValue() + " "
                                    + permanents(sacrifice.description()) + " to sacrifice" + to);
            case SacrificePermanentCost sacrifice when sacrifice.anyNumberForm() -> CostCandidates.ofPermanents(key,
                    action, candidates, 0, sacrifice.count(), "Choose any number of "
                            + permanents(sacrifice.description()) + " to sacrifice" + to);
            case SacrificePermanentCost sacrifice when sacrifice.optional() -> CostCandidates.ofPermanents(key, action,
                    candidates, 0, 1, "You may choose " + permanent(sacrifice.description()) + " to sacrifice" + to);
            case SacrificePermanentCost sacrifice -> CostCandidates.ofPermanents(key, action, candidates,
                    sacrifice.count(), sacrifice.count(), "Choose " + sacrifice.count() + " "
                            + permanents(sacrifice.description()) + " to sacrifice" + to);
            case TapMultiplePermanentsCost tap -> {
                int count = ((Fixed) tap.count()).value();
                yield CostCandidates.ofPermanents(key, action, candidates, count, count, "Choose " + count
                        + " untapped " + (count == 1 ? "permanent" : "permanents") + " to tap" + to);
            }
            case TapAnyNumberOfPermanentsCost ignored -> CostCandidates.ofPermanents(key, action, candidates, 0,
                    Integer.MAX_VALUE, "Choose any number of untapped permanents to tap" + to);
            case TapCreaturesForManaCost ignored -> CostCandidates.ofPermanents(key, action, candidates,
                    leastGenericReduction(gameData, playerId, cast, candidates.size()), Integer.MAX_VALUE,
                    "Choose untapped creatures to tap, each paying for {1}" + to);
            case ReturnPermanentToHandCost returned when returned.anyNumber() -> CostCandidates.ofPermanents(key,
                    action, candidates, 0, Integer.MAX_VALUE,
                    "Choose any number of permanents to return to their owner's hand" + to);
            case ReturnPermanentToHandCost ignored -> CostCandidates.ofPermanents(key, action, candidates, 1, 1,
                    "Choose a permanent to return to its owner's hand" + to);
            case PutCounterOnControlledCreatureCost counters -> CostCandidates.ofPermanents(key, action, candidates,
                    counters.optional() ? 0 : 1, 1, (counters.optional() ? "You may choose" : "Choose")
                            + " a creature you control to put the counters on" + to);
            case ExilePermanentCost exile -> CostCandidates.ofPermanents(key, action, candidates, 1, 1,
                    "Choose " + permanent(exile.description()) + " to exile" + to);
            default -> throw new IllegalStateException("No permanents to ask for " + cost);
        };
    }

    /**
     * The cards {@code cost}, an additional cost of the cast keyed {@code key} that the costs step asks
     * ({@link CastAnnouncer#asksCards}), takes, or {@code null} when it takes none: an exact number of graveyard
     * cards; X of them, X announced by now (CR 107.3a); any number up to its bound, at least as many as its caster's
     * mana leaves unpaid at the reduction each gives (CR 601.2h); evidence of the total mana value it names, or of its
     * targets' (CR 701.59a), which optional evidence may decline; N or X hand cards to discard, a random discard naming
     * none; any number of hand cards to exile, at least as many as the mana leaves unpaid; a card revealed. A graveyard cost that
     * applies only to a cast from a graveyard applies to no other.
     */
    public CostCandidates cardCost(GameData gameData, UUID playerId, Cast cast, CostKey key, CostAction action,
                                   CostEffect cost) {
        Card physicalCard = cast.physicalCard();
        CastRequest request = cast.request();
        List<Card> candidates = additionalSpellCostService.costCardCandidates(gameData, playerId,
                physicalCard.getId(), cost);
        String to = " to cast " + cast.face().getName() + ".";
        int x = CastAnnouncer.announcedX(physicalCard, cast.face(), request);
        return switch (cost) {
            case ExileCardsFromGraveyardCost exile when exile.onlyFromGraveyard() && cast.zone() != Zone.GRAVEYARD ->
                    null;
            case ExileCardsFromGraveyardCost exile when exile.xForm() -> CostCandidates.ofCards(key, action,
                    Zone.GRAVEYARD, candidates, x, x, "Choose " + x + " " + cards(x) + " to exile from your graveyard"
                            + to);
            case ExileCardsFromGraveyardCost exile when exile.anyNumberForm() -> {
                int least = leastCardsReducing(gameData, playerId, cast,
                        Math.min(exile.maxCards(), candidates.size()), exile.genericReductionPerCard());
                yield CostCandidates.ofCards(key, action, Zone.GRAVEYARD, candidates, least, exile.maxCards(),
                        (least > 0 ? "Choose at least " + least : "You may choose")
                                + " cards to exile from your graveyard, each reducing the cost by {"
                                + exile.genericReductionPerCard() + "}" + to)
                        .withReduction(cardReduction(gameData, playerId, cast, exile.genericReductionPerCard()));
            }
            case ExileCardsFromGraveyardCost exile -> CostCandidates.ofCards(key, action, Zone.GRAVEYARD, candidates,
                    exile.count(), exile.count(), "Choose " + exile.count() + " " + cards(exile.count())
                            + " to exile from your graveyard" + to);
            case CollectEvidenceCost evidence -> {
                int total = additionalSpellCostService.resolveCollectEvidenceMinimumManaValue(gameData, evidence,
                        request.targetId(), request.targetIds());
                yield new CostCandidates(key, action, List.of(), candidates, Zone.GRAVEYARD, List.of(), List.of(),
                        evidence.optional() || total == 0 ? 0 : 1, Integer.MAX_VALUE, 0, total,
                        (evidence.optional() ? "You may collect evidence " : "Collect evidence ") + total
                                + ": choose cards with total mana value " + total
                                + " or greater to exile from your graveyard" + to);
            }
            case DiscardCardTypeCost discard -> CostCandidates.ofCards(key, action, Zone.HAND, candidates,
                    discard.count(), discard.count(), "Choose " + discard.count() + " " + cards(discard.count())
                            + " to discard" + to);
            case DiscardXCardsCost discard when discard.randomSelection() -> null;
            case DiscardXCardsCost ignored -> CostCandidates.ofCards(key, action, Zone.HAND, candidates, x, x,
                    "Choose " + x + " " + cards(x) + " to discard" + to);
            case ExileCardFromHandCost exile -> {
                int least = leastCardsReducing(gameData, playerId, cast, candidates.size(),
                        exile.genericReductionPerCard());
                yield CostCandidates.ofCards(key, action, Zone.HAND, candidates, least, Integer.MAX_VALUE,
                        (least > 0 ? "Choose at least " + least : "You may choose")
                                + " cards to exile from your hand, each reducing the cost by {"
                                + exile.genericReductionPerCard() + "}" + to)
                        .withReduction(cardReduction(gameData, playerId, cast, exile.genericReductionPerCard()));
            }
            case RevealCardFromHandCost reveal -> reveal(gameData, playerId, cast.face(), key, reveal);
            default -> null;
        };
    }

    /**
     * The cards the payments of a repeatable additional cost the cast announced take, {@code part}: as many graveyard
     * cards to exile, or hand cards to discard, as each payment takes times its payments (CR 702.157a).
     */
    public CostCandidates repeatedCards(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part) {
        boolean graveyard = part.graveyardCards() != Takes.NONE;
        UUID castCardId = cast.physicalCard().getId();
        List<Card> candidates = (graveyard ? gameData.playerGraveyards : gameData.playerHands)
                .getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(castCardId)).toList();
        int count = part.count();
        return CostCandidates.ofCards(part.key(), part.action(), graveyard ? Zone.GRAVEYARD : Zone.HAND, candidates,
                count, count, "Choose " + count + " " + cards(count) + " to " + (graveyard
                        ? "exile from your graveyard" : "discard") + " to cast " + cast.face().getName() + ".");
    }

    /**
     * The objects {@code part}, a cost of the permission the cast is made through ({@link CastCosts#permissionCosts})
     * or of the alternative cost it pays ({@link CastCosts#alternativeCostParts}), takes (CR 601.2b, 601.2h), none of
     * them one the cast names for another cost: N or X, X announced by now (CR 107.3a), permanents to sacrifice, tap,
     * return, or exile; for a sneak an attacker that attacks something (CR 702.190a); up to one creature harmonize
     * taps, of enough power when the cost can't be paid without it (CR 702.180a); the permanent the next counter is
     * removed from; N, X or the one hand card to discard, a land card for retrace (CR 702.81a); N, X or any number of
     * graveyard cards to exile, with the card types they must have; or a forage's objects (CR 701.61a). An alternative
     * cost may also take hand cards to exile or one to reveal, one graveyard card to exile, evidence (CR 701.59a), or
     * the artifacts and creatures a waterbend taps (CR 701.67a). A sacrifice that reduces the total cost (emerge,
     * offering) takes only permanents that leave a cost the caster's mana and mana abilities could pay (CR 601.2h).
     */
    public CostCandidates castingCostObjects(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part) {
        CostKey key = part.key();
        int x = CastAnnouncer.announcedX(cast.physicalCard(), cast.face(), cast.request());
        return switch (part.cost()) {
            case SacrificePermanentCost sacrifice -> costPermanents(gameData, playerId, cast, part, sacrifice,
                    sacrifice.xForm() ? x : sacrifice.count(), "to sacrifice",
                    permanent -> payableWithSacrifice(gameData, playerId, cast, key, permanent));
            case TapMultiplePermanentsCost tap -> costPermanents(gameData, playerId, cast, part, tap,
                    tap.fixedCount(), "to tap", permanent -> true);
            case ReturnPermanentToHandCost returned -> costPermanents(gameData, playerId, cast, part, returned,
                    returned.count(), "to return to its owner's hand",
                    permanent -> !sneaks(gameData, playerId, cast) || permanent.getAttackTarget() != null);
            case ExilePermanentCost exile -> costPermanents(gameData, playerId, cast, part, exile, 1, "to exile",
                    permanent -> true);
            case RemoveXCountersFromControlledPermanentsCastingCost ignored ->
                    counterRemoval(gameData, playerId, cast, part, x);
            case RemoveCountersFromControlledCreaturesCastingCost removal ->
                    counterRemoval(gameData, playerId, cast, part, removal.count());
            case CastCosts.CounterRemoval removal -> counterRemoval(gameData, playerId, cast, part, removal.count());
            case CastCosts.HarmonizeTap ignored -> harmonize(gameData, playerId, cast, part);
            case DiscardCardCastingCost discard -> costHandCards(gameData, playerId, cast, part, discard.count(),
                    "to discard", card -> matchesCard(gameData, card, discard.predicate()));
            case DiscardXCardsCastingCost discard -> costHandCards(gameData, playerId, cast, part, x,
                    "to discard", card -> matchesCard(gameData, card, discard.predicate()));
            case CastCosts.PermissionDiscard discard -> costHandCards(gameData, playerId, cast, part, 1,
                    "to discard", card -> matchesCard(gameData, card,
                            discard.landCard() ? new CardTypePredicate(CardType.LAND) : null));
            case ExileXCardsFromGraveyardCastingCost exile -> costGraveyardCards(gameData, playerId, cast, part, x, x,
                    0, exile.predicate());
            case ExileNCardsFromGraveyardCastingCost exile -> costGraveyardCards(gameData, playerId, cast, part,
                    exile.count(), exile.anyNumber() ? Integer.MAX_VALUE : exile.count(), exile.minCardTypes(),
                    exile.predicate());
            case CastCosts.EscapeExile escape -> costGraveyardCards(gameData, playerId, cast, part, escape.count(),
                    escape.count(), 0, null);
            case CastCosts.Forage ignored -> forage(gameData, playerId, cast, key, new ForageCost());
            case ExileCardsFromHandCastingCost exile -> costHandCards(gameData, playerId, cast, part, exile.count(),
                    "to exile from your hand", card -> (exile.predicate() == null || castingCostService
                            .matchesExileFromHandCostCard(gameData, card, exile.predicate()))
                            && (!exile.manaValueEqualsX() || cast.request().isOpen(CastStep.X)
                            || gameData.manaValueOf(card) == x));
            case RevealCardsFromHandCastingCost reveal -> costHandCards(gameData, playerId, cast, part, 1,
                    "to reveal from your hand", card -> matchesCard(gameData, card, reveal.predicate()));
            case ExileCardFromGraveyardCastingCost exile -> costGraveyardCards(gameData, playerId, cast, part, 1, 1, 0,
                    exile.predicate());
            case CollectEvidenceCost evidence -> cardCost(gameData, playerId, cast, key, part.action(), evidence);
            case HandAlternativeCost waterbend when waterbend.source() == HandAlternativeCost.Source.EXILE_WATERBEND ->
                    waterbendAlternative(gameData, playerId, cast, part);
            default -> null;
        };
    }

    /**
     * The untapped artifacts and creatures a waterbend paid rather than the mana cost may tap (CR 701.67a): up to one
     * for each generic mana of that cost, at least as many as the caster's mana leaves unpaid (CR 601.2h).
     */
    private CostCandidates waterbendAlternative(GameData gameData, UUID playerId, Cast cast,
                                                CastCosts.PayableCost part) {
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                WaterbendCost.x());
        int most = Math.min(candidates.size(), gameData.manaValueOf(cast.face()));
        int least = leastGenericReduction(gameData, playerId, cast, most);
        return CostCandidates.ofPermanents(part.key(), part.action(), candidates, least, most,
                (least > 0 ? "Choose " + least + " to " + most : "You may choose up to " + most)
                        + " untapped artifacts and creatures to tap for the waterbend cost of "
                        + cast.face().getName() + ".");
    }

    /**
     * Whether the total cost of {@code cast} could be paid once {@code permanent} is the one sacrificed for the
     * alternative cost keyed {@code key}, whose mana value or mana cost reduces it (emerge, CR 702.119a; offering);
     * true for a sacrifice that reduces nothing.
     */
    private boolean payableWithSacrifice(GameData gameData, UUID playerId, Cast cast, CostKey key,
                                         Permanent permanent) {
        AlternateHandCast alternative = key.group() != CostKey.Group.ALTERNATIVE || cast.alternative() == null ? null
                : cast.alternative().cast();
        return alternative == null || !alternative.reduceManaBySacrificedManaValue()
                && !alternative.reduceManaBySacrificedManaCost()
                || totalPayable(gameData, playerId, cast.with(cast.request().toBuilder()
                .pay(CostPayment.permanent(key, permanent.getId())).build()), "", 0);
    }

    /** Whether the cast pays a sneak cost: its graveyard permission's, or the alternative cost it pays (CR 702.190a). */
    private static boolean sneaks(GameData gameData, UUID playerId, Cast cast) {
        return cast.alternative() != null && cast.alternative().cast().sneak()
                || gameData.castSourceOf(playerId) instanceof CastSource.Graveyard graveyard
                && graveyard.grant() instanceof CastSpellsFromGraveyardPermission permission && permission.sneak();
    }

    private boolean matches(GameData gameData, UUID playerId, Permanent permanent, PermanentPredicate filter) {
        return predicateEvaluationService.matchesPermanentPredicate(permanent, filter,
                FilterContext.of(gameData).withSourceControllerId(playerId));
    }

    /** {@code playerId}'s permanents that {@code fits} accepts and {@code cast} names for no cost but {@code key}. */
    private static List<Permanent> permanentsForNoOther(GameData gameData, UUID playerId, Cast cast, CostKey key,
                                                        Predicate<Permanent> fits) {
        Set<UUID> named = cast.request().costPayments().stream().filter(payment -> !payment.key().equals(key))
                .flatMap(payment -> payment.permanentIds().stream()).collect(Collectors.toSet());
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !named.contains(permanent.getId())).filter(fits).toList();
    }

    /**
     * The cards of {@code zoneCards}, a graveyard, without the card cast that {@code request} names, by
     * {@code indices}, for no cost but {@code key}: a card pays only one of a spell's costs (CR 601.2h).
     */
    private static List<Card> cardsNamedForNoOther(List<Card> zoneCards, UUID castCardId, CastRequest request,
                                                   CostKey key, Function<CostPayment, List<Integer>> indices) {
        List<Card> cards = zoneCards.stream().filter(card -> !card.getId().equals(castCardId)).toList();
        return namedForNoOther(cards, request, key, indices);
    }

    /**
     * {@code playerId}'s hand without the card {@code castCardId} being cast and the cards {@code request} names for
     * another cost than {@code key}: a payment's index counts the card being cast when that is a cast from hand, and
     * leaves out one an effect casts from there.
     */
    static List<Card> handCardsForNoOther(GameData gameData, UUID playerId, UUID castCardId, CastRequest request,
                                          CostKey key) {
        return namedForNoOther(countedHandCards(gameData, playerId, castCardId), request, key,
                CostPayment::handCardIndices).stream().filter(card -> !card.getId().equals(castCardId)).toList();
    }

    /** The cards of {@code playerId}'s hand in the order a payment's hand index counts them for the cast in progress. */
    static List<Card> countedHandCards(GameData gameData, UUID playerId, UUID castCardId) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        return gameData.castSourceOf(playerId) == null ? hand
                : hand.stream().filter(card -> !card.getId().equals(castCardId)).toList();
    }

    private static List<Card> namedForNoOther(List<Card> cards, CastRequest request, CostKey key,
                                              Function<CostPayment, List<Integer>> indices) {
        Set<Integer> named = request.costPayments().stream().filter(payment -> !payment.key().equals(key))
                .flatMap(payment -> indices.apply(payment).stream()).collect(Collectors.toSet());
        return IntStream.range(0, cards.size()).filter(index -> !named.contains(index)).mapToObj(cards::get).toList();
    }

    /** {@code count} of the permanents {@code cost} may take that {@code fits} accepts, none named for another cost. */
    private CostCandidates costPermanents(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                          CostEffect cost, int count, String toDo, Predicate<Permanent> fits) {
        Set<UUID> payable = new HashSet<>(additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost));
        List<UUID> candidates = permanentsForNoOther(gameData, playerId, cast, part.key(),
                permanent -> payable.contains(permanent.getId()) && fits.test(permanent)).stream()
                .map(Permanent::getId).toList();
        return CostCandidates.ofPermanents(part.key(), part.action(), candidates, count, count, "Choose "
                + (count == 1 ? "a permanent" : count + " permanents") + " " + toDo + " to cast "
                + cast.face().getName() + ".");
    }

    private boolean matchesCard(GameData gameData, Card card, CardPredicate predicate) {
        return predicate == null
                || predicateEvaluationService.matchesCardPredicate(card, predicate, card.getId(), gameData);
    }

    private CostCandidates costHandCards(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                         int count, String toDo, Predicate<Card> fits) {
        List<Card> candidates = handCardsForNoOther(gameData, playerId, cast.physicalCard().getId(), cast.request(),
                part.key()).stream().filter(fits).toList();
        return CostCandidates.ofCards(part.key(), part.action(), Zone.HAND, candidates, count, count, "Choose "
                + (count == 1 ? "a card" : count + " cards") + " " + toDo + " to cast " + cast.face().getName() + ".");
    }

    private CostCandidates costGraveyardCards(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                              int minimum, int maximum, int minimumCardTypes,
                                              CardPredicate predicate) {
        List<Card> candidates = cardsNamedForNoOther(gameData.playerGraveyards.getOrDefault(playerId, List.of()),
                cast.physicalCard().getId(), cast.request(), part.key(), CostPayment::graveyardCardIndices).stream()
                .filter(card -> matchesCard(gameData, card, predicate)).toList();
        String number = maximum == minimum ? minimum + " " + cards(minimum) : "any number of cards";
        return new CostCandidates(part.key(), part.action(), List.of(), candidates, Zone.GRAVEYARD, List.of(),
                List.of(), minimum, maximum, 0, null, minimumCardTypes, "Choose " + number
                + (minimumCardTypes > 0 ? " with " + minimumCardTypes + " or more card types among them" : "")
                + " to exile from your graveyard to cast " + cast.face().getName() + ".");
    }

    /**
     * Up to one untapped creature harmonize taps (CR 702.180a), whose power its total cost is reduced by: any when
     * the caster's mana and mana abilities could pay the cost without one, else one whose power leaves a cost they
     * could pay (CR 601.2h).
     */
    private CostCandidates harmonize(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part) {
        List<Permanent> creatures = harmonizeCreatures(gameData, playerId, cast, part.key());
        int greatest = greatestPower(gameData, creatures);
        int needed = leastGenericReduction(gameData, playerId, cast, greatest);
        List<UUID> candidates = creatures.stream().filter(creature -> needed == 0
                || gameQueryService.getEffectivePower(gameData, creature) >= needed).map(Permanent::getId).toList();
        return CostCandidates.ofPermanents(part.key(), part.action(), candidates, needed == 0 ? 0 : 1, 1,
                (needed == 0 ? "You may choose" : "Choose") + " an untapped creature to tap, reducing the cost of "
                        + cast.face().getName() + " by its power.");
    }

    private List<Permanent> harmonizeCreatures(GameData gameData, UUID playerId, Cast cast, CostKey key) {
        return permanentsForNoOther(gameData, playerId, cast, key, permanent -> !permanent.isTapped()
                && gameQueryService.isCreature(gameData, permanent)
                && !gameQueryService.cantBeChosen(gameData, permanent));
    }

    private int greatestPower(GameData gameData, List<Permanent> creatures) {
        return creatures.stream().mapToInt(creature -> gameQueryService.getEffectivePower(gameData, creature)).max()
                .stream().map(power -> Math.max(0, power)).findFirst().orElse(0);
    }

    /**
     * The bounds the costs {@code parts} of the permission {@code cast} is made through set on its X: the objects an X
     * cost could take, and at least 1 where the cost says X can't be 0; {@code null} when none of them has X. A
     * harmonize's creature reduces the cost once X is announced, so it lets X go beyond the mana
     * ({@link #harmonizeReduction}).
     */
    CastAnnouncer.XBounds permissionX(GameData gameData, UUID playerId, Cast cast, List<CastCosts.PayableCost> parts) {
        CastAnnouncer.XBounds bounds = null;
        for (CastCosts.PayableCost part : parts) {
            int minimum = part.cost() instanceof RemoveXCountersFromControlledPermanentsCastingCost ? 1 : 0;
            int most = switch (part.cost()) {
                case SacrificePermanentCost sacrifice when sacrifice.xForm() ->
                        castingCostObjects(gameData, playerId, cast, part).available();
                case DiscardXCardsCastingCost ignored -> castingCostObjects(gameData, playerId, cast, part).available();
                case ExileXCardsFromGraveyardCastingCost ignored ->
                        castingCostObjects(gameData, playerId, cast, part).available();
                case RemoveXCountersFromControlledPermanentsCastingCost ignored ->
                        removableCounters(gameData, playerId, cast, part).values().stream()
                                .mapToInt(Integer::intValue).sum();
                default -> -1;
            };
            if (most >= 0) {
                CastAnnouncer.XBounds own = new CastAnnouncer.XBounds(minimum, most, false);
                bounds = bounds == null ? own : bounds.within(own);
            }
        }
        return bounds;
    }

    /** The most a creature tapped for a harmonize among {@code parts} could reduce the total cost of {@code cast} by. */
    int harmonizeReduction(GameData gameData, UUID playerId, Cast cast, List<CastCosts.PayableCost> parts) {
        return parts.stream().filter(part -> part.cost() instanceof CastCosts.HarmonizeTap).findFirst()
                .map(part -> greatestPower(gameData, harmonizeCreatures(gameData, playerId, cast, part.key())))
                .orElse(0);
    }

    /**
     * The most the hand cards an additional cost of {@code cast} lets its caster exile, each reducing the cost, could
     * take off its total cost: they are chosen once X is announced, so they let X go beyond the mana (the March cycle).
     */
    int handExileReduction(GameData gameData, UUID playerId, Cast cast) {
        return additionalSpellCostService.maximumHandExileReduction(gameData, playerId, cast.face(),
                cast.physicalCard().getId());
    }

    /** How many counters the cost {@code part} removes in all, X announced by now; 0 for a cost that removes none. */
    static int countersRemoved(Cast cast, CastCosts.PayableCost part) {
        return switch (part.cost()) {
            case RemoveXCountersFromControlledPermanentsCastingCost ignored ->
                    CastAnnouncer.announcedX(cast.physicalCard(), cast.face(), cast.request());
            case RemoveCountersFromControlledCreaturesCastingCost removal -> removal.count();
            case CastCosts.CounterRemoval removal -> removal.count();
            default -> 0;
        };
    }

    /**
     * How many counters the counter-removal cost {@code part} may still take from each permanent of {@code playerId},
     * those {@code cast} names for it already taken off.
     */
    Map<UUID, Integer> removableCounters(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part) {
        List<UUID> chosen = cast.request().payment(part.key()).permanentIds();
        Map<UUID, Integer> removable = new LinkedHashMap<>();
        for (Permanent permanent : permanentsForNoOther(gameData, playerId, cast, part.key(), ignored -> true)) {
            int counters = switch (part.cost()) {
                case RemoveXCountersFromControlledPermanentsCastingCost removal
                        when removal.permanentPredicate() == null
                        || matches(gameData, playerId, permanent, removal.permanentPredicate()) ->
                        additionalSpellCostService.removableCostCounters(gameData, permanent, removal.counterType());
                case RemoveCountersFromControlledCreaturesCastingCost removal
                        when gameQueryService.isCreature(gameData, permanent) ->
                        additionalSpellCostService.removableCostCounters(gameData, permanent, removal.counterType());
                case CastCosts.CounterRemoval ignored when gameQueryService.isCreature(gameData, permanent) ->
                        additionalSpellCostService.removableCostCounters(gameData, permanent, null);
                case RemoveCountersForCostReductionEffect removal when gameQueryService.isCreature(gameData,
                        permanent) ->
                        additionalSpellCostService.removableCostCounters(gameData, permanent, removal.counterType());
                default -> 0;
            } - (int) chosen.stream().filter(permanent.getId()::equals).count();
            if (counters > 0) {
                removable.put(permanent.getId(), counters);
            }
        }
        return removable;
    }

    /** The permanent the next of the {@code count} counters {@code part} removes comes from. */
    private CostCandidates counterRemoval(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                          int count) {
        int next = cast.request().payment(part.key()).permanentIds().size() + 1;
        int asked = next <= count ? 1 : 0;
        return CostCandidates.ofPermanents(part.key(), part.action(),
                List.copyOf(removableCounters(gameData, playerId, cast, part).keySet()), asked, asked,
                "Choose a permanent to remove a counter from to cast " + cast.face().getName()
                        + (count > 1 ? " (" + next + " of " + count + ")." : "."));
    }

    /** The cost of {@code kicker} that {@code part}, one of its parts, pays by what it does. */
    static CostEffect kickerCost(CastCosts.PayableCost part, KickerEffect kicker) {
        return CastPayability.nonManaKickerCosts(kicker).stream()
                .filter(candidate -> switch (part.action()) {
                    case SACRIFICE -> candidate instanceof SacrificePermanentCost;
                    case TAP -> candidate instanceof TapMultiplePermanentsCost;
                    case RETURN_TO_HAND -> candidate instanceof ReturnPermanentToHandCost;
                    case DISCARD -> candidate instanceof DiscardCardTypeCost;
                    case FORAGE -> candidate instanceof ForageCost;
                    default -> false;
                })
                .findFirst().orElseThrow(() -> new IllegalStateException("No kicker cost for " + part.label()));
    }

    /**
     * The objects {@code part}, a cost of the kicker the cast pays other than a forage, takes (CR 702.33a, 601.2h):
     * the permanents it sacrifices, the untapped permanent it taps or the permanent it returns to its owner's hand,
     * among those its caster controls that could pay it; or the card of their hand it discards.
     */
    public CostCandidates kickerObjects(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                        KickerEffect kicker) {
        String forKicker = " for the kicker of " + cast.face().getName() + ".";
        CostEffect cost = kickerCost(part, kicker);
        if (cost instanceof DiscardCardTypeCost discard) {
            List<Card> candidates = additionalSpellCostService.costCardCandidates(gameData, playerId,
                    cast.physicalCard().getId(), discard);
            return CostCandidates.ofCards(part.key(), part.action(), Zone.HAND, candidates, 1, 1,
                    "Choose a " + kicker.discardDescription() + " card to discard" + forKicker);
        }
        String prompt = switch (cost) {
            case SacrificePermanentCost ignored -> "Choose " + kicker.sacrificeDescription() + " to sacrifice"
                    + forKicker;
            case TapMultiplePermanentsCost ignored -> "Choose " + kicker.tapDescription() + " to tap" + forKicker;
            default -> "Choose " + kicker.returnDescription() + " to return to its owner's hand" + forKicker;
        };
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
        return CostCandidates.ofPermanents(part.key(), part.action(), candidates, part.count(), part.count(), prompt);
    }

    /**
     * The objects {@code part}, a cost of the buyback the cast pays, takes (CR 702.27a, 601.2h): the permanents it
     * sacrifices, among those its caster controls that could pay it, or the cards of their hand it discards.
     */
    public CostCandidates buybackObjects(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                         BuybackEffect buyback) {
        int count = part.count();
        String forBuyback = " for the buyback of " + cast.face().getName() + ".";
        if (part.action() == CostAction.DISCARD) {
            List<Card> candidates = additionalSpellCostService.costCardCandidates(gameData, playerId,
                    cast.physicalCard().getId(), new DiscardCardTypeCost(null, "card", count));
            return CostCandidates.ofCards(part.key(), part.action(), Zone.HAND, candidates, count, count,
                    "Choose " + (count == 1 ? "a card" : count + " cards") + " to discard" + forBuyback);
        }
        SacrificePermanentCost sacrifice = count > 1
                ? SacrificePermanentCost.of(count, buyback.sacrificePredicate(), buyback.sacrificeDescription())
                : new SacrificePermanentCost(buyback.sacrificePredicate(), buyback.sacrificeDescription());
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, sacrifice);
        return CostCandidates.ofPermanents(part.key(), part.action(), candidates, count, count,
                "Choose " + buyback.sacrificeDescription() + " to sacrifice" + forBuyback);
    }

    /**
     * The objects {@code escalate}, the escalate or entwine cost keyed {@code key}, takes for the modes the cast chose
     * (CR 702.42a, 702.120a, 601.2h): a card of its caster's hand to discard, a permanent to tap, or the permanents to
     * sacrifice, for each payment owed; {@code null} for a mana cost or when no payment is owed, which take none, as
     * while the cast's modes aren't chosen yet (CR 601.2b).
     */
    public CostCandidates escalateObjects(GameData gameData, UUID playerId, Cast cast, CostKey key,
                                          EscalateCost escalate) {
        if (cast.request().isOpen(CastStep.MODES)) {
            return null;
        }
        Card face = cast.face();
        int payments = additionalSpellCostService.escalatePayments(face, escalate,
                additionalSpellCostService.countChosenModes(face, cast.request().xValue()));
        if (payments == 0 || escalate.manaCost() != null) {
            return null;
        }
        String to = " to " + escalate.verb() + " " + face.getName() + ".";
        if (escalate.discards()) {
            return CostCandidates.ofCards(key, CostAction.DISCARD, Zone.HAND,
                    additionalSpellCostService.costCardCandidates(gameData, playerId, cast.physicalCard().getId(),
                            escalate.perModeCost()), payments, payments,
                    "Choose " + payments + " " + cards(payments) + " to discard" + to);
        }
        int required = escalate.permanentsPerPayment() * payments;
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                escalate.perModeCost());
        return CostCandidates.ofPermanents(key, escalate.sacrifices() ? CostAction.SACRIFICE : CostAction.TAP,
                candidates, required, required, "Choose " + required + " " + (required == 1 ? "permanent"
                        : "permanents") + " to " + (escalate.sacrifices() ? "sacrifice" : "tap") + to);
    }

    /**
     * The objects {@code forage}, keyed {@code key}, may take (CR 701.61a): one of the Foods its caster could
     * sacrifice ({@link CostCandidates#permanents}) or three cards of their graveyard ({@link CostCandidates#cards}),
     * one way alone; the bounds are the graveyard way's when they have no Food, and one Food's otherwise.
     */
    public CostCandidates forage(GameData gameData, UUID playerId, Cast cast, CostKey key, ForageCost forage) {
        List<UUID> foods = castPayability.foodCandidates(gameData, playerId, forage);
        List<Card> cards = additionalSpellCostService.costCardCandidates(gameData, playerId,
                cast.physicalCard().getId(), forage);
        int count = ForageCost.GRAVEYARD_CARD_COUNT;
        String to = " to forage for " + cast.face().getName() + ".";
        if (foods.isEmpty()) {
            return CostCandidates.ofCards(key, CostAction.FORAGE, Zone.GRAVEYARD, cards, count, count,
                    "Choose " + count + " cards to exile from your graveyard" + to);
        }
        if (cards.size() < count) {
            return CostCandidates.ofPermanents(key, CostAction.FORAGE, foods, 1, 1, "Choose a Food to sacrifice" + to);
        }
        return new CostCandidates(key, CostAction.FORAGE, foods, cards, Zone.GRAVEYARD, List.of(), List.of(), 1,
                count, 0, null, "Choose a Food to sacrifice, or " + count + " cards to exile from your graveyard"
                + to);
    }

    /**
     * What {@code cost}, an additional cost keyed {@code key} the costs step asks by what it chooses
     * ({@link CastAnnouncer#asksChosenObjects}), takes or chooses, or {@code null} when it asks nothing yet:
     * <ul>
     *   <li>casualty: a creature with the power it names, or X announced, or greater to sacrifice, or none
     *       (CR 702.153a);</li>
     *   <li>teamwork: untapped creatures with at least the total power it names to tap, or none (one at least when its
     *       payment chooses every mode or its target is legal only if it is paid);</li>
     *   <li>waterbend: up to as many untapped artifacts and creatures to tap as its generic mana, at least as many as
     *       the mana leaves unpaid (CR 701.67a, 701.67b, 601.2h), which may be more than it could tap;</li>
     *   <li>behold: the permanents and hand cards of its quality (CR 701.4a), as many as it beholds, or none for an
     *       optional one or one its caster pays mana for instead, which needs that mana; for a behold of a creature
     *       type chosen, of the type the cast chose, {@code null} before it chose one; a behold paid only by a
     *       flashback cast asks nothing of a cast from anywhere else;</li>
     *   <li>a creature its caster controls or a creature card revealed from their hand;</li>
     *   <li>a creature they control to put the counters on.</li>
     * </ul>
     */
    public CostCandidates choosingCost(GameData gameData, UUID playerId, Cast cast, CostKey key, CostEffect cost) {
        Card face = cast.face();
        Card physicalCard = cast.physicalCard();
        CastRequest request = cast.request();
        String to = " to cast " + face.getName() + ".";
        boolean allModesCost = cost.equals(CastAnnouncer.allModesCost(face));
        return switch (cost) {
            case CasualtyCost casualty -> casualty(gameData, playerId, key, casualty,
                    casualty.powerAtLeastChosenX() ? CastAnnouncer.announcedX(physicalCard, face, request)
                            : casualty.minimumPower(), face);
            case TeamworkCost teamwork -> {
                boolean mustPay = allModesCost || castTargetSupport.needsTeamwork(gameData, face,
                        face.getCastingCostsAndSpellEffects(), playerId,
                        CastAnnouncer.announcedX(physicalCard, face, request), request.targetId());
                yield new CostCandidates(key, CostAction.TAP,
                        additionalSpellCostService.costPermanentCandidates(gameData, playerId, teamwork), List.of(),
                        null, List.of(), List.of(), mustPay ? 1 : 0, Integer.MAX_VALUE, teamwork.requiredPower(), null,
                        (mustPay ? "Choose" : "You may choose") + " untapped creatures with total power "
                                + teamwork.requiredPower() + " or greater to tap for teamwork" + to);
            }
            case WaterbendCost waterbend -> {
                int amount = waterbend.effectiveAmount(CastAnnouncer.announcedX(physicalCard, face, request));
                List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        waterbend);
                int most = Math.min(amount, candidates.size());
                int least = reductionNeeded(gameData, playerId, cast, "{" + amount + "}", most);
                yield CostCandidates.ofPermanents(key, CostAction.TAP, candidates, least, most,
                        "Choose up to " + most + " untapped artifacts and creatures to tap, each paying for {1} of "
                                + "waterbend {" + amount + "}, to cast " + face.getName() + ".");
            }
            case BeholdCost behold when behold.chosenCreatureType() -> {
                CardSubtype type = request.beholdChosenSubtype();
                if (type == null) {
                    yield null;
                }
                List<UUID> candidates = additionalSpellCostService.creatureBeholdCandidates(gameData, playerId,
                        physicalCard.getId(), type);
                List<UUID> permanents = candidates.stream()
                        .filter(id -> gameQueryService.findPermanentById(gameData, id) != null).toList();
                yield new CostCandidates(key, CostAction.BEHOLD, permanents, handCards(gameData, playerId,
                        candidates.stream().filter(id -> !permanents.contains(id)).toList()), Zone.HAND, List.of(),
                        List.of(), behold.count(), behold.count(), 0, null, "Choose " + behold.count() + " "
                        + type.name() + " creatures you control or creature cards in your hand to behold" + to);
            }
            case BeholdCost behold -> {
                if (!behold.optional() && cast.zone() != Zone.GRAVEYARD) {
                    // A behold paid only as part of flashback's cost (CR 702.34a).
                    yield null;
                }
                List<UUID> permanents = additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                        behold);
                List<Card> cards = additionalSpellCostService.costCardCandidates(gameData, playerId,
                        physicalCard.getId(), behold);
                boolean mayDecline = behold.optional() && (behold.alternativeManaCost() == null
                        || manaSidePayable(gameData, playerId, cast.zone(), physicalCard, face, request,
                        new PayManaCost(behold.alternativeManaCost())));
                String subtype = behold.subtype().name();
                yield new CostCandidates(key, CostAction.BEHOLD, permanents, cards, Zone.HAND, List.of(), List.of(),
                        mayDecline ? 0 : behold.count(), behold.count(), 0, null,
                        (mayDecline ? "You may choose " : "Choose ") + behold.count() + " " + subtype
                                + (behold.count() == 1 ? " permanent or card" : " permanents or cards")
                                + " you control or hold to behold"
                                + (behold.alternativeManaCost() != null ? ", or pay " + behold.alternativeManaCost()
                                : "") + to);
            }
            case ChooseCreatureOrRevealCreatureCardCost reveal -> new CostCandidates(key, CostAction.BEHOLD,
                    additionalSpellCostService.costPermanentCandidates(gameData, playerId, reveal),
                    additionalSpellCostService.costCardCandidates(gameData, playerId, physicalCard.getId(), reveal),
                    Zone.HAND, List.of(), List.of(), 1, 1, 0, null,
                    "Choose a creature you control or a creature card in your hand to reveal" + to);
            case PutCounterOnControlledCreatureCost counters -> CostCandidates.ofPermanents(key,
                    CostAction.PUT_COUNTERS, additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                            counters), 1, 1, "Choose a creature you control to put the counters on" + to);
            default -> null;
        };
    }

    /**
     * The creature a casualty keyed {@code key} may sacrifice: one of power {@code power} or greater its caster could
     * sacrifice, or none (CR 702.153a).
     */
    private CostCandidates casualty(GameData gameData, UUID playerId, CostKey key, CasualtyCost casualty, int power,
                                    Card face) {
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, casualty)
                .stream().filter(id -> totalPower(gameData, List.of(id)) >= power).toList();
        return CostCandidates.ofPermanents(key, CostAction.SACRIFICE, candidates, 0, 1,
                "You may choose a creature with power " + power + " or greater to sacrifice for casualty to cast "
                        + face.getName() + ".");
    }

    /**
     * The objects {@code cost}, keyed {@code key}, chooses without taking: a creature its caster controls or a warped
     * creature card they own in exile, or a card an opponent owns in exile it puts into that player's graveyard; one
     * of them.
     */
    public CostCandidates chosenObject(GameData gameData, UUID playerId, Card face, CostKey key, CostEffect cost) {
        List<UUID> permanents = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
        List<UUID> exiled = additionalSpellCostService.costExiledCardCandidates(gameData, playerId, cost);
        boolean warped = cost instanceof ChooseCreatureOrWarpedCardCost;
        String prompt = warped
                ? "Choose a creature you control or a warped creature card you own in exile to cast " + face.getName()
                + "."
                : "Choose a card an opponent owns in exile to put into its owner's graveyard to cast " + face.getName()
                + ".";
        return new CostCandidates(key, warped ? CostAction.BEHOLD : CostAction.EXILE_FROM_GRAVEYARD, permanents,
                List.of(), null, exiled, List.of(), 1, 1, 0, null, prompt);
    }

    /**
     * The choices {@code cast}'s additional costs make that take no object and have no part of their own
     * ({@link CastCosts#additionalCostParts}), in the order of its costs, each keyed by its cost's position: the
     * creature type "choose a creature type" names, until the cast chose one; and the creature or warped creature card
     * (or the card an opponent owns in exile) a cost chooses, until the cast chose one ({@link #chosenObject}).
     */
    public List<CostCandidates> costChoices(GameData gameData, UUID playerId, Cast cast) {
        Card face = cast.face();
        CastRequest request = cast.request();
        List<CostCandidates> choices = new ArrayList<>();
        List<CostEffect> costs = face.getCastingCosts();
        for (int position = 0; position < costs.size(); position++) {
            CostEffect cost = costs.get(position);
            CostKey key = CostKey.additional(position);
            if (cost instanceof ChooseCreatureTypeCost && request.beholdChosenSubtype() == null) {
                choices.add(creatureTypes(key, false, creatureTypesByCount(gameData),
                        "Choose a creature type to cast " + face.getName() + "."));
            }
            if ((cost instanceof ChooseCreatureOrWarpedCardCost
                    || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost)
                    && request.chosenAdditionalCostObjectId() == null) {
                choices.add(chosenObject(gameData, playerId, face, key, cost));
            }
        }
        return List.copyOf(choices);
    }

    /**
     * A creature type choice keyed {@code key}: {@code types}, or none for an {@code optional} one. It takes no
     * object.
     */
    public CostCandidates creatureTypes(CostKey key, boolean optional, List<CardSubtype> types, String prompt) {
        return new CostCandidates(key, CostAction.BEHOLD, List.of(), List.of(), null, List.of(), types,
                optional ? 0 : 1, 1, 0, null, prompt);
    }

    /**
     * The creature types a behold of {@code count} creatures of a type chosen may choose: those of which its caster
     * controls or holds at least that many creatures, the most common on the battlefield first.
     */
    public List<CardSubtype> beholdCreatureTypes(GameData gameData, UUID playerId, UUID castCardId, int count) {
        return creatureTypesByCount(gameData).stream()
                .filter(type -> additionalSpellCostService.creatureBeholdCandidates(gameData, playerId, castCardId,
                        type).size() >= count)
                .toList();
    }

    /**
     * Every creature type, those of the most creatures on the battlefield first, then in their order: what a creature
     * type choice offers.
     */
    public List<CardSubtype> creatureTypesByCount(GameData gameData) {
        List<Permanent> creatures = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent)).toList();
        Map<CardSubtype, Long> counts = new LinkedHashMap<>();
        for (CardSubtype type : CardSubtype.rulesCreatureTypes()) {
            var hasType = new PermanentHasSubtypePredicate(type);
            counts.put(type, creatures.stream().filter(permanent -> predicateEvaluationService
                    .matchesPermanentPredicate(gameData, permanent, hasType)).count());
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<CardSubtype, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey).toList();
    }

    /**
     * The card {@code reveal}, keyed {@code key}, reveals from its caster's hand: one of the cards it asks for, the card
     * cast aside, or none for an optional one ("you may reveal").
     */
    public CostCandidates reveal(GameData gameData, UUID playerId, Card face, CostKey key,
                                 RevealCardFromHandCost reveal) {
        List<Card> cards = gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(face.getId()) && (reveal.predicate() == null
                        || predicateEvaluationService.matchesCardPredicate(card, reveal.predicate(), card.getId(),
                        gameData)))
                .toList();
        String label = reveal.label() == null ? "a card" : "a " + reveal.label() + " card";
        return CostCandidates.ofCards(key, CostAction.REVEAL, Zone.HAND, cards, reveal.optional() ? 0 : 1, 1,
                (reveal.optional() ? "You may reveal " : "Reveal ") + label + " from your hand to cast "
                        + face.getName() + ".");
    }

    /**
     * The one object {@code cost}, keyed {@code key}, takes when the cast asks it as it pays rather than in the costs
     * step: a permanent its caster could sacrifice for a single sacrifice, a card of their hand for a single discard,
     * or a permanent of the subtype it beholds or a card of their hand of that subtype for a behold that exiles it
     * (CR 701.4a); {@code null} for any other cost.
     */
    public CostCandidates singleObject(GameData gameData, UUID playerId, Card face, CostKey key, CostEffect cost) {
        if (cost instanceof SacrificePermanentCost sacrifice && !sacrifice.multiple() && !sacrifice.optional()) {
            return CostCandidates.ofPermanents(key, CostAction.SACRIFICE,
                    additionalSpellCostService.costPermanentCandidates(gameData, playerId, sacrifice), 1, 1,
                    "Choose " + sacrifice.description() + " to sacrifice to cast " + face.getName() + ".");
        }
        if (cost instanceof BeholdAndExileCost behold) {
            List<UUID> permanents = gameQueryService.choosablePermanentIds(gameData,
                    gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                            .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData,
                                    permanent, new PermanentHasSubtypePredicate(behold.subtype())))
                            .map(Permanent::getId).toList());
            List<Card> cards = gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                    .filter(card -> !card.getId().equals(face.getId())
                            && predicateEvaluationService.matchesCardPredicate(card,
                            new CardSubtypePredicate(behold.subtype()), card.getId(), gameData))
                    .toList();
            return new CostCandidates(key, CostAction.BEHOLD, permanents, cards, Zone.HAND, List.of(), List.of(), 1,
                    1, 0, null, "Choose a permanent or hand card to behold for " + face.getName() + ".");
        }
        if (cost instanceof DiscardCardTypeCost discard && discard.count() == 1) {
            List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
            List<Card> cards = additionalSpellCostService.validDiscardCostIndices(gameData, playerId, face, discard)
                    .stream().map(hand::get).toList();
            return CostCandidates.ofCards(key, CostAction.DISCARD, Zone.HAND, cards, 1, 1,
                    "Choose a card to discard to cast " + face.getName() + ".");
        }
        return null;
    }

    /**
     * The creatures {@code reduction}, keyed {@code key}, lets {@code cast} sacrifice to reduce its cost: any number of
     * those of its quality {@code playerId} could sacrifice, at least as many as their mana leaves unpaid at the
     * reduction each gives (CR 601.2h).
     */
    private CostCandidates reductionSacrifice(GameData gameData, UUID playerId, Cast cast, CostKey key,
                                              SacrificeCreaturesForCostReductionEffect reduction) {
        List<UUID> candidates = permanentsForNoOther(gameData, playerId, cast, key, permanent ->
                predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, reduction.filter())
                        && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)).stream()
                .map(Permanent::getId).toList();
        int least = leastCardsReducing(gameData, playerId, cast, candidates.size(), reduction.reductionPerCreature());
        return CostCandidates.ofPermanents(key, CostAction.SACRIFICE, candidates, least, candidates.size(),
                (least > 0 ? "Choose at least " + least + " creatures" : "Choose any number of creatures")
                        + " to sacrifice, each reducing the cost by {" + reduction.reductionPerCreature()
                        + "}, to cast " + cast.face().getName() + ".")
                .withReduction(cardReduction(gameData, playerId, cast, reduction.reductionPerCreature()));
    }

    /**
     * The creatures {@code part}, "remove any number of counters from among creatures you control", may take the next
     * counter from, each counter reducing the cost of {@code cast} by what {@code reduction} says: one of them while
     * the caster's mana can't pay the rest (CR 601.2h), else one or none.
     */
    CostCandidates reductionCounter(GameData gameData, UUID playerId, Cast cast, CastCosts.PayableCost part,
                                    RemoveCountersForCostReductionEffect reduction) {
        Map<UUID, Integer> removable = removableCounters(gameData, playerId, cast, part);
        int least = leastCardsReducing(gameData, playerId, cast,
                removable.values().stream().mapToInt(Integer::intValue).sum(), reduction.reductionPerCounter());
        return CostCandidates.ofPermanents(part.key(), part.action(), List.copyOf(removable.keySet()),
                Math.min(1, least), 1, (least > 0 ? "Choose" : "You may choose")
                        + " a creature to remove a counter from, reducing the cost of " + cast.face().getName()
                        + " by {" + reduction.reductionPerCounter() + "}"
                        + (least > 1 ? " (at least " + least + " more)." : "."));
    }

    /**
     * The sacrifices the permanents on the battlefield impose on the cast of {@code face} (Drought), keyed
     * {@code key}: as many permanents of the quality they name as they ask for, among those {@code playerId} could
     * sacrifice; {@code null} when none is imposed.
     */
    public CostCandidates imposedSacrifice(GameData gameData, UUID playerId, Card face, CostKey key) {
        CastingCostService.ImposedSacrificeRequirement imposed =
                castingCostService.getImposedSacrificeRequirementForSpell(gameData, face);
        if (imposed == null || imposed.isEmpty()) {
            return null;
        }
        List<UUID> candidates = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                        imposed.filter()) && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .map(Permanent::getId).toList();
        return CostCandidates.ofPermanents(key, CostAction.SACRIFICE, candidates, imposed.count(), imposed.count(),
                "Choose " + imposed.count() + " " + (imposed.count() == 1 ? "permanent" : "permanents") + " ("
                        + imposed.description() + ") to sacrifice to cast " + face.getName() + ".");
    }

    /**
     * The cards of its caster's graveyard the cast exiles for delve, keyed {@code key} (CR 702.66a), once its total
     * cost is known (CR 702.66b): up to one for each generic mana of that cost, at least as many as its caster's mana
     * couldn't pay otherwise (CR 601.2h); {@code null} when it may exile none, with no card to exile or no generic
     * mana to pay.
     */
    public CostCandidates delve(GameData gameData, UUID playerId, Cast cast, CostKey key) {
        Card face = cast.face();
        UUID castCardId = cast.physicalCard().getId();
        List<Card> candidates = cardsNamedForNoOther(gameData.playerGraveyards.getOrDefault(playerId, List.of()),
                castCardId, cast.request(), key, CostPayment::graveyardCardIndices);
        TotalCost total = totalCost(gameData, playerId, cast, "", false);
        int most = Math.min(candidates.size(), castingCostService.maximumDelveReduction(gameData, playerId, face,
                total.mana(), total.additionalGeneric() + total.x() * total.mana().getXSymbolCount()));
        if (most <= 0) {
            return null;
        }
        int fewest = leastGenericReduction(gameData, playerId, cast, most);
        String prompt = fewest > 0
                ? "Choose " + fewest + " to " + most + " cards to exile from your graveyard for delve to cast "
                + face.getName() + "."
                : "Choose up to " + most + " cards to exile from your graveyard for delve to cast " + face.getName()
                + ".";
        return CostCandidates.ofCards(key, CostAction.EXILE_FROM_GRAVEYARD, Zone.GRAVEYARD, candidates, fewest, most,
                prompt).withReduction(cardReduction(gameData, playerId, cast, 1));
    }

    /**
     * The permanents the cast, of a spell with convoke or improvise, may tap for its total cost (CR 702.51a, 702.126a),
     * once that cost is known (CR 702.51b, 702.126b): its caster's untapped creatures for convoke, up to one for each
     * mana of that cost, and their untapped artifacts for improvise, up to one for each generic mana of it, the cost
     * delve reads too (CR 601.2f), less the generic mana the cards already chosen for delve pay (CR 702.66a), at
     * least as many as their mana and mana abilities leave unpaid (CR 601.2h),
     * with the fewest that pay it. {@code null} when it taps none: a spell without either, one cast {@code faceDown}
     * (CR 708.4), one with no mana to pay, a caster with nothing to tap, or a cost even all of them couldn't help pay,
     * which its payment decides.
     */
    public ConvokeCandidates convoke(GameData gameData, UUID playerId, Cast cast, boolean faceDown) {
        Card face = cast.face();
        Set<Keyword> keywords = faceDown ? Set.of() : tappingKeywords(gameData, playerId, cast);
        if (keywords.isEmpty()) {
            return null;
        }
        TotalCost total = totalCost(gameData, playerId, cast, "", false);
        ManaCost cost = total.manaWithoutX();
        int additionalGeneric = total.genericWithX() - delvedMana(gameData, playerId, cast);
        int generic = Math.max(0, cost.getGenericCost() + additionalGeneric);
        int mana = keywords.contains(Keyword.CONVOKE) ? cost.getConvokableNonGenericMana() + generic : generic;
        Map<Set<ManaColor>, List<UUID>> byColors = new LinkedHashMap<>();
        for (Permanent tapped : convokeCandidates(gameData, playerId, face, cast.request(), cast.alternative(),
                keywords)) {
            byColors.computeIfAbsent(convokeColors(gameData, tapped, keywords), colors -> new ArrayList<>())
                    .add(tapped.getId());
        }
        List<UUID> candidates = byColors.values().stream().flatMap(List::stream).toList();
        int most = Math.min(mana, candidates.size());
        if (most <= 0) {
            return null;
        }
        ManaPool potential = manaToPay(gameData, playerId, face);
        CastSource source = gameData.castSourceOf(playerId);
        ManaSpendContext context = spendContext(gameData, playerId, potential, face,
                source == null ? null : source.resolution());
        List<UUID> fewest = null;
        int least = 0;
        while (least <= most && fewest == null) {
            fewest = convokeSet(cost, potential, context, additionalGeneric,
                    new ArrayList<>(byColors.entrySet()), 0, least, new ArrayList<>(), new ArrayList<>());
            if (fewest == null) {
                least++;
            }
        }
        if (fewest == null) {
            return null;
        }
        String toTap = !keywords.contains(Keyword.IMPROVISE) ? " untapped creatures to tap for convoke"
                : !keywords.contains(Keyword.CONVOKE) ? " untapped artifacts to tap for improvise"
                : " untapped creatures and artifacts to tap for convoke and improvise";
        String prompt = (least > 0 ? "Choose " + least + " to " + most : "You may choose up to " + most) + toTap
                + " to cast " + face.getName() + ".";
        return new ConvokeCandidates(keywords, candidates, least, most, fewest, cost.toManaCostString(),
                additionalGeneric, context, prompt);
    }

    /** The generic mana of its total cost the cards {@code cast} names for delve pay, one each (CR 702.66a). */
    private int delvedMana(GameData gameData, UUID playerId, Cast cast) {
        if (cast.request().costPayments().isEmpty()) {
            return 0;
        }
        return castCosts.additionalCosts(gameData, playerId, cast.face()).stream()
                .filter(part -> part.cost() instanceof DelveCost)
                .mapToInt(part -> cast.request().payment(part.key()).graveyardCardIndices().size()).sum();
    }

    /**
     * A set of {@code count} permanents, taken from the groups of those paying the same colors from {@code index} on,
     * whose convoke or improvise together with {@code pool} pays {@code cost} with {@code additionalGeneric} more
     * generic mana (CR 702.51a, 702.126a), the colors of the ones taken so far in {@code colors}; {@code null} when
     * there is none.
     */
    private static List<UUID> convokeSet(ManaCost cost, ManaPool pool, ManaSpendContext context, int additionalGeneric,
                                         List<Map.Entry<Set<ManaColor>, List<UUID>>> groups, int index, int count,
                                         List<Set<ManaColor>> colors, List<UUID> taken) {
        if (count == 0) {
            return ConvokePaymentSupport.choose(cost, pool, context, additionalGeneric, colors) != null
                    ? List.copyOf(taken) : null;
        }
        if (index == groups.size()) {
            return null;
        }
        Map.Entry<Set<ManaColor>, List<UUID>> group = groups.get(index);
        for (int fromGroup = Math.min(count, group.getValue().size()); fromGroup >= 0; fromGroup--) {
            for (int i = 0; i < fromGroup; i++) {
                colors.add(group.getKey());
                taken.add(group.getValue().get(i));
            }
            List<UUID> found = convokeSet(cost, pool, context, additionalGeneric, groups, index + 1,
                    count - fromGroup, colors, taken);
            for (int i = 0; i < fromGroup; i++) {
                colors.removeLast();
                taken.removeLast();
            }
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * Whether the untapped permanents {@code creatureIds} of {@code playerId}, at least {@code convoke}'s minimum, may
     * be tapped for the spell's convoke or improvise and, with their mana and mana abilities, pay the total cost
     * {@code convoke} names (CR 702.51a, 702.126a, 601.2h).
     */
    boolean convokePays(GameData gameData, UUID playerId,
                        com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.CastStepConvoke convoke,
                        List<UUID> creatureIds) {
        if (creatureIds.size() < convoke.minimum()) {
            return false;
        }
        StoppedCastQuestion asked = StoppedCastQuestion.of(gameData);
        Card spell = asked == null ? null : asked.spell(gameData);
        List<Permanent> candidates = convokeCandidates(gameData, playerId, spell, convoke.cast().request(), null,
                convoke.keywords());
        List<Set<ManaColor>> colors = new ArrayList<>();
        for (UUID id : creatureIds) {
            Permanent creature = candidates.stream().filter(permanent -> permanent.getId().equals(id)).findFirst()
                    .orElse(null);
            if (creature == null) {
                return false;
            }
            colors.add(convokeColors(gameData, creature, convoke.keywords()));
        }
        ManaPool potential = manaToPay(gameData, playerId, spell);
        return ConvokePaymentSupport.choose(new ManaCost(convoke.totalCost()), potential, convoke.spendContext(),
                convoke.additionalGeneric(), colors) != null;
    }

    /**
     * The mana each permanent tapped for the convoke or improvise of {@code face} pays, {@code null} for generic mana,
     * when each may pay one of its {@code colors}, so that {@code playerId}'s mana and mana abilities could pay the rest
     * of {@code cost} with {@code additionalGeneric} more generic mana (CR 601.2g, 702.51a); {@code null} when they
     * couldn't.
     */
    List<ManaColor> convokeBesideManaAbilities(GameData gameData, UUID playerId, Card face, ManaCost cost,
                                               int additionalGeneric, List<Set<ManaColor>> colors) {
        ManaPool potential = manaToPay(gameData, playerId, face);
        CastSource source = gameData.castSourceOf(playerId);
        return ConvokePaymentSupport.choose(cost, potential, spendContext(gameData, playerId, potential, face,
                source == null ? null : source.resolution()), additionalGeneric, colors);
    }

    /**
     * {@code playerId}'s untapped permanents that could be tapped for {@code keywords}: creatures for convoke,
     * artifacts for improvise. Not those {@code request} already taps for a cost of {@code face} or for
     * {@code alternative}, {@code null} without one: they can't be tapped twice (CR 118.3).
     */
    private List<Permanent> convokeCandidates(GameData gameData, UUID playerId, Card face, CastRequest request,
                                              HandAlternativeCost alternative, Set<Keyword> keywords) {
        Set<UUID> tapped = new HashSet<>();
        if (!request.costPayments().isEmpty()) {
            Stream.concat(castCosts.additionalCosts(gameData, playerId, face).stream(),
                            alternative == null ? Stream.empty() : CastCosts.alternativeCostParts(alternative).stream())
                    .filter(part -> part.action() == CostAction.TAP)
                    .forEach(part -> tapped.addAll(request.payment(part.key()).permanentIds()));
        }
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> (keywords.contains(Keyword.CONVOKE)
                        && gameQueryService.isCreature(gameData, permanent)
                        || keywords.contains(Keyword.IMPROVISE) && gameQueryService.isArtifact(gameData, permanent))
                        && !permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                        && !tapped.contains(permanent.getId())
                        && !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
    }

    /**
     * The colors of mana {@code permanent} may pay beside generic mana: its colors as a creature tapped for convoke
     * (CR 702.51a), none as an artifact tapped for improvise (CR 702.126a).
     */
    private Set<ManaColor> convokeColors(GameData gameData, Permanent permanent, Set<Keyword> keywords) {
        if (!keywords.contains(Keyword.CONVOKE) || !gameQueryService.isCreature(gameData, permanent)) {
            return Set.of();
        }
        return gameQueryService.getEffectiveColors(gameData, permanent).stream()
                .map(color -> ManaColor.fromCode(color.getCode()))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * The greatest total power any of the permanents {@code permanentIds} have together: a negative power lowers the
     * total only of a choice that takes it (CR 107.1b), so it counts as none.
     */
    int greatestTotalPower(GameData gameData, List<UUID> permanentIds) {
        return permanentIds.stream().mapToInt(id -> Math.max(0, totalPower(gameData, List.of(id)))).sum();
    }

    /** The total power of the permanents {@code permanentIds}. */
    int totalPower(GameData gameData, List<UUID> permanentIds) {
        int total = 0;
        for (UUID id : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                total += gameQueryService.getEffectivePower(gameData, permanent);
            }
        }
        return total;
    }

    /** The cards of {@code playerId}'s hand whose ids are {@code cardIds}, in that order. */
    private static List<Card> handCards(GameData gameData, UUID playerId, List<UUID> cardIds) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        return cardIds.stream().map(id -> hand.stream().filter(card -> card.getId().equals(id)).findFirst()
                .orElseThrow()).toList();
    }

    /**
     * The fewest of up to {@code most} cards, each taking {@code reductionPerCard} generic mana off the cast's total
     * cost, its caster must exile for their mana and mana abilities to pay the rest (CR 601.2h).
     */
    private int leastCardsReducing(GameData gameData, UUID playerId, Cast cast, int most, int reductionPerCard) {
        if (most <= 0 || reductionPerCard <= 0) {
            return 0;
        }
        int least = leastGenericReduction(gameData, playerId, cast, most * reductionPerCard);
        return Math.min(most, (least + reductionPerCard - 1) / reductionPerCard);
    }

    /**
     * How cards that each take {@code reductionPerCard} generic mana off the total cost of {@code cast} make its mana
     * less, {@code null} when they don't or no mana can be spent on it.
     */
    private CardCostReduction cardReduction(GameData gameData, UUID playerId, Cast cast, int reductionPerCard) {
        Card face = cast.face();
        if (reductionPerCard <= 0 || face.isRequiresNoMana()) {
            return null;
        }
        CastRequest request = cast.request();
        CastSource source = gameData.castSourceOf(playerId);
        TotalCost total = totalCost(gameData, playerId, cast, "", false);
        ManaSpendContext context = spendContext(gameData, playerId, manaToPay(gameData, playerId, face), face,
                source == null ? null : source.resolution());
        ManaPaidFor.Spell paidFor = ManaPaidFor.Spell.of(face, request.kicked(), total.x())
                .withCast(ManaPaidFor.CastFacts.from(cast.zone()));
        Set<UUID> named = new HashSet<>(request.convokeCreatureIds());
        request.costPayments().forEach(payment -> named.addAll(payment.permanentIds()));
        return new CardCostReduction(ManaDue.of(total.mana(), total.x(), total.additionalGeneric(), List.of(), paidFor,
                context.permissions()).besidesLife(leastLife(gameData, playerId, cast)), reductionPerCard, named);
    }

    /**
     * The fewest generic mana, up to {@code most}, a reduction of the total cost of {@code cast} must take off for its
     * caster's mana and mana abilities to pay the rest (CR 601.2h): its mana cost or the price paid instead, its kicker
     * and its repeated costs, with the cost changes that apply to it.
     */
    int leastGenericReduction(GameData gameData, UUID playerId, Cast cast, int most) {
        return Math.min(most, reductionNeeded(gameData, playerId, cast, "", most));
    }

    /**
     * The fewest generic mana, up to {@code most}, a reduction must take off the total cost of {@code cast} with
     * {@code extraMana} more to pay ({@link #leastGenericReduction}) for its caster's mana and mana abilities to pay
     * the rest (CR 601.2h), or {@code most + 1} when even {@code most} isn't enough.
     */
    int reductionNeeded(GameData gameData, UUID playerId, Cast cast, String extraMana, int most) {
        int least = 0;
        while (least <= most && !totalPayable(gameData, playerId, cast, extraMana, least)) {
            least++;
        }
        return least;
    }

    /** The mana {@code playerId} could pay for {@code spell}: none for one that mana can't be spent on (Hogaak). */
    private ManaPool manaToPay(GameData gameData, UUID playerId, Card spell) {
        return spell != null && spell.isRequiresNoMana() ? new ManaPool()
                : potentialManaService.buildManaWindowPool(gameData, playerId);
    }

    /**
     * Whether its caster's mana and mana abilities, and the permanents convoke or improvise lets them tap, could pay
     * the total cost of {@code cast}, with {@code extraMana} more to pay and {@code reduction} generic mana less
     * ({@link #totalCost}, CR 601.2h).
     */
    boolean totalPayable(GameData gameData, UUID playerId, Cast cast, String extraMana, int reduction) {
        CastSource source = gameData.castSourceOf(playerId);
        TotalCost total = totalCost(gameData, playerId, cast, extraMana, false);
        ManaPool potential = manaToPay(gameData, playerId, cast.face());
        ManaSpendContext context = spendContext(gameData, playerId, potential, cast.face(),
                source == null ? null : source.resolution());
        if (total.mana().canPay(potential, context, total.x(), total.additionalGeneric() - reduction)) {
            return true;
        }
        Set<Keyword> keywords = tappingKeywords(gameData, playerId, cast);
        if (keywords.isEmpty()) {
            return false;
        }
        List<Set<ManaColor>> helpers = convokeCandidates(gameData, playerId, cast.face(), cast.request(),
                cast.alternative(), keywords).stream()
                .map(tapped -> convokeColors(gameData, tapped, keywords)).toList();
        return !helpers.isEmpty() && ConvokePaymentSupport.chooseOfAny(total.manaWithoutX(), potential, context,
                total.genericWithX() - reduction, helpers) != null;
    }

    /**
     * Whether {@code pool} could pay the total cost of {@code cast} as announced so far ({@link #totalCost}, CR 601.2f,
     * 601.2h), with all that may still take a part of it off or pay it instead: the hand cards, creatures and counters
     * its own costs let its caster give up, delve, convoke and improvise. A mana side of an additional cost it hasn't
     * announced is owed when nothing else could pay that cost ({@link #unannouncedMana}). Not payable without a mana
     * cost (CR 118.6), unless something else is paid instead of it, nor when its caster doesn't have the life its
     * costs and its targets take ({@link #hasLeastLife}). A cast whose mode chooses a modal double-faced card's back
     * face is priced as that face (CR 712.8c), and one that chooses a land plays it, which costs nothing (CR 305.1).
     */
    public boolean payableFrom(GameData gameData, UUID playerId, Cast announced, ManaPool pool) {
        Cast cast = withFaceChosen(announced);
        Card face = cast.face();
        if (face != announced.face() && face.hasType(CardType.LAND)) {
            return true;
        }
        Zone zone = cast.zone() == null ? Zone.HAND : cast.zone();
        if (paidManaCost(gameData, playerId, cast) == null && ownManaCost(gameData, playerId, cast) == null
                || !hasLeastLife(gameData, playerId, cast)) {
            return false;
        }
        TotalCost total = leastTotalCost(gameData, playerId, cast);
        if (face.getXColorRestrictions() != null && total.x() > 0) {
            return total.mana().canPay(pool, spendContext(gameData, playerId, pool, face, null), total.x(),
                    face.getXColorRestrictions(), total.additionalGeneric());
        }
        return castingCostService.canPayTotalMana(gameData, playerId, asChosen(gameData, playerId, cast),
                total.manaWithoutX(), total.genericWithX(), pool, zone);
    }

    /**
     * The least the total cost of {@code cast} could come to, its unannounced costs still open: less what its hand
     * cards, creatures and counters could take off, and evidence collected when it can be.
     */
    private TotalCost leastTotalCost(GameData gameData, UUID playerId, Cast cast) {
        TotalCost total = totalCost(gameData, playerId, cast, unannouncedMana(gameData, playerId, cast),
                castingCostService.canPayCollectEvidenceCost(gameData, playerId, cast.face()));
        return new TotalCost(total.mana(), total.x(), total.additionalGeneric()
                - handExileReduction(gameData, playerId, cast) - greatestOwnReduction(gameData, playerId, cast.face()));
    }

    /**
     * What a cast's total cost asks for in mana: {@code mana} without an {X}, and {@code additionalGeneric} more generic
     * mana, of which permanents tapped for {@code keywords}, those of convoke and improvise the spell has, may pay a part.
     * {@code x} is the X announced for an {X} of that cost, 0 without one: its mana is among {@code additionalGeneric},
     * but may have to be of certain colors ({@link Card#getXColorRestrictions}). {@code spell} is what the mana is spent
     * on: the half or face the announced mode chose, or the card itself while none is. {@code life} is the life the cast
     * takes besides, which the abilities making that mana must leave (CR 119.4); that of Phyrexian symbols isn't counted.
     */
    public record LeastPayment(Card spell, Set<Keyword> keywords, ManaCost mana, int additionalGeneric, int x,
                               int life) {
    }

    /**
     * The least the mana of the total cost of {@code cast} as announced so far could come to once cards are delved
     * ({@link #payableFrom}): {@code null} for a spell no mana can be spent on, and for a land its mode chooses.
     */
    public LeastPayment leastPayment(GameData gameData, UUID playerId, Cast announced) {
        Cast cast = withFaceChosen(announced);
        Card face = cast.face();
        if (face.isRequiresNoMana() || face.hasType(CardType.LAND)) {
            return null;
        }
        TotalCost total = leastTotalCost(gameData, playerId, cast);
        ManaCost mana = total.manaWithoutX();
        int generic = total.genericWithX();
        generic -= castingCostService.maximumDelveReduction(gameData, playerId, face, mana, generic);
        return new LeastPayment(asChosen(gameData, playerId, cast), tappingKeywords(gameData, playerId, cast),
                gameQueryService.canPayBlackManaWithLife(gameData, playerId) ? mana.withBlackManaAsPhyrexian() : mana,
                generic, total.mana().hasX() ? total.x() : 0, leastLife(gameData, playerId, cast));
    }

    /**
     * The least life the costs of {@code cast} as announced so far take besides Phyrexian mana (CR 601.2f): its own
     * additional costs with their X, an "[A] or [B]" one paid with life once that side is announced or while neither
     * another object nor its mana side is counted for it ({@link #unannouncedMana}), those of its kicker and buyback, its
     * alternative cost's, and what its targets cost.
     */
    private int leastLife(GameData gameData, UUID playerId, Cast cast) {
        return leastLifePayments(gameData, playerId, cast).stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Whether {@code playerId} has the life for each of the {@link #leastLifePayments} of {@code cast} and for all of
     * them together (CR 119.4), less those something is sacrificed for instead ({@link OptionCosts#lifeTaken}).
     */
    private boolean hasLeastLife(GameData gameData, UUID playerId, Cast cast) {
        List<Integer> payments = leastLifePayments(gameData, playerId, cast);
        return payments.stream().allMatch(life -> optionCosts.hasLife(gameData, playerId, life))
                && (payments.size() < 2
                || optionCosts.hasLife(gameData, playerId, optionCosts.lifeTaken(gameData, playerId, payments)));
    }

    /** The separate life payments {@link #leastLife} adds up, those of no life left out. */
    private List<Integer> leastLifePayments(GameData gameData, UUID playerId, Cast cast) {
        Card face = cast.face();
        CastRequest request = cast.request();
        int x = CastAnnouncer.announcedX(cast.physicalCard(), face, request);
        List<CardEffect> costs = additionalSpellCostService.peek(gameData, playerId, face).extractedCosts();
        Map<Integer, Integer> sides = costs.stream().noneMatch(AnyOfCost.class::isInstance) ? Map.of()
                : CastCosts.additionalObjects(castCosts.additionalCosts(gameData, playerId, face),
                request.costPayments()).sides();
        List<UUID> targets = chosenTargets(request);
        List<Integer> payments = new ArrayList<>();
        payments.add(face.getAdditionalLifeCostPerTarget() * targets.size());
        payments.add(castingCostService.getTargetingLifeTax(gameData, playerId, request.targetId(), targets));
        for (int position = 0; position < costs.size(); position++) {
            CardEffect cost = costs.get(position);
            if (cost instanceof AnyOfCost anyOf) {
                cost = sides.containsKey(position) ? anyOf.alternatives().get(sides.get(position))
                        : lifeSideOwed(gameData, playerId, face, anyOf);
            }
            if (cost instanceof PayLifeCost paid) {
                payments.add(paid.amount() instanceof Fixed(int amount) ? amount
                        : amountEvaluationService.evaluateCost(gameData, paid.amount(), playerId, null, x));
            }
        }
        KickerEffect kicker = request.kicked() ? gameData.kickerOf(face) : null;
        if (kicker != null && kicker.hasLifeCost()) {
            payments.add(kicker.lifeCost().fixedAmount());
        }
        BuybackEffect buyback = request.buyback() ? CastCosts.buybackOf(face) : null;
        if (buyback != null && buyback.hasLifeCost()) {
            payments.add(buyback.lifeCost().fixedAmount());
        }
        HandAlternativeCost alternative = cast.alternative();
        if (alternative != null && alternative.cast() != null) {
            payments.add(alternative.cast().life());
        }
        if (alternative != null && alternative.nonManaCost() instanceof PayLifeEqualToSpellManaValueCost) {
            payments.add(gameData.manaValueOf(face));
        }
        payments.removeIf(life -> life <= 0);
        return payments;
    }

    /** The life side of {@code cost}, not announced yet, when its caster can pay it and no side taking objects. */
    private CostEffect lifeSideOwed(GameData gameData, UUID playerId, Card face, AnyOfCost cost) {
        CostEffect life = null;
        for (CostEffect side : cost.alternatives()) {
            if (side instanceof PayManaCost
                    || !additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, side, false)) {
                continue;
            }
            if (!(side instanceof PayLifeCost)) {
                return null;
            }
            life = side;
        }
        return life;
    }

    /**
     * {@code cast} of its card's back face when its mode is the one that chooses it ({@link CastAnnouncer#selectsFace}),
     * and of an aftermath card's first half alone outside a graveyard, the only half that may be cast from there
     * (CR 702.127a, 709.3a).
     */
    private static Cast withFaceChosen(Cast cast) {
        Card card = cast.physicalCard();
        if (cast.face() == card && cast.zone() != Zone.GRAVEYARD && card.isAftermathSplitCard()
                && card.isWholeSplitCard()) {
            return new Cast(cast.zone(), card, SplitCards.castableHalves(card).getFirst(), cast.request(),
                    cast.paysManaCost(), cast.price(), cast.alternative());
        }
        return cast.face() != card || cast.request().isOpen(CastStep.MODES) || cast.request().xValue() != 1
                || !CastAnnouncer.selectsFace(card) ? cast
                : new Cast(cast.zone(), card, card.createRuntimeCopyWithFace(card.getBackFaceCard()), cast.request(),
                cast.paysManaCost(), cast.price(), cast.alternative());
    }

    /** The most the creatures {@code face} lets its caster sacrifice and the counters it lets them remove take off its cost. */
    private int greatestOwnReduction(GameData gameData, UUID playerId, Card face) {
        int sacrifices = face.getStaticEffects().stream()
                .filter(SacrificeCreaturesForCostReductionEffect.class::isInstance)
                .map(SacrificeCreaturesForCostReductionEffect.class::cast)
                .mapToInt(reduction -> reduction.reductionPerCreature() * (int) gameData.playerBattlefields
                        .getOrDefault(playerId, List.of()).stream()
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                                reduction.filter())
                                && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)).count())
                .sum();
        return sacrifices + additionalSpellCostService.maximumRemoveCountersForCostReduction(gameData, playerId, face);
    }

    /**
     * The mana sides of the additional costs of {@code cast} that mana may pay instead of what else they ask ("[A] or
     * pay {N}", "behold a [subtype] or pay {N}"), of each it hasn't announced and nothing else could pay now
     * (CR 118.3, 601.2b).
     */
    private String unannouncedMana(GameData gameData, UUID playerId, Cast cast) {
        StringBuilder mana = new StringBuilder();
        List<CostEffect> costs = cast.face().getCastingCosts();
        for (int position = 0; position < costs.size(); position++) {
            List<? extends CostEffect> others;
            String side;
            if (costs.get(position) instanceof AnyOfCost anyOf
                    && !CastAnnouncer.announcesSide(cast.request(), position)) {
                others = anyOf.alternatives().stream().filter(other -> !(other instanceof PayManaCost)).toList();
                side = anyOf.alternatives().stream().filter(PayManaCost.class::isInstance).map(PayManaCost.class::cast)
                        .map(PayManaCost::manaCost).findFirst().orElse(null);
            } else if (costs.get(position) instanceof BeholdCost behold && !pastCostObjects(cast.request())) {
                others = List.of(behold);
                side = behold.alternativeManaCost();
            } else {
                continue;
            }
            if (side != null && others.stream().noneMatch(other -> additionalSpellCostService.alternativeSatisfiable(
                    gameData, playerId, cast.face(), other, false))) {
                mana.append(side);
            }
        }
        return mana.toString();
    }

    /** Which of convoke and improvise the spell of {@code cast} has. */
    private Set<Keyword> tappingKeywords(GameData gameData, UUID playerId, Cast cast) {
        Card face = cast.face();
        return Stream.of(Keyword.CONVOKE, Keyword.IMPROVISE)
                .filter(keyword -> face.getKeywords().contains(keyword) || gameQueryService.hasSpellCastingAbilityGrant(
                        gameData, playerId, face, keyword, cast.zone() == null ? Zone.HAND : cast.zone()))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** The {@code mana} of a total cost, its X {@code x}, with {@code additionalGeneric} more generic mana. */
    private record TotalCost(ManaCost mana, int x, int additionalGeneric) {

        /** The mana without its {X}, which {@link #genericWithX} pays as generic mana. */
        ManaCost manaWithoutX() {
            return new ManaCost(mana.toManaCostString().replace("{X}", ""));
        }

        /** The generic mana beside {@link #manaWithoutX}, less a reduction the generic mana of the cost has no room for. */
        int genericWithX() {
            return additionalGeneric + x * mana.getXSymbolCount() - mana.getUnusedReduction();
        }
    }

    /**
     * The mana of the total cost of {@code cast} as announced so far, with {@code extraMana} more to pay (CR 601.2f): its
     * mana cost or the price or alternative cost paid instead, its kicker, its buyback, its repeated costs, the mana
     * side it announced of an "[A] or [B]" cost or of a behold it declined, the cards spliced onto it, the escalate, entwine, spree or tiered mana
     * its modes owe, what its announced waterbend taps leave unpaid and what further targets cost, with the changes its targets make and the cost changes that apply, a minimum total
     * cost among them; {@code evidenceCollected} whether a change for collected evidence does.
     */
    private TotalCost totalCost(GameData gameData, UUID playerId, Cast cast, String extraMana,
                                boolean evidenceCollected) {
        Card face = asChosen(gameData, playerId, cast);
        CastRequest request = cast.request();
        int x = CastAnnouncer.announcedX(cast.physicalCard(), cast.face(), request);
        String price = paidManaCost(gameData, playerId, cast);
        String ownManaCost = price != null ? price : ownManaCost(gameData, playerId, cast);
        KickerEffect kicker = request.kicked() ? gameData.kickerOf(face) : null;
        BuybackEffect buyback = request.buyback() ? CastCosts.buybackOf(face) : null;
        int furtherTargets = Math.max(0, request.targetIds().size() - 1);
        String perTargetMana = face.getAdditionalManaCostPerExtraTarget();
        String additionalMana = (kicker != null && kicker.hasManaCost() ? kicker.cost() : "")
                + (buyback != null && buyback.hasManaCost()
                ? castingCostService.buybackManaCost(gameData, playerId, face, buyback) : "")
                + String.join("", request.repeatedAdditionalCosts()) + eitherOrMana(gameData, playerId, face, request)
                + spliceMana(gameData, playerId, face, request)
                + escalateMana(face, request) + FreeCastChecks.modeCostMana(cast.face().getCastingCosts(),
                chosenModes(gameData, playerId, cast)) + (perTargetMana == null ? "" : perTargetMana.repeat(furtherTargets))
                + announcedWaterbendMana(face, request, x) + declinedBeholdMana(face, request) + extraMana;
        List<UUID> targets = chosenTargets(request);
        List<UUID> besideTarget = request.targetId() == null ? targets : request.targetIds();
        int targetChange = castingCostService.getTargetingSpellCostModifier(gameData, playerId, face,
                request.targetId(), besideTarget)
                + castingCostService.getTargetingStackEntryTax(gameData, request.targetId(), besideTarget)
                + face.getAdditionalCostPerExtraTarget() * furtherTargets
                - castingCostService.computeTargetBasedCostReduction(gameData, playerId, face, targets);
        // The additional costs' mana counts toward a minimum total cost, but is priced as mana of its own.
        ManaCost additional = new ManaCost(additionalMana);
        int additionalManaValue = additional.getManaValue() + x * additional.getXSymbolCount();
        int change = castingCostService.getTotalCostChange(gameData, playerId, face, x, cast.zone(), request.kicked(),
                evidenceCollected, price, targetChange + additionalManaValue) - additionalManaValue
                - namedReduction(gameData, playerId, cast);
        String mana = (ownManaCost == null ? "" : ownManaCost) + additionalMana;
        ManaCost total = castingCostService.applyColoredManaCostReductions(gameData, playerId, face,
                new ManaCost(mana.isBlank() ? "{0}" : mana), targets);
        AlternateHandCast alternative = cast.alternative() == null ? null : cast.alternative().cast();
        if (alternative != null && alternative.reduceManaBySacrificedManaCost()) {
            for (Permanent sacrificed : alternativeSacrifices(gameData, cast)) {
                ManaCost reduction = gameData.manaCostOf(sacrificed);
                total = reduction == null ? total : total.reducedBy(reduction);
            }
        }
        return new TotalCost(total, x, change);
    }

    /** Whether the cast session has asked {@code request} for the objects its costs take and not yet for all that helps pay. */
    private static boolean pastCostObjects(CastRequest request) {
        return !request.isOpen(CastStep.COSTS)
                && (request.isOpen(CastStep.DELVE) || request.isOpen(CastStep.CONVOKE));
    }

    /**
     * The mana {@code request} owes for each "behold a [subtype] or pay {N}" cost of {@code face} it named nothing to
     * behold for, once the cast session has asked it to (CR 601.2b, 601.2f); before that it is still open
     * ({@link #unannouncedMana}).
     */
    private static String declinedBeholdMana(Card face, CastRequest request) {
        if (!pastCostObjects(request)) {
            return "";
        }
        StringBuilder mana = new StringBuilder();
        List<CostEffect> costs = face.getCastingCosts();
        for (int position = 0; position < costs.size(); position++) {
            if (costs.get(position) instanceof BeholdCost behold && behold.alternativeManaCost() != null
                    && request.payment(CostKey.additional(position)).isEmpty()) {
                mana.append(behold.alternativeManaCost());
            }
        }
        return mana.toString();
    }

    /**
     * The mana the waterbend costs {@code request} announced for {@code face} still take, X being {@code x}: their
     * generic mana but {1} for each permanent named to tap for them (CR 701.67a). Part of the total cost, so convoke and
     * improvise may pay it too (CR 702.51a, 702.126a).
     */
    private static String announcedWaterbendMana(Card face, CastRequest request, int x) {
        StringBuilder mana = new StringBuilder();
        List<CostEffect> costs = face.getCastingCosts();
        for (int position = 0; position < costs.size(); position++) {
            CostKey key = CostKey.additional(position);
            if (costs.get(position) instanceof WaterbendCost waterbend && request.names(key)
                    && !(waterbend.optional() && Boolean.FALSE.equals(request.waterbendPaid()))) {
                int unpaid = waterbend.effectiveAmount(x) - request.payment(key).permanentIds().size();
                if (unpaid > 0) {
                    mana.append('{').append(unpaid).append('}');
                }
            }
        }
        return mana.toString();
    }

    private static List<UUID> chosenTargets(CastRequest request) {
        return !request.targetIds().isEmpty() ? request.targetIds()
                : request.targetId() != null ? List.of(request.targetId())
                : request.damageAssignments() != null ? List.copyOf(request.damageAssignments().keySet()) : List.of();
    }

    /** The modes {@code cast} has announced of its modal spell, none while they are open or for any other spell. */
    private static List<Integer> chosenModes(GameData gameData, UUID playerId, Cast cast) {
        ChooseOneEffect modal = cast.request().isOpen(CastStep.MODES) ? null : CastAnnouncer.modalOf(cast.face());
        return modal == null ? List.of() : CastAnnouncer.modalAsCast(gameData, cast.face(), modal,
                gameData.castSourceOf(playerId)).selectedModes(cast.request().xValue()).orElse(List.of());
    }

    /**
     * What {@code cast} is cast as once its modes are announced: the half of a split card, a Room among them, or the
     * face of a modal double-faced card its mode chose (CR 709.3a, 712.8c), else its face.
     */
    private static Card asChosen(GameData gameData, UUID playerId, Cast cast) {
        return chosenModes(gameData, playerId, cast).isEmpty() ? cast.face()
                : SpellCastingService.selectedModeCharacteristics(cast.face(), cast.request().xValue());
    }

    /** The mana cost of {@code cast}'s spell, or of its one mode with a cost of its own; {@code null} for none. */
    private static String ownManaCost(GameData gameData, UUID playerId, Cast cast) {
        List<Integer> modes = chosenModes(gameData, playerId, cast);
        String ofMode = modes.size() != 1 ? null
                : CastAnnouncer.modalOf(cast.face()).options().get(modes.getFirst()).manaCost();
        return ofMode != null ? ofMode : gameData.baseManaCostOf(cast.face());
    }

    /** The permanents {@code cast} names to sacrifice for the alternative cost it pays. */
    private List<Permanent> alternativeSacrifices(GameData gameData, Cast cast) {
        return CastCosts.objectsFor(CastCosts.alternativeCostParts(cast.alternative()), cast.request().costPayments(),
                        CostKey.Group.ALTERNATIVE, CostAction.SACRIFICE).permanents().stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id)).filter(Objects::nonNull).toList();
    }

    /**
     * The generic mana the objects {@code cast} names so far take off its total cost (CR 601.2f): the mana value of
     * the permanent an emerge cost sacrifices (CR 702.119a), and what each creature it sacrifices or counter it removes
     * to reduce its cost does.
     */
    private int namedReduction(GameData gameData, UUID playerId, Cast cast) {
        if (cast.request().costPayments().isEmpty()) {
            return 0;
        }
        int reduction = cast.alternative() == null || !cast.alternative().cast().reduceManaBySacrificedManaValue() ? 0
                : alternativeSacrifices(gameData, cast).stream()
                .mapToInt(sacrificed -> gameQueryService.getPermanentManaValue(gameData, sacrificed)).sum();
        if (cast.face().getStaticEffects().stream().noneMatch(CastCostQuestions::reducesCost)) {
            return reduction;
        }
        for (CastCosts.PayableCost part : castCosts.additionalCosts(gameData, playerId, cast.face())) {
            int each = part.cost() instanceof SacrificeCreaturesForCostReductionEffect sacrifice
                    ? sacrifice.reductionPerCreature()
                    : part.cost() instanceof RemoveCountersForCostReductionEffect removal
                    ? removal.reductionPerCounter() : 0;
            if (each > 0) {
                reduction += each * cast.request().payment(part.key()).permanentIds().size();
            }
        }
        return reduction;
    }

    private static boolean reducesCost(CardEffect effect) {
        return effect instanceof SacrificeCreaturesForCostReductionEffect
                || effect instanceof RemoveCountersForCostReductionEffect;
    }

    /** The mana the cast {@code request} of {@code face} owes for the mana sides it announced (CR 601.2b, 601.2f). */
    private String eitherOrMana(GameData gameData, UUID playerId, Card face, CastRequest request) {
        AdditionalSpellCostService.ExtractedCosts costs = additionalSpellCostService.peek(gameData, playerId, face);
        return costs.anyOfCost() == null && costs.lifeOrManaCost() == null ? ""
                : additionalSpellCostService.announcedMana(costs, CastCosts.additionalObjects(
                castCosts.additionalCosts(gameData, playerId, face), request.costPayments()).sides());
    }

    /** The mana of the splice costs of the cards {@code request} splices onto {@code face} (CR 702.47a). */
    private static String spliceMana(GameData gameData, UUID playerId, Card face, CastRequest request) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        return request.payment(CastCosts.SPLICE_REVEAL).handCardIndices().stream()
                .filter(index -> index >= 0 && index < hand.size())
                .flatMap(index -> hand.get(index).getStaticEffects().stream()
                        .filter(SpliceEffect.class::isInstance).map(SpliceEffect.class::cast)
                        .filter(splice -> splice.appliesTo(face)).limit(1))
                .map(SpliceEffect::cost)
                .collect(Collectors.joining());
    }

    /**
     * The escalate or entwine mana the modes the cast {@code request} of {@code face} chose owe (CR 702.42a,
     * 702.120a), empty when it has none or its modes aren't chosen yet.
     */
    private String escalateMana(Card face, CastRequest request) {
        EscalateCost escalate = CastAnnouncer.escalateOf(face);
        if (escalate == null || escalate.manaCost() == null || request.isOpen(CastStep.MODES)) {
            return "";
        }
        return additionalSpellCostService.escalateManaSuffix(face, escalate,
                additionalSpellCostService.countChosenModes(face, request.xValue()));
    }

    /**
     * Whether its caster's mana and mana abilities, with what else may pay a part of the spell's total cost (delve,
     * convoke and improvise among them), could pay {@code mana}, a side of an "[A] or [B]" additional cost of the cast
     * {@code request} of {@code face}, beside the mana the cast pays otherwise, its X 0, with the cost changes that
     * apply to it (CR 601.2h).
     */
    boolean manaSidePayable(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                            CastRequest request, PayManaCost mana) {
        CastSource source = gameData.castSourceOf(playerId);
        String cost = CastAnnouncer.paidMana(gameData, face, request, source, physicalCard.getId()) + mana.manaCost();
        // The side's mana counts toward a minimum total cost (CR 601.2f).
        int modifier = castingCostService.getTotalCostChange(gameData, playerId, face, 0, zone, request.kicked(),
                false, cost, 0);
        ManaPool potential = manaToPay(gameData, playerId, face);
        ManaCost total = castingCostService.applyColoredManaCostReductions(gameData, playerId, face,
                new ManaCost(cost.isEmpty() ? "{0}" : cost));
        return castingCostService.canPayTotalMana(gameData, playerId, face, total, modifier, potential,
                spendContext(gameData, playerId, potential, face, source == null ? null : source.resolution()),
                zone == null ? Zone.HAND : zone);
    }

    /**
     * The mana {@code cast} pays rather than its mana cost: the price the effect making it sets, or the one given
     * ({@link Cast#price}), else the mana of the alternative cost it names, "" for one without mana or a cast for nothing (CR 118.9);
     * {@code null} when it pays its mana cost.
     */
    private String paidManaCost(GameData gameData, UUID playerId, Cast cast) {
        CastSource source = gameData.castSourceOf(playerId);
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        if (price != null && !cast.paysManaCost()) {
            return price;
        }
        if (cast.price() != null) {
            return cast.price();
        }
        String named = gameData.resolutionCastAlternativeCostIds.getOrDefault(cast.physicalCard().getId(),
                gameData.announcedAlternativeCostId);
        String alternative = named == null || HandAlternativeCost.MANA_COST_ID.equals(named) ? null
                : castingCostService.alternativeManaCost(gameData, playerId, cast.face(),
                cast.zone() == null ? Zone.HAND : cast.zone(), named);
        // A {0} a permanent offers applies by itself while the cast names no cost (CR 118.9a).
        boolean castForNothing = named == null && cast.paysManaCost()
                && CastAnnouncer.announcedX(cast.physicalCard(), cast.face(), cast.request()) == 0
                && castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, cast.face(),
                cast.zone() == null ? Zone.HAND : cast.zone());
        return alternative != null ? alternative : cast.paysManaCost() && !castForNothing ? null : "";
    }

    /**
     * How {@code playerId} may spend the mana of {@code pool} on {@code face}, with mana spent as though it were mana
     * of any type when the cast {@code resolution} makes says so (CR 609.4b); {@code resolution} {@code null} for a cast
     * no effect makes.
     */
    ManaSpendContext spendContext(GameData gameData, UUID playerId, ManaPool pool, Card face,
                                  CastSource.ResolutionCast resolution) {
        return spendContext(gameData, playerId, pool, face, false, resolution);
    }

    /**
     * {@link #spendContext(GameData, UUID, ManaPool, Card, CastSource.ResolutionCast)} for {@code face} cast kicked
     * when {@code kicked}, which mana spendable only on kicked spells may pay for.
     */
    ManaSpendContext spendContext(GameData gameData, UUID playerId, ManaPool pool, Card face, boolean kicked,
                                  CastSource.ResolutionCast resolution) {
        ManaPaidFor.Spell spell = ManaPaidFor.Spell.of(face, kicked, 0);
        if (manaSpendRules == null || resolution == null || !resolution.anyManaType()) {
            return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, spell);
        }
        return manaSpendRules.contextFor(gameData, playerId, pool, spell,
                com.github.laxika.magicalvibes.model.ManaSpendPermissions.of(
                        com.github.laxika.magicalvibes.model.AnyManaSpending.AS_THOUGH_ANY_COLOR));
    }

    private static String cards(int count) {
        return count == 1 ? "card" : "cards";
    }

    private static String permanents(String description) {
        return description == null ? "permanents" : description;
    }

    private static String permanent(String description) {
        return description == null ? "a permanent" : description;
    }
}
