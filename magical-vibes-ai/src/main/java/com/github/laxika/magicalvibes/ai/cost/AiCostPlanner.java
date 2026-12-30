package com.github.laxika.magicalvibes.ai.cost;

import com.github.laxika.magicalvibes.ai.AiCastPayment;
import com.github.laxika.magicalvibes.ai.AiManaManager;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardCostReduction;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.MultiGraveyardChoiceContext;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCostQuestions;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Chooses what an AI's cast pays its costs with: the objects a cost takes, always picked from the candidates and
 * bounds the engine offers for it ({@link CostCandidates}, or the cast session's own prompt for it), never judged for
 * legality here (CR 601.2b, 601.2h). One strategy for every AI and the simulator:
 *
 * <ul>
 *   <li>a cost that must be paid takes as few objects as its bounds allow, the least valuable first: permanents by
 *       mana value plus power and toughness (a token a little less), but one that sacrifices itself for mana the cast
 *       needs last ({@link #neededBesideGivenUp}), and those tapped leave the mana the cast needs
 *       ({@link #tapsSparingMana}), for waterbend also what the taps leave of its own mana
 *       ({@link #waterbendTaps}), hand cards by
 *       {@link CostValuation#handCardValue}, graveyard cards by mana value; a behold takes a hand card before it names
 *       a permanent, which stays on the battlefield (CR 701.4a);</li>
 *   <li>a cost whose spell reads the power of the creature it chooses or reveals (Close Encounter, Monstrous
 *       Emergence) takes the greatest power;</li>
 *   <li>an "[A] or [B]" cost discards when it can, else gives up other objects, else pays mana, and life only when
 *       nothing else pays, nor taps what the mana needs while mana pays; but the life a permanent offers to take for mana (the Defilers) is paid whenever it leaves
 *       some ({@link #costWay});</li>
 *   <li>a creature type choice names the type most of its caster's creatures have
 *       ({@link #chooseCreatureType});</li>
 *   <li>a cost its caster may decline is paid only when {@link CostValuation#worthPaying} says so: tapping or returning
 *       any number of permanents then takes all of them, teamwork the least valuable creatures that reach its power,
 *       evidence the cheapest cards that reach its total mana value (CR 701.59a);</li>
 *   <li>a cost whose cards must have a number of card types among them (Nethergoyf's escape) takes, one by one, the
 *       card that adds the most types, the cheapest of those;</li>
 *   <li>a forage exiles its three cheapest graveyard cards when it can, else sacrifices a Food (CR 701.61a); convoke
 *       taps the fewest creatures the cast names itself (CR 702.51a), or more when its caster's own mana sources can't
 *       pay the rest ({@link #convoke}); delve exiles the fewest cards the mana needs, the
 *       lowest mana value first (CR 702.66a), counting only the mana its caster knows how to make, as any cost whose
 *       cards reduce the mana does ({@link #coveringMana}); a sacrifice that reduces the mana takes the fewest permanents
 *       that leave mana for the rest ({@link #sacrificesCoveringMana}).</li>
 * </ul>
 *
 * Stateless and deterministic: ties keep the order the engine offers the candidates in.
 */
public final class AiCostPlanner {

    /** How many sets of permanents to tap {@link #tapsBesideMana} tries at most. */
    private static final int MOST_TAP_SETS = 64;

    private final GameQueryService gameQueryService;
    private final CastingCostService castingCostService;
    private final AiManaManager manaManager;
    private final CostValuation valuation;

    public AiCostPlanner(GameQueryService gameQueryService, CastingCostService castingCostService,
                         AiManaManager manaManager, CostValuation valuation) {
        this.gameQueryService = gameQueryService;
        this.castingCostService = castingCostService;
        this.manaManager = manaManager;
        this.valuation = valuation;
    }

    /**
     * The objects {@code playerId} names for {@code part}, a cost of their cast of {@code spell}: ids of its permanents,
     * cards or cards in exile, an empty list for a declined optional cost, or {@code null} when the candidates can't
     * pay it.
     */
    public List<UUID> choose(GameData gameData, UUID playerId, Card spell, CostCandidates part) {
        return choose(gameData, playerId, spell, part, null);
    }

    /** {@link #choose(GameData, UUID, Card, CostCandidates)} for the stopped {@code cast}, or for a plain cast from hand. */
    private List<UUID> choose(GameData gameData, UUID playerId, Card spell, CostCandidates part,
                              GameData.SpellCastReplay cast) {
        Object cost = costRecord(gameData, playerId, spell, part.key());
        if (cost instanceof ForageCost || part.action() == CostAction.FORAGE) {
            return forage(gameData, part);
        }
        if (cost instanceof WaterbendCost waterbend) {
            List<UUID> taps = waterbendTaps(gameData, playerId, spell, part,
                    waterbend.effectiveAmount(cast == null ? 0 : cast.request().xValue()),
                    leastPayment(gameData, playerId, spell, cast), 0);
            if (taps != null) {
                return taps;
            }
        }
        if (cost instanceof SacrificeCreaturesForCostReductionEffect) {
            List<UUID> sacrifices = reducingSacrifices(gameData, playerId, spell, part, cast);
            if (sacrifices != null) {
                return sacrifices;
            }
        }
        part = coveringMana(gameData, playerId, part);
        if (part.minimum() == 0 && !valuation.worthPaying(gameData, playerId, spell, part, cost)) {
            return List.of();
        }
        boolean optional = part.minimum() == 0;
        if (optional && part.maximum() > 0 && part.minimumTotalManaValue() == null && !scalesWithCount(cost)) {
            part = atLeastOne(part);
        }
        if (part.minimumTotalManaValue() != null) {
            return evidence(gameData, part);
        }
        if (part.minimumCardTypes() > 0) {
            return cardTypes(gameData, playerId, part);
        }
        if (part.minimum() == 0 && scalesWithCount(cost)) {
            Set<UUID> kept = neededForMana(gameData, playerId, spell, part.objectIds(), part);
            return part.objectIds().stream().filter(id -> !kept.contains(id)).limit(part.maximum()).toList();
        }
        List<UUID> ranked = readsChosenPower(cost) ? greatestPowerFirst(gameData, part)
                : part.action() == CostAction.BEHOLD ? handCardsFirst(gameData, playerId, part)
                : cheapestFirst(gameData, playerId, part);
        if (tapsExactly(part)) {
            List<UUID> sparing = tapsSparingMana(gameData, playerId, ranked, part.minimum(),
                    leastPayment(gameData, playerId, spell, cast), 0);
            if (sparing != null) {
                return sparing;
            }
        }
        Set<UUID> kept = new HashSet<>(neededForMana(gameData, playerId, spell, ranked, part));
        if (part.minimum() > 0 && givesUp(part.action())) {
            kept.addAll(neededBesideGivenUp(gameData, playerId, ranked, part.minimum(),
                    leastPayment(gameData, playerId, spell, cast), 0));
        }
        if (!kept.isEmpty()) {
            ranked = Stream.concat(ranked.stream().filter(id -> !kept.contains(id)),
                    ranked.stream().filter(kept::contains)).toList();
        }
        List<UUID> chosen = fewest(gameData, ranked, part);
        return chosen == null && optional ? List.of() : chosen;
    }

    /**
     * {@code part} taking at least as many cards as leave mana {@code playerId}'s sources can pay, when its cards
     * reduce the cast's mana. The minimum the engine offers also counts mana the AI doesn't make (a creature's it would
     * have to sacrifice) or can't make all at once, so the payment step would give up a cast paying no more. Unchanged
     * when no number of cards is enough.
     */
    private CostCandidates coveringMana(GameData gameData, UUID playerId, CostCandidates part) {
        CardCostReduction reduction = part.reduction();
        if (reduction == null) {
            return part;
        }
        int most = Math.min(part.maximum(), part.cards().size());
        for (int cards = part.minimum(); cards <= most; cards++) {
            if (manaManager.canPay(gameData, playerId, reduction.dueWith(cards), reduction.namedPermanents())) {
                return cards == part.minimum() ? part : part.withMinimum(cards);
            }
        }
        return part;
    }

    /**
     * What the stopped {@code cast} of {@code spell}, or a plain cast from hand, sacrifices for {@code part} to reduce
     * its cost ({@link #sacrificesCoveringMana}); {@code null} when nothing it may sacrifice leaves mana that pays it,
     * or when that isn't judged: for an alternative cost, or beside convoke or improvise.
     */
    private List<UUID> reducingSacrifices(GameData gameData, UUID playerId, Card spell, CostCandidates part,
                                          GameData.SpellCastReplay cast) {
        CastCosts.PayableCost cost = payableCost(gameData, playerId, spell, part.key());
        CastCostQuestions.LeastPayment owed = leastPayment(gameData, playerId, spell, cast);
        if (cost == null || owed == null || !owed.keywords().isEmpty() || cast != null
                && AiCastPayment.paidAlternativeCost(gameQueryService, gameData, playerId, cast, spell) != null) {
            return null;
        }
        CostCandidates reducing = castingCostService.costCandidates(gameData, playerId, spell,
                cast == null ? Zone.HAND : AiCastPayment.castZone(cast),
                cast == null ? CastRequest.builder().build() : cast.request(), cost);
        return reducing == null || reducing.reduction() == null ? null
                : sacrificesCoveringMana(gameData, playerId, part.withReduction(reducing.reduction()), 0);
    }

    /**
     * The fewest permanents of {@code part}, the least valuable first, whose sacrifice takes enough off the cast's mana
     * for {@code playerId}'s sources to pay the rest and {@code additionalGeneric} more generic mana. A permanent gives
     * its mana before it is sacrificed, but not by sacrificing itself (CR 601.2g, 601.2h). {@code null} when none do.
     */
    private List<UUID> sacrificesCoveringMana(GameData gameData, UUID playerId, CostCandidates part,
                                              int additionalGeneric) {
        CardCostReduction reduction = part.reduction();
        List<UUID> ranked = cheapestFirst(gameData, playerId, part);
        Set<UUID> leavingForMana = ranked.stream().filter(id -> {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            return permanent != null && manaManager.leavesBattlefieldForMana(gameData, permanent);
        }).collect(Collectors.toSet());
        for (int count = part.minimum(); count <= Math.min(part.maximum(), ranked.size()); count++) {
            ManaDue due = reduction.dueWith(count).withMoreGeneric(additionalGeneric);
            if (!manaManager.canPay(gameData, playerId, due, reduction.namedPermanents())) {
                continue;
            }
            Set<UUID> sacrificed = new LinkedHashSet<>();
            for (UUID id : ranked) {
                if (sacrificed.size() == count) {
                    break;
                }
                sacrificed.add(id);
                if (leavingForMana.contains(id) && !manaManager.canPay(gameData, playerId, due,
                        reduction.namedPermanents(), sacrificed)) {
                    sacrificed.remove(id);
                }
            }
            if (sacrificed.size() == count && manaManager.canPay(gameData, playerId, due,
                    reduction.namedPermanents(), sacrificed)) {
                return List.copyOf(sacrificed);
            }
        }
        return null;
    }

    /** Whether {@code card}, or its back face, may be cast with permanents sacrificed to reduce its cost. */
    static boolean sacrificesToReduceCost(Card card) {
        return card.getStaticEffects().stream().anyMatch(SacrificeCreaturesForCostReductionEffect.class::isInstance)
                || card.getBackFaceCard() != null && sacrificesToReduceCost(card.getBackFaceCard());
    }

    /**
     * Whether the cast {@code request} announces of the spell {@code owed} is for needs permanents sacrificed to reduce
     * its cost, but none of those it may sacrifice leave mana that pays the rest.
     */
    private boolean reductionTakesNeededMana(GameData gameData, UUID playerId, Zone zone, CastRequest request,
                                             CastCostQuestions.LeastPayment owed, int additionalGeneric) {
        if (!owed.keywords().isEmpty()) {
            return false;
        }
        for (CastCosts.PayableCost cost : castingCostService.additionalCostParts(gameData, playerId, owed.spell())) {
            if (cost.cost() instanceof SacrificeCreaturesForCostReductionEffect && !request.names(cost.key())) {
                CostCandidates part = castingCostService.costCandidates(gameData, playerId, owed.spell(), zone,
                        request, cost);
                if (part != null && part.reduction() != null
                        && sacrificesCoveringMana(gameData, playerId, part, additionalGeneric) == null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The creature type {@code playerId} names for a creature type choice of their cast: of {@code types}, those it
     * offers, the one most of the creatures they control have, ties going to the type the engine offers first (that of
     * the most creatures on the battlefield); {@code null} when it offers none.
     */
    public CardSubtype chooseCreatureType(GameData gameData, UUID playerId, List<CardSubtype> types) {
        List<Permanent> creatures = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent)).toList();
        CardSubtype best = null;
        long bestCount = -1;
        for (CardSubtype type : types) {
            long count = creatures.stream().filter(creature -> gameQueryService
                    .effectiveCreatureSubtypes(gameData, creature).contains(type)).count();
            if (count > bestCount) {
                best = type;
                bestCount = count;
            }
        }
        return best;
    }

    /**
     * {@code playerId}'s answer to {@code asked}, the prompt of {@code question} for a cost of their cast: the objects
     * {@link #choose} picks from the ones it offers, or for convoke those {@link #convoke} does. {@code null} when the
     * prompt asks no cost, or none this planner answers.
     */
    public InteractionAnswer answer(GameData gameData, UUID playerId, StoppedCastQuestion question,
                                    PendingInteraction asked) {
        if (question == null) {
            return null;
        }
        Card spell = question.spell(gameData);
        return switch (asked) {
            case PendingInteraction.ColorChoice choice
                    when choice.context() instanceof ChoiceContext.CastStepChoice step -> {
                String key = step.step() == CastStep.COST_WAY ? costWay(gameData, playerId, spell, choice, step)
                        : step.step() == CastStep.COSTS && Integer.valueOf(ChoiceContext.CastStepChoice.CREATURE_TYPE)
                        .equals(step.answers().get(ChoiceContext.CastStepChoice.COST_QUESTION))
                        ? creatureType(gameData, playerId, choice, step)
                        : declinesWaterbend(gameData, playerId, spell, step) ? CastAnnouncer.DONT_WATERBEND : null;
                yield key == null ? null : new InteractionAnswer.ListOptionChosen(key);
            }
            case PendingInteraction.XValueChoice choice when choice.castStep() != null
                    && choice.castStep().step() == CastStep.X && waterbendsX(spell) ->
                    new InteractionAnswer.NumberChosen(greatestPayableX(gameData, playerId, question, choice));
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.CastStepConvoke convoke ->
                    new InteractionAnswer.PermanentsChosen(convoke(gameData, playerId, spell, choice, convoke));
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.CastStepCosts costs -> {
                List<UUID> offered = new ArrayList<>(choice.validIds() == null ? List.of() : choice.validIds());
                if (choice.validCardIds() != null) {
                    offered.addAll(choice.validCardIds());
                }
                CostCandidates part = offered(gameData, playerId, spell, costs.key(), offered, costs.minimum(),
                        choice.maxCount(), costs.minimumTotalPower());
                List<UUID> chosen = costs.forage() ? forage(gameData, part) : choose(gameData, playerId, spell, part,
                        question.cast());
                yield chosen == null ? null : new InteractionAnswer.PermanentsChosen(chosen);
            }
            case PendingInteraction.PermanentChoice choice
                    when choice.context() instanceof PermanentChoiceContext.CastCostChoice cost -> {
                List<UUID> chosen = choose(gameData, playerId, spell, offered(gameData, playerId, spell, cost.key(),
                        List.copyOf(choice.validIds()), 1, 1, 0), question.cast());
                yield chosen == null || chosen.isEmpty() ? null : new InteractionAnswer.PermanentChosen(chosen.getFirst());
            }
            case PendingInteraction.MultiGraveyardChoice choice
                    when choice.context() instanceof MultiGraveyardChoiceContext.CastCostCards cards ->
                    answerCostCards(gameData, playerId, spell, choice, cards);
            case PendingInteraction.DiscardChoice discard when discard.followUp().castCostReplay() != null ->
                    discardCost(gameData, playerId, discard);
            default -> null;
        };
    }

    /**
     * The greatest X of those {@code choice}, the X step of the stopped cast {@code question} asks about, offers that
     * {@code playerId} can pay for. The step bounds the X of a waterbend cost by all the caster's mana and all their
     * artifacts and creatures, though one of those gives no mana once it is tapped for the waterbend (CR 601.2g,
     * 701.67a). The least it offers when no X can be paid; its greatest for any other spell.
     */
    public int greatestPayableX(GameData gameData, UUID playerId, StoppedCastQuestion question,
                                PendingInteraction.XValueChoice choice) {
        Card spell = question == null ? null : question.spell(gameData);
        if (!waterbendsX(spell)) {
            return choice.maxValue();
        }
        int x = choice.maxValue();
        while (x > choice.minValue() && !paysWaterbends(gameData, playerId, spell, question.cast().withRequest(
                question.cast().request().toBuilder().xValue(x).build()))) {
            x--;
        }
        return x;
    }

    private static boolean waterbendsX(Card spell) {
        return spell != null && spell.getCastingCosts().stream()
                .anyMatch(cost -> cost instanceof WaterbendCost waterbend && waterbend.scalesWithX());
    }

    /** Whether {@code playerId} can pay every waterbend cost with X {@code cast} of {@code spell} announces. */
    private boolean paysWaterbends(GameData gameData, UUID playerId, Card spell, GameData.SpellCastReplay cast) {
        CastCostQuestions.LeastPayment owed = leastPayment(gameData, playerId, spell, cast);
        return castingCostService.additionalCostParts(gameData, playerId, spell).stream()
                .filter(part -> part.cost() instanceof WaterbendCost waterbend && waterbend.scalesWithX())
                .allMatch(part -> paysWaterbend(gameData, playerId, spell, AiCastPayment.castZone(cast),
                        cast.request(), part, owed, 0));
    }

    /**
     * Whether {@code step} asks {@code playerId} to pay an optional waterbend cost of {@code spell} they can't: the
     * engine offers it by mana their artifacts and creatures no longer give once tapped for it.
     */
    private boolean declinesWaterbend(GameData gameData, UUID playerId, Card spell,
                                      ChoiceContext.CastStepChoice step) {
        Integer position = step.answers().get(ChoiceContext.CastStepChoice.COST_POSITION);
        if (step.step() != CastStep.COSTS || position == null || !step.answers().containsKey(CastAnnouncer.DONT_WATERBEND)) {
            return false;
        }
        CastCosts.PayableCost part = payableCost(gameData, playerId, spell, CostKey.additional(position));
        return part != null && part.cost() instanceof WaterbendCost
                && !paysWaterbend(gameData, playerId, spell, AiCastPayment.castZone(step.cast()),
                step.cast().request(), part, leastPayment(gameData, playerId, spell, step.cast()), 0);
    }

    /**
     * Whether {@code playerId} can pay {@code cost}, a waterbend cost of their cast of {@code spell} from {@code zone}
     * as {@code request} announces it, beside {@code owed} and {@code additionalGeneric} more generic mana.
     */
    private boolean paysWaterbend(GameData gameData, UUID playerId, Card spell, Zone zone, CastRequest request,
                                  CastCosts.PayableCost cost, CastCostQuestions.LeastPayment owed,
                                  int additionalGeneric) {
        CostCandidates part = castingCostService.costCandidates(gameData, playerId, spell, zone, request, cost);
        return part == null || waterbendTaps(gameData, playerId, spell, part,
                ((WaterbendCost) cost.cost()).effectiveAmount(request.xValue()), owed, additionalGeneric) != null;
    }

    /**
     * The fewest artifacts and creatures of {@code part}, the candidates of a waterbend cost of {@code amount} generic
     * mana, that leave {@code playerId} mana sources paying the rest of it with {@code owed} and
     * {@code additionalGeneric} more generic mana, the least valuable first; {@code null} when none do.
     */
    private List<UUID> waterbendTaps(GameData gameData, UUID playerId, Card spell, CostCandidates part, int amount,
                                     CastCostQuestions.LeastPayment owed, int additionalGeneric) {
        List<UUID> ranked = cheapestFirst(gameData, playerId, part);
        int most = Math.min(amount, Math.min(part.maximum(), ranked.size()));
        for (int count = part.minimum(); count <= most; count++) {
            List<UUID> taps = tapsSparingMana(gameData, playerId, ranked, count, owed,
                    additionalGeneric + amount - count);
            if (taps != null) {
                return taps;
            }
        }
        return null;
    }

    /**
     * The permanents tapped for the convoke or improvise {@code asked} asks: the fewest it names itself. That count
     * includes mana the AI doesn't make (a creature's it would have to sacrifice) or can't make all at once, and
     * the mana of the permanents it names, so when its mana sources can't pay the rest, more of those {@code choice}
     * offers until they can, or else others that can ({@link #tapsBesideMana}).
     */
    private List<UUID> convoke(GameData gameData, UUID playerId, Card spell,
                               PendingInteraction.MultiPermanentChoice choice,
                               MultiPermanentChoiceContext.CastStepConvoke asked) {
        if (spell == null || paysBesideConvoke(gameData, playerId, spell, asked, asked.fewest())) {
            return asked.fewest();
        }
        List<UUID> tapped = new ArrayList<>(asked.fewest());
        for (UUID id : choice.validIds()) {
            if (tapped.size() >= choice.maxCount()) {
                break;
            }
            if (tapped.contains(id)) {
                continue;
            }
            tapped.add(id);
            if (paysBesideConvoke(gameData, playerId, spell, asked, tapped)) {
                for (UUID each : List.copyOf(tapped)) {
                    List<UUID> fewer = tapped.stream().filter(kept -> !kept.equals(each)).toList();
                    if (fewer.size() >= asked.minimum()
                            && paysBesideConvoke(gameData, playerId, spell, asked, fewer)) {
                        tapped = new ArrayList<>(fewer);
                    }
                }
                return List.copyOf(tapped);
            }
        }
        Map<UUID, Set<ManaColor>> helpers = convokeHelpers(gameData, playerId, asked.keywords());
        helpers.keySet().retainAll(choice.validIds());
        List<UUID> others = tapsBesideMana(gameData, playerId, spell, new ManaCost(asked.totalCost()),
                asked.additionalGeneric(), announcedX(spell, asked), lifeBeside(gameData, playerId, spell, asked),
                helpers);
        return others == null || others.size() < asked.minimum() || others.size() > choice.maxCount()
                ? asked.fewest() : others;
    }

    /**
     * Whether {@code pool}, holding the mana of every source {@code playerId} has, and the permanents they could tap for
     * convoke or improvise seem to pay for their cast of {@code spell}, while the AI's payment of it would fail:
     * a permanent would be tapped for its mana and for the spell both (CR 702.51a, 702.126a), a source would give the
     * mana of more than one of its options, or the AI's last life would go for Phyrexian mana
     * ({@link AiManaManager#withinSpareLife}) or for the mana abilities beside the life the cast itself takes.
     * {@code owed} and {@code additionalGeneric} more generic mana are the total cost. False when something else must be what makes it payable.
     *
     * @param hypothetical whether {@code pool} holds mana of sources that aren't on the battlefield yet, so that only
     *                     the life is judged
     */
    boolean onlySeemsPayable(GameData gameData, UUID playerId, CastCostQuestions.LeastPayment owed,
                             int additionalGeneric, ManaPool pool, boolean hypothetical) {
        Card spell = owed.spell();
        int generic = owed.additionalGeneric() + additionalGeneric;
        Map<UUID, Set<ManaColor>> helpers = convokeHelpers(gameData, playerId, owed.keywords());
        if (!paysWithTaps(gameData, playerId, spell, owed.mana(), generic, pool, helpers.values())) {
            return false;
        }
        return manaManager.withinSpareLife(gameData, playerId, owed.mana(), owed.life()).stream()
                .noneMatch(paid -> hypothetical
                        ? paysWithTaps(gameData, playerId, spell, paid.cost(), generic, pool, helpers.values())
                        : paysWithMana(gameData, playerId, spell, paid.cost(), generic, owed.x(), paid.life(), pool)
                        || !helpers.isEmpty() && tapsBesideMana(gameData, playerId, spell, paid.cost(), generic,
                        owed.x(), paid.life(), helpers) != null);
    }

    /**
     * Whether the mana sources of {@code playerId}, all of whose mana {@code pool} holds, pay the cost of {@code spell}:
     * by the plan the payment step looks for when {@code pool} is an upper bound. {@code x} of the
     * {@code additionalGeneric} mana is the spell's X, which only some colors may pay for some spells, and {@code life}
     * the life its cast pays besides.
     */
    private boolean paysWithMana(GameData gameData, UUID playerId, Card spell, ManaCost cost, int additionalGeneric,
                                 int x, int life, ManaPool pool) {
        return pool.isUpperBound()
                ? manaManager.canPay(gameData, playerId,
                manaManager.dueFor(gameData, playerId, spell, cost, x, additionalGeneric).besidesLife(life), Set.of())
                : paysWithTaps(gameData, playerId, spell, cost, additionalGeneric, pool, List.of());
    }

    /**
     * The permanents {@code playerId} may tap for {@code keywords}, each with the colors it may pay beside generic
     * mana: creatures for convoke (CR 702.51a), artifacts for improvise (CR 702.126a).
     */
    private Map<UUID, Set<ManaColor>> convokeHelpers(GameData gameData, UUID playerId, Set<Keyword> keywords) {
        Map<UUID, Set<ManaColor>> helpers = new LinkedHashMap<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            List<Set<ManaColor>> asCreature = keywords.contains(Keyword.CONVOKE)
                    ? castingCostService.convokeColors(gameData, List.of(permanent)) : List.of();
            if (!asCreature.isEmpty()) {
                helpers.put(permanent.getId(), asCreature.getFirst());
            } else if (keywords.contains(Keyword.IMPROVISE) && gameQueryService.isArtifact(gameData, permanent)
                    && !permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                    && !gameQueryService.cantBeChosen(gameData, permanent)) {
                helpers.put(permanent.getId(), Set.of());
            }
        }
        return helpers;
    }

    /**
     * Permanents of {@code helpers} (each with the colors it may pay) that pay {@code cost} and {@code
     * additionalGeneric} more generic mana, {@code x} of it for X, together with the mana of {@code playerId}'s other
     * sources, which leave {@code life} life to pay besides, none of them needless; {@code null} when there are none.
     * Those that make no mana are used first, then as few mana sources as pay it, alike ones being tried once. After {@value #MOST_TAP_SETS} sets it gives up on
     * finding the best and names the last one tried.
     */
    private List<UUID> tapsBesideMana(GameData gameData, UUID playerId, Card spell, ManaCost cost,
                                      int additionalGeneric, int x, int life, Map<UUID, Set<ManaColor>> helpers) {
        return tapsBesideMana(gameData, playerId, spell, cost, additionalGeneric, x, life, helpers, Set.of());
    }

    /** {@link #tapsBesideMana} with {@code spent}, none of them among {@code helpers}, tapped for another cost. */
    private List<UUID> tapsBesideMana(GameData gameData, UUID playerId, Card spell, ManaCost cost,
                                      int additionalGeneric, int x, int life, Map<UUID, Set<ManaColor>> helpers,
                                      Set<UUID> spent) {
        int everyMana = manaManager.buildVirtualManaPoolForCast(gameData, playerId, spent).getMostMana();
        List<UUID> manaless = new ArrayList<>();
        Map<List<Object>, List<UUID>> sources = new LinkedHashMap<>();
        helpers.forEach((id, colors) -> {
            int otherMana = manaManager.buildVirtualManaPoolForCast(gameData, playerId, union(spent, List.of(id)))
                    .getMostMana();
            if (otherMana == everyMana) {
                manaless.add(id);
            } else {
                String name = gameQueryService.findPermanentById(gameData, id).getCard().getName();
                sources.computeIfAbsent(List.of(name, colors, otherMana), alike -> new ArrayList<>()).add(id);
            }
        });
        List<List<UUID>> sets = new ArrayList<>(List.of(manaless));
        for (List<UUID> alike : sources.values()) {
            for (List<UUID> set : List.copyOf(sets)) {
                for (int count = 1; count <= alike.size() && sets.size() < MOST_TAP_SETS; count++) {
                    sets.add(Stream.concat(set.stream(), alike.stream().limit(count)).toList());
                }
            }
        }
        sets.sort(Comparator.comparingInt(List::size));
        List<UUID> found = sets.stream()
                .filter(set -> paysBesideTaps(gameData, playerId, spell, cost, additionalGeneric, x, life, helpers,
                        set, spent))
                .findFirst().orElse(sets.size() < MOST_TAP_SETS ? null : sets.getLast());
        if (found == null) {
            return null;
        }
        for (UUID each : found.reversed()) {
            List<UUID> fewer = found.stream().filter(kept -> !kept.equals(each)).toList();
            if (paysBesideTaps(gameData, playerId, spell, cost, additionalGeneric, x, life, helpers, fewer, spent)) {
                found = fewer;
            }
        }
        return found;
    }

    /**
     * Whether {@code tapped} of {@code helpers} pay the cost with the mana of the other sources: by the plan the payment
     * step looks for once they have paid their part, when those sources' mana is an upper bound. {@code spent} are
     * tapped for another cost.
     */
    private boolean paysBesideTaps(GameData gameData, UUID playerId, Card spell, ManaCost cost, int additionalGeneric,
                                   int x, int life, Map<UUID, Set<ManaColor>> helpers, List<UUID> tapped,
                                   Set<UUID> spent) {
        Set<UUID> unavailable = union(spent, tapped);
        ManaPool pool = manaManager.buildVirtualManaPoolForCast(gameData, playerId, unavailable);
        ManaPaidFor.Spell paidFor = ManaPaidFor.Spell.of(spell, false, x);
        ManaSpendContext context = manaManager.contextFor(gameData, playerId, pool, paidFor);
        List<ManaColor> paid = ConvokePaymentSupport.chooseOfAny(cost, pool, context, additionalGeneric,
                tapped.stream().map(helpers::get).toList());
        return paid != null && (!pool.isUpperBound() || manaManager.canPay(gameData, playerId,
                ManaDue.of(cost, 0, additionalGeneric, paid, paidFor, context.permissions()).besidesLife(life),
                unavailable));
    }

    private static Set<UUID> union(Set<UUID> ids, Collection<UUID> more) {
        Set<UUID> all = new HashSet<>(ids);
        all.addAll(more);
        return all;
    }

    /** Whether {@code pool} and permanents paying {@code colors} or generic mana pay the cost of {@code spell}. */
    private boolean paysWithTaps(GameData gameData, UUID playerId, Card spell, ManaCost cost, int additionalGeneric,
                                 ManaPool pool, Collection<Set<ManaColor>> colors) {
        return ConvokePaymentSupport.chooseOfAny(cost, pool,
                manaManager.contextFor(gameData, playerId, pool, new ManaPaidFor.Spell(spell)),
                additionalGeneric, List.copyOf(colors)) != null;
    }

    /** The X of the cast {@code asked} asks for when only some colors may pay it, else 0. */
    private static int announcedX(Card spell, MultiPermanentChoiceContext.CastStepConvoke asked) {
        return spell.hasXColorRestriction() ? Math.max(0, asked.cast().request().xValue()) : 0;
    }

    /** The life the cast {@code asked} asks for pays besides its mana. */
    private int lifeBeside(GameData gameData, UUID playerId, Card spell,
                           MultiPermanentChoiceContext.CastStepConvoke asked) {
        CastCostQuestions.LeastPayment owed = leastPayment(gameData, playerId, spell, asked.cast());
        return owed == null ? 0 : owed.life();
    }

    /** Whether {@code playerId}'s other mana sources pay what {@code tapped} leave of the cost {@code asked} names. */
    private boolean paysBesideConvoke(GameData gameData, UUID playerId, Card spell,
                                      MultiPermanentChoiceContext.CastStepConvoke asked, List<UUID> tapped) {
        ManaCost cost = new ManaCost(asked.totalCost());
        Map<ManaColor, Integer> colored = new EnumMap<>(ManaColor.class);
        colored.putAll(cost.getColoredCosts());
        int generic = cost.getGenericCost() + asked.additionalGeneric();
        List<ManaColor> paid = new ArrayList<>();
        for (UUID id : tapped) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            ManaColor color = permanent == null || !asked.keywords().contains(Keyword.CONVOKE)
                    || !gameQueryService.isCreature(gameData, permanent) ? null
                    : gameQueryService.getEffectiveColors(gameData, permanent).stream()
                            .map(own -> ManaColor.fromCode(own.getCode()))
                            .filter(own -> colored.getOrDefault(own, 0) > 0).findFirst().orElse(null);
            if (color != null) {
                colored.merge(color, -1, Integer::sum);
            } else if (--generic < 0) {
                return false;
            }
            paid.add(color);
        }
        return manaManager.canPay(gameData, playerId, ManaDue.of(cost, 0, asked.additionalGeneric(), paid,
                ManaPaidFor.Spell.of(spell, false, announcedX(spell, asked)), asked.spendContext().permissions())
                .besidesLife(lifeBeside(gameData, playerId, spell, asked)), Set.copyOf(tapped));
    }

    /**
     * The side of an "[A] or [B]" cost {@code playerId} pays, of those {@code choice} offers, as its key; {@code null}
     * when none of them is a side of {@code spell}'s cost.
     */
    private String costWay(GameData gameData, UUID playerId, Card spell, PendingInteraction.ColorChoice choice,
                           ChoiceContext.CastStepChoice step) {
        Integer position = step.answers().get(ChoiceContext.CastStepChoice.COST_POSITION);
        if (spell == null || position == null) {
            return null;
        }
        List<Object> ownSides = ownSides(spell);
        List<CastCosts.PayableCost> parts = castingCostService.additionalCostParts(gameData, playerId, spell);
        boolean takesLastLife = !manaForLastLife(gameData, playerId, spell, parts).isEmpty();
        CastCostQuestions.LeastPayment owed = leastPayment(gameData, playerId, spell, step.cast());
        String best = null;
        int bestRank = Integer.MAX_VALUE;
        for (CastCosts.PayableCost part : parts) {
            if (part.key().group() != CostKey.Group.ADDITIONAL || part.key().part() != position
                    || !part.key().choosesAlternative()) {
                continue;
            }
            String key = choice.keys().stream()
                    .filter(offered -> !choice.disabledOptions().contains(offered)
                            && Integer.valueOf(part.key().alternative()).equals(step.answers().get(offered)))
                    .findFirst().orElse(null);
            int rank = switch (part.cost()) {
                case PayLifeCost life -> ownSides.contains(life) || takesLastLife ? 4 : 0;
                case DiscardCardTypeCost ignored -> 1;
                case PayManaCost ignored -> 3;
                case null, default -> part.action() == CostAction.TAP && owed != null
                        && takesNeededMana(gameData, playerId, spell, AiCastPayment.castZone(step.cast()),
                        step.cast().request(), null, part, owed, 0) ? 4 : 2;
            };
            if (key != null && rank < bestRank) {
                best = key;
                bestRank = rank;
            }
        }
        return best;
    }

    /**
     * The mana sides an AI pays of the costs permanents add to {@code spell}, of those {@code parts} lists, that take
     * life or mana (the Defilers), when the life they offer to take together would be its last; empty when it pays
     * the life.
     */
    static List<CostKey> manaForLastLife(GameData gameData, UUID playerId, Card spell,
                                         List<CastCosts.PayableCost> parts) {
        List<Object> ownSides = ownSides(spell);
        Set<Integer> offers = new HashSet<>();
        int life = 0;
        for (CastCosts.PayableCost part : parts) {
            if (part.cost() instanceof PayLifeCost cost && part.key().choosesAlternative()
                    && !ownSides.contains(cost)) {
                offers.add(part.key().part());
                life += cost.amount() instanceof Fixed fixed ? fixed.value() : 0;
            }
        }
        return offers.isEmpty() || gameData.getLife(playerId) > life ? List.of() : parts.stream()
                .filter(part -> part.cost() instanceof PayManaCost && part.key().choosesAlternative()
                        && offers.contains(part.key().part()))
                .map(CastCosts.PayableCost::key).toList();
    }

    /** The sides of the "[A] or [B]" costs {@code spell} has itself. */
    private static List<Object> ownSides(Card spell) {
        return spell.getCastingCosts().stream().filter(AnyOfCost.class::isInstance)
                .flatMap(cost -> ((AnyOfCost) cost).alternatives().stream()).map(Object.class::cast).toList();
    }

    /** The key of the creature type {@link #chooseCreatureType} picks among those {@code choice} offers. */
    private String creatureType(GameData gameData, UUID playerId, PendingInteraction.ColorChoice choice,
                                ChoiceContext.CastStepChoice step) {
        List<CardSubtype> types = choice.keys().stream().map(step.answers()::get)
                .filter(ordinal -> ordinal != null && ordinal != ChoiceContext.CastStepChoice.NONE)
                .map(ordinal -> CardSubtype.values()[ordinal]).toList();
        CardSubtype type = chooseCreatureType(gameData, playerId, types);
        return type == null ? null : choice.keys().stream()
                .filter(key -> Integer.valueOf(type.ordinal()).equals(step.answers().get(key)))
                .findFirst().orElse(null);
    }

    /**
     * Whether {@code cost} taps or returns any number of permanents: its spell counts them (Burn at the Stake, Infernal
     * Harvest), so a paid one takes all it may.
     */
    static boolean scalesWithCount(Object cost) {
        return cost instanceof TapAnyNumberOfPermanentsCost
                || cost instanceof ReturnPermanentToHandCost returned && returned.anyNumber();
    }

    private InteractionAnswer answerCostCards(GameData gameData, UUID playerId, Card spell,
                                              PendingInteraction.MultiGraveyardChoice choice,
                                              MultiGraveyardChoiceContext.CastCostCards costCards) {
        CostAction action = actionOf(gameData, playerId, spell, costCards.key(),
                costCards.zone() == Zone.HAND ? CostAction.DISCARD : CostAction.EXILE_FROM_GRAVEYARD);
        CostCandidates part = new CostCandidates(costCards.key(), action, List.of(), choice.cards(),
                costCards.zone(), List.of(), List.of(), choice.minCount(), choice.maxCount(), 0,
                choice.minimumTotalManaValue(), costCards.minimumCardTypes(), choice.prompt().renderPublic(),
                costCards.reduction());
        List<UUID> chosen = choose(gameData, playerId, spell, part);
        return chosen == null ? null : new InteractionAnswer.CardsChosen(chosen);
    }

    private InteractionAnswer discardCost(GameData gameData, UUID playerId, PendingInteraction.DiscardChoice discard) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        return discard.validIndices().stream()
                .filter(index -> index >= 0 && index < hand.size())
                .min(Comparator.comparingDouble(index -> valuation.handCardValue(gameData, playerId, hand.get(index))))
                .map(InteractionAnswer.CardIndexChosen::new)
                .orElse(null);
    }

    /**
     * The candidates a prompt offers for the cost keyed {@code key}, sorted into {@code playerId}'s permanents, the
     * cards of their hand or graveyard, and cards in exile.
     */
    private CostCandidates offered(GameData gameData, UUID playerId, Card spell, CostKey key, List<UUID> ids,
                                   int minimum, int maximum, int minimumTotalPower) {
        List<UUID> permanents = new ArrayList<>();
        List<Card> cards = new ArrayList<>();
        List<UUID> exiled = new ArrayList<>();
        Zone cardZone = null;
        for (UUID id : ids) {
            if (gameQueryService.findPermanentById(gameData, id) != null) {
                permanents.add(id);
                continue;
            }
            Card inHand = find(gameData.playerHands.getOrDefault(playerId, List.of()), id);
            Card card = inHand != null ? inHand : find(gameData.playerGraveyards.getOrDefault(playerId, List.of()), id);
            if (card == null) {
                exiled.add(id);
                continue;
            }
            cards.add(card);
            cardZone = cardZone != null ? cardZone : inHand != null ? Zone.HAND : Zone.GRAVEYARD;
        }
        return new CostCandidates(key, actionOf(gameData, playerId, spell, key, CostAction.SACRIFICE), permanents,
                cards, cardZone, exiled, List.of(), minimum, maximum, minimumTotalPower, null, "");
    }

    /** What {@code spell}'s cost keyed {@code key} does, {@code otherwise} when it isn't one of its additional costs. */
    private CostAction actionOf(GameData gameData, UUID playerId, Card spell, CostKey key, CostAction otherwise) {
        CastCosts.PayableCost part = payableCost(gameData, playerId, spell, key);
        return part == null ? otherwise : part.action();
    }

    private static Card find(List<Card> cards, UUID id) {
        for (Card card : cards) {
            if (card.getId().equals(id)) {
                return card;
            }
        }
        return null;
    }

    /**
     * The cost record of {@code spell}'s additional cost keyed {@code key}: that of its part, or for a choice no part
     * lists ({@link com.github.laxika.magicalvibes.service.spell.CastCostQuestions#costChoices}) the casting cost at
     * the key's position; {@code null} when it has none.
     */
    private Object costRecord(GameData gameData, UUID playerId, Card spell, CostKey key) {
        CastCosts.PayableCost part = payableCost(gameData, playerId, spell, key);
        if (part != null) {
            return part.cost();
        }
        return spell != null && key != null && key.group() == CostKey.Group.ADDITIONAL && !key.choosesAlternative()
                && key.part() < spell.getCastingCosts().size() ? spell.getCastingCosts().get(key.part()) : null;
    }

    /** Whether {@code cost} chooses a creature or creature card whose power its spell reads. */
    private static boolean readsChosenPower(Object cost) {
        return cost instanceof ChooseCreatureOrRevealCreatureCardCost || cost instanceof ChooseCreatureOrWarpedCardCost;
    }

    private CastCosts.PayableCost payableCost(GameData gameData, UUID playerId, Card spell, CostKey key) {
        if (spell == null || key == null) {
            return null;
        }
        for (CastCosts.PayableCost part : castingCostService.additionalCostParts(gameData, playerId, spell)) {
            if (part.key().equals(key)) {
                return part;
            }
        }
        return null;
    }

    /**
     * The first {@code part.minimum()} of {@code ranked}, more while the creatures chosen are short of its total power
     * (teamwork); {@code null} when they can't reach its bounds, or an empty list when the cost may be declined.
     */
    private List<UUID> fewest(GameData gameData, List<UUID> ranked, CostCandidates part) {
        List<UUID> chosen = new ArrayList<>();
        int power = 0;
        for (UUID id : ranked) {
            if (chosen.size() >= part.minimum() && power >= part.minimumTotalPower() || chosen.size() >= part.maximum()) {
                break;
            }
            chosen.add(id);
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                power += gameQueryService.getEffectivePower(gameData, permanent);
            }
        }
        if (chosen.size() < part.minimum() || power < part.minimumTotalPower()) {
            return part.minimum() == 0 ? List.of() : null;
        }
        return List.copyOf(chosen);
    }

    /**
     * Evidence (CR 701.59a): the cheapest graveyard cards until their total mana value reaches the cost's, then the
     * cheapest of those the total doesn't need dropped; {@code null} (or none, when it may be declined) when every card
     * offered falls short.
     */
    private static List<UUID> evidence(GameData gameData, CostCandidates part) {
        int minimumTotal = part.minimumTotalManaValue();
        List<Card> cheapestFirst = part.cards().stream().sorted(Comparator.comparingInt(gameData::manaValueOf)).toList();
        List<Card> chosen = new ArrayList<>();
        int total = 0;
        for (Card card : cheapestFirst) {
            if (total >= minimumTotal && chosen.size() >= part.minimum()) {
                break;
            }
            chosen.add(card);
            total += gameData.manaValueOf(card);
        }
        if (total < minimumTotal) {
            return part.minimum() == 0 ? List.of() : null;
        }
        for (int i = 0; i < chosen.size() && chosen.size() > Math.max(1, part.minimum()); ) {
            int without = total - gameData.manaValueOf(chosen.get(i));
            if (without >= minimumTotal) {
                total = without;
                chosen.remove(i);
            } else {
                i++;
            }
        }
        return chosen.stream().map(Card::getId).toList();
    }

    /**
     * Cards with {@code part}'s number of card types among them, each the one that adds the most types to those taken
     * before it, the lowest mana value of those; {@code null} when all of them have too few.
     */
    private List<UUID> cardTypes(GameData gameData, UUID playerId, CostCandidates part) {
        List<Card> left = new ArrayList<>(part.cards());
        left.sort(Comparator.comparingInt(gameData::manaValueOf));
        List<Card> chosen = new ArrayList<>();
        int types = 0;
        while (types < part.minimumCardTypes() || chosen.size() < part.minimum()) {
            Card best = null;
            int most = -1;
            for (Card card : left) {
                List<Card> with = new ArrayList<>(chosen);
                with.add(card);
                int reached = gameQueryService.cardTypesAmong(with, gameData, playerId).size();
                if (reached > most) {
                    best = card;
                    most = reached;
                }
            }
            if (best == null || chosen.size() >= part.maximum()) {
                return null;
            }
            chosen.add(best);
            left.remove(best);
            types = most;
        }
        return chosen.stream().map(Card::getId).toList();
    }

    /** A forage (CR 701.61a): its three cheapest graveyard cards when it offers three, else its cheapest Food. */
    private List<UUID> forage(GameData gameData, CostCandidates part) {
        if (part.cards().size() >= ForageCost.GRAVEYARD_CARD_COUNT) {
            return part.cards().stream().sorted(Comparator.comparingInt(gameData::manaValueOf))
                    .limit(ForageCost.GRAVEYARD_CARD_COUNT).map(Card::getId).toList();
        }
        return part.permanents().stream()
                .min(Comparator.comparingDouble(id -> permanentValue(gameData, id)))
                .map(List::of).orElse(null);
    }

    /**
     * The mana sources among {@code ranked}, the candidates of {@code part} in the order it would take them, that the
     * mana cost of {@code spell} needs once those before them are tapped: a permanent tapped for a cost gives no mana
     * (CR 601.2g, 601.2h), so these are tapped for it last. None for a cost that taps nothing.
     */
    private Set<UUID> neededForMana(GameData gameData, UUID playerId, Card spell, List<UUID> ranked,
                                    CostCandidates part) {
        ManaCost cost = part.action() == CostAction.TAP && spell != null ? gameData.manaCostOf(spell) : null;
        if (cost == null) {
            return Set.of();
        }
        ManaDue due = manaManager.dueFor(gameData, playerId, spell, cost, 0,
                castingCostService.getCastCostModifier(gameData, playerId, spell));
        Set<UUID> kept = new HashSet<>();
        Set<UUID> tapped = new HashSet<>();
        for (UUID id : ranked) {
            if (part.minimumTotalPower() == 0 && part.maximum() <= tapped.size()) {
                break;
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            tapped.add(id);
            if (permanent != null && (permanent.getCard().hasType(CardType.LAND)
                    || !permanent.getCard().getActivatedAbilities().isEmpty())
                    && !manaManager.canPay(gameData, playerId, due, tapped)) {
                tapped.remove(id);
                kept.add(id);
            }
        }
        return kept;
    }

    private static boolean givesUp(CostAction action) {
        return action == CostAction.SACRIFICE || action == CostAction.EXILE_PERMANENT
                || action == CostAction.RETURN_TO_HAND;
    }

    /** Whether {@code part} must tap a number of permanents, whatever their power. */
    private static boolean tapsExactly(CostCandidates part) {
        return part.action() == CostAction.TAP && part.minimum() > 0 && part.minimumTotalPower() == 0;
    }

    /**
     * The first {@code count} of {@code ranked}, the candidates of a cost that taps them in the order it would take
     * them, that leave {@code playerId} mana sources paying {@code owed} and {@code additionalGeneric} more
     * generic mana ({@link #paysBesideTapping}); {@code null} when none do.
     */
    private List<UUID> tapsSparingMana(GameData gameData, UUID playerId, List<UUID> ranked, int count,
                                       CastCostQuestions.LeastPayment owed, int additionalGeneric) {
        if (owed != null && !owed.keywords().isEmpty()) {
            return tapsSparingHelpers(gameData, playerId, ranked, count, owed, additionalGeneric);
        }
        if (!paysBesideTapping(gameData, playerId, List.of(), count, ranked, owed, additionalGeneric)) {
            return null;
        }
        List<UUID> tapped = new ArrayList<>();
        for (int i = 0; i < ranked.size() && tapped.size() < count; i++) {
            tapped.add(ranked.get(i));
            if (!paysBesideTapping(gameData, playerId, tapped, count - tapped.size(),
                    ranked.subList(i + 1, ranked.size()), owed, additionalGeneric)) {
                tapped.removeLast();
            }
        }
        return tapped.size() == count ? List.copyOf(tapped) : null;
    }

    /**
     * {@link #tapsSparingMana} for a spell with convoke or improvise: {@code count} of {@code ranked} that leave other
     * permanents to tap for {@code owed}'s keywords and mana sources that pay together, as one tapped for the cost
     * can't be tapped for either (CR 118.3). Those that make no mana are taken first, and of those the ones the keywords
     * can't tap. Alike ones are tried once, and {@code null} is the answer after {@value #MOST_TAP_SETS} sets.
     */
    private List<UUID> tapsSparingHelpers(GameData gameData, UUID playerId, List<UUID> ranked, int count,
                                          CastCostQuestions.LeastPayment owed, int additionalGeneric) {
        if (ranked.size() < count) {
            return null;
        }
        Card spell = owed.spell();
        Map<UUID, Set<ManaColor>> helpers = convokeHelpers(gameData, playerId, owed.keywords());
        List<AiManaManager.SpareLifeCost> costs = manaManager.withinSpareLife(gameData, playerId, owed.mana(),
                owed.life());
        int generic = owed.additionalGeneric() + additionalGeneric;
        for (List<UUID> tapped : tapSets(gameData, playerId, ranked, count, helpers)) {
            Set<UUID> spent = Set.copyOf(tapped);
            Map<UUID, Set<ManaColor>> others = new LinkedHashMap<>(helpers);
            others.keySet().removeAll(spent);
            ManaPool pool = manaManager.buildVirtualManaPoolForCast(gameData, playerId, spent);
            for (AiManaManager.SpareLifeCost paid : costs) {
                ManaCost cost = paid.cost();
                // The pool also counts the mana of the helpers themselves, so what it can't pay needs no search.
                if (!paysWithTaps(gameData, playerId, spell, cost, generic, pool, others.values())) {
                    continue;
                }
                List<UUID> helping = tapsBesideMana(gameData, playerId, spell, cost, generic, owed.x(), paid.life(),
                        others, spent);
                if (helping != null && paysBesideTaps(gameData, playerId, spell, cost, generic, owed.x(), paid.life(),
                        others, helping, spent)) {
                    return tapped;
                }
            }
        }
        return null;
    }

    /** The sets of {@code count} of {@code ranked} {@link #tapsSparingHelpers} tries, in order. */
    private List<List<UUID>> tapSets(GameData gameData, UUID playerId, List<UUID> ranked, int count,
                                     Map<UUID, Set<ManaColor>> helpers) {
        if (count == 0) {
            return List.of(List.of());
        }
        record Kind(String name, boolean helps, Set<ManaColor> colors, int manaLost) {
        }
        int everyMana = manaManager.buildVirtualManaPoolForCast(gameData, playerId).getMostMana();
        Map<Kind, List<UUID>> kinds = new LinkedHashMap<>();
        for (UUID id : ranked) {
            int otherMana = manaManager.buildVirtualManaPoolForCast(gameData, playerId, Set.of(id)).getMostMana();
            Kind kind = new Kind(gameQueryService.findPermanentById(gameData, id).getCard().getName(),
                    helpers.containsKey(id), helpers.getOrDefault(id, Set.of()), everyMana - otherMana);
            kinds.computeIfAbsent(kind, alike -> new ArrayList<>()).add(id);
        }
        List<List<UUID>> groups = kinds.entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<Kind, List<UUID>> kind) -> kind.getKey().manaLost())
                        .thenComparing(kind -> kind.getKey().helps()))
                .map(Map.Entry::getValue).toList();
        List<List<UUID>> sets = new ArrayList<>();
        addTapSets(groups, 0, count, List.of(), sets);
        return sets;
    }

    /** Adds to {@code sets} those of {@code more} permanents from {@code index} on in {@code groups}, beside {@code tapped}. */
    private static void addTapSets(List<List<UUID>> groups, int index, int more, List<UUID> tapped,
                                   List<List<UUID>> sets) {
        if (more == 0) {
            sets.add(tapped);
            return;
        }
        if (groups.stream().skip(index).mapToInt(List::size).sum() < more) {
            return;
        }
        List<UUID> alike = groups.get(index);
        for (int taken = Math.min(more, alike.size()); taken >= 0 && sets.size() < MOST_TAP_SETS; taken--) {
            addTapSets(groups, index + 1, more - taken,
                    Stream.concat(tapped.stream(), alike.stream().limit(taken)).toList(), sets);
        }
    }

    /**
     * Whether {@code playerId}'s mana sources pay {@code owed} and {@code additionalGeneric} more generic mana with
     * {@code tapped} tapped for a cost and {@code more} of {@code candidates} left to tap for it. The mana isn't judged
     * for a spell that takes none. Not for a spell with convoke or improvise, whose mana other permanents may pay
     * ({@link #tapsSparingHelpers}).
     */
    private boolean paysBesideTapping(GameData gameData, UUID playerId, List<UUID> tapped, int more,
                                      List<UUID> candidates, CastCostQuestions.LeastPayment owed,
                                      int additionalGeneric) {
        if (owed == null) {
            return candidates.size() >= more;
        }
        return dues(gameData, playerId, owed, additionalGeneric).stream().anyMatch(due ->
                manaManager.canPayTapping(gameData, playerId, due, Set.copyOf(tapped), more, candidates));
    }

    /** What {@code playerId} may pay {@code owed} and {@code additionalGeneric} more generic mana as, sparing their last life. */
    private List<ManaDue> dues(GameData gameData, UUID playerId, CastCostQuestions.LeastPayment owed,
                               int additionalGeneric) {
        return manaManager.withinSpareLife(gameData, playerId, owed.mana(), owed.life()).stream()
                .map(paid -> manaManager.dueFor(gameData, playerId, owed.spell(), paid.cost(), owed.x(),
                        owed.additionalGeneric() + additionalGeneric).besidesLife(paid.life())).toList();
    }

    /** The least mana {@code cast} of {@code spell} takes, or its plain cast from hand when {@code null}. */
    private CastCostQuestions.LeastPayment leastPayment(GameData gameData, UUID playerId, Card spell,
                                                        GameData.SpellCastReplay cast) {
        if (spell == null) {
            return null;
        }
        return cast == null
                ? castingCostService.leastPayment(gameData, playerId, spell, Zone.HAND, CastRequest.builder().build(),
                null)
                : castingCostService.leastPayment(gameData, playerId, spell, AiCastPayment.castZone(cast),
                cast.request(), AiCastPayment.paidAlternativeCost(gameQueryService, gameData, playerId, cast, spell));
    }

    /**
     * The permanents among {@code ranked}, the candidates of a cost giving up {@code count} of them in the order it
     * would take them, whose mana {@code owed} and {@code additionalGeneric} more generic mana need though giving it
     * takes them off the battlefield ({@link AiManaManager#leavesBattlefieldForMana}). Any other mana is given before
     * its permanent is given up (CR 601.2g, 601.2h). Those after the first {@code count} that can be spared aren't
     * judged. None for a spell with convoke or improvise, whose mana other permanents may pay.
     */
    private Set<UUID> neededBesideGivenUp(GameData gameData, UUID playerId, List<UUID> ranked, int count,
                                          CastCostQuestions.LeastPayment owed, int additionalGeneric) {
        if (owed == null || !owed.keywords().isEmpty()) {
            return Set.of();
        }
        List<ManaDue> dues = null;
        Set<UUID> needed = new HashSet<>();
        Set<UUID> givenUp = new HashSet<>();
        int spared = 0;
        for (UUID id : ranked) {
            if (spared >= count) {
                break;
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null && manaManager.leavesBattlefieldForMana(gameData, permanent)) {
                if (dues == null) {
                    dues = dues(gameData, playerId, owed, additionalGeneric);
                }
                givenUp.add(id);
                if (dues.stream().noneMatch(due -> manaManager.canPay(gameData, playerId, due, Set.of(), givenUp))) {
                    givenUp.remove(id);
                    needed.add(id);
                    continue;
                }
            }
            spared++;
        }
        return needed;
    }

    /**
     * Whether an additional cost {@code playerId} must pay for their cast of {@code spell} from {@code zone}, as
     * {@code request} announces it, can only take permanents whose mana {@code owed} and {@code additionalGeneric}
     * more generic mana need too, tapping them or giving them up though giving that mana takes them off the
     * battlefield: the cast then only seems payable (CR 118.3). So does one that needs permanents sacrificed to reduce
     * its cost when all it may sacrifice are needed for the rest of its mana. An "[A] or [B]" cost is judged by its sides, any of
     * which may pay it. The cast pays {@code alternative}, or its mana cost when that is {@code null}.
     */
    boolean takesNeededMana(GameData gameData, UUID playerId, Card spell, Zone zone, CastRequest request,
                            HandAlternativeCost alternative, CastCostQuestions.LeastPayment owed,
                            int additionalGeneric) {
        if (alternative == null
                && reductionTakesNeededMana(gameData, playerId, zone, request, owed, additionalGeneric)) {
            return true;
        }
        List<CostEffect> modeCosts = chosenModeCosts(spell, request);
        if (spell.getCastingCosts().isEmpty() && modeCosts.isEmpty()) {
            return false;
        }
        List<CastCosts.PayableCost> parts = castingCostService.additionalCostParts(gameData, playerId, spell);
        if (parts.stream().noneMatch(part -> part.action() == CostAction.TAP)
                && gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .noneMatch(permanent -> manaManager.leavesBattlefieldForMana(gameData, permanent))) {
            return false;
        }
        Map<Integer, Boolean> payable = new LinkedHashMap<>();
        for (CastCosts.PayableCost cost : parts) {
            // Later positions are costs of modes, owed for those chosen, and cost reductions, which a cast may leave out.
            if (cost.key().part() < spell.getCastingCosts().size() || modeCosts.contains(cost.cost())) {
                payable.merge(cost.key().part(), !takesNeededMana(gameData, playerId, spell, zone, request, alternative, cost,
                        owed, additionalGeneric), Boolean::logicalOr);
            }
        }
        return payable.containsValue(false);
    }

    /** The additional costs of the modes {@code request} chose of {@code spell} (CR 601.2b), none while they are open. */
    static List<CostEffect> chosenModeCosts(Card spell, CastRequest request) {
        return chosenModes(spell, request).stream().flatMap(mode -> mode.effectsForSelection().stream())
                .filter(CostEffect.class::isInstance).map(CostEffect.class::cast).toList();
    }

    /** The modes {@code request} chose of {@code spell} (CR 601.2b), none while they are open or when it isn't modal. */
    static List<ChooseOneEffect.ChooseOneOption> chosenModes(Card spell, CastRequest request) {
        if (request.isOpen(CastStep.MODES)) {
            return List.of();
        }
        return spell.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast).findFirst()
                .map(modal -> modal.selectedModes(request.xValue()).orElse(List.of()).stream()
                        .map(modal.options()::get).toList())
                .orElse(List.of());
    }

    /** {@link #takesNeededMana} of one {@code cost}: the mana side of an "[A] or [B]" cost needs its own mana as well. */
    private boolean takesNeededMana(GameData gameData, UUID playerId, Card spell, Zone zone, CastRequest request,
                                    HandAlternativeCost alternative, CastCosts.PayableCost cost,
                                    CastCostQuestions.LeastPayment owed, int additionalGeneric) {
        if (cost.cost() instanceof PayManaCost && cost.key().choosesAlternative()) {
            CastCostQuestions.LeastPayment withSide = castingCostService.leastPayment(gameData, playerId, spell, zone,
                    request.toBuilder().announce(cost.key()).build(), alternative);
            return owed.keywords().isEmpty() && withSide != null
                    && dues(gameData, playerId, withSide, additionalGeneric).stream()
                    .noneMatch(due -> manaManager.canPay(gameData, playerId, due, Set.of()));
        }
        if (cost.cost() instanceof WaterbendCost waterbend) {
            return !waterbend.optional() && !paysWaterbend(gameData, playerId, spell, zone, request, cost, owed,
                    additionalGeneric);
        }
        CostCandidates part = givesUp(cost.action()) || cost.action() == CostAction.TAP || cost.key().choosesAlternative()
                ? castingCostService.costCandidates(gameData, playerId, spell, zone, request, cost) : null;
        if (part == null) {
            return false;
        }
        if (part.available() < part.minimum() && (givesUp(part.action()) || part.action() == CostAction.DISCARD)) {
            return true;
        }
        if (tapsExactly(part)) {
            return tapsSparingMana(gameData, playerId, part.objectIds(), part.minimum(), owed,
                    additionalGeneric) == null;
        }
        return givesUp(part.action()) && part.minimum() > 0 && part.available() - neededBesideGivenUp(gameData,
                playerId, cheapestFirst(gameData, playerId, part), part.minimum(), owed, additionalGeneric)
                .size() < part.minimum();
    }

    /** Every candidate of {@code part}, the least valuable to give up first. */
    private List<UUID> cheapestFirst(GameData gameData, UUID playerId, CostCandidates part) {
        List<Valued> valued = new ArrayList<>();
        part.permanents().forEach(id -> valued.add(new Valued(id, permanentValue(gameData, id))));
        part.cards().forEach(card -> valued.add(new Valued(card.getId(), cardValue(gameData, playerId, card,
                part.cardZone()))));
        part.exiledCards().forEach(id -> valued.add(new Valued(id, 0)));
        return valued.stream().sorted(Comparator.comparingDouble(Valued::value)).map(Valued::id).toList();
    }

    /** Every candidate of {@code part}, the greatest power first: a permanent's as it is, a card's as printed. */
    private List<UUID> greatestPowerFirst(GameData gameData, CostCandidates part) {
        List<Valued> valued = new ArrayList<>();
        part.permanents().forEach(id -> {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            valued.add(new Valued(id, permanent == null ? 0 : gameQueryService.getEffectivePower(gameData, permanent)));
        });
        part.cards().forEach(card -> valued.add(new Valued(card.getId(), printedPower(card))));
        part.exiledCards().forEach(id -> {
            ExiledCardEntry exiled = gameData.findExiledCard(id);
            valued.add(new Valued(id, exiled == null ? 0 : printedPower(exiled.card())));
        });
        return valued.stream().sorted(Comparator.comparingDouble(Valued::value).reversed()).map(Valued::id).toList();
    }

    private static int printedPower(Card card) {
        return card.getPower() == null ? 0 : card.getPower();
    }

    /** A behold's candidates: its hand cards, the least valuable first, then its permanents, likewise. */
    private List<UUID> handCardsFirst(GameData gameData, UUID playerId, CostCandidates part) {
        List<UUID> ranked = new ArrayList<>(part.cards().stream()
                .sorted(Comparator.comparingDouble(card -> cardValue(gameData, playerId, card, part.cardZone())))
                .map(Card::getId).toList());
        ranked.addAll(part.permanents().stream()
                .sorted(Comparator.comparingDouble(id -> permanentValue(gameData, id))).toList());
        ranked.addAll(part.exiledCards());
        return ranked;
    }

    private double cardValue(GameData gameData, UUID playerId, Card card, Zone zone) {
        return zone == Zone.HAND ? valuation.handCardValue(gameData, playerId, card) : gameData.manaValueOf(card);
    }

    /** What giving up a permanent costs: its mana value, plus power and toughness for a creature, a token a little less. */
    private double permanentValue(GameData gameData, UUID id) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, id);
        if (permanent == null) {
            return 0;
        }
        double value = gameQueryService.getPermanentManaValue(gameData, permanent);
        if (gameQueryService.isCreature(gameData, permanent)) {
            value += gameQueryService.getEffectivePower(gameData, permanent)
                    + gameQueryService.getEffectiveToughness(gameData, permanent);
        }
        return permanent.getCard().isToken() ? value - 0.5 : value;
    }

    /** {@code part}, an optional cost worth paying, taking one object at the least: paid, it names something. */
    private static CostCandidates atLeastOne(CostCandidates part) {
        return part.withMinimum(1);
    }

    private record Valued(UUID id, double value) {
    }
}
