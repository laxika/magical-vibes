package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.cost.ChosenCountersCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.CreatureSpellAdditionalCountersCostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeToReduceColoredCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantOffspringToCreatureSpellsEffect;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The additional costs of a spell (CR 601.2b, 601.2h): which ones it has, whether they could be paid at all, and
 * whether they can be paid with what its caster names. Every cast path must call {@link #validateAll} <b>before any
 * cost is paid</b>: a cast either completes or leaves the game as it was, and nothing takes back a cost already paid.
 *
 * <p>Each cost is its {@link CostHandler}'s to judge. This adds what only the cast knows: the side paid of an "[A] or
 * [B]" cost, how often escalate is owed, the costs granted to the spell and the ones that are only mana or a choice.
 * It changes nothing; {@code SpellCastingService} pays the costs.
 */
@Component
@RequiredArgsConstructor(onConstructor_ = @org.springframework.beans.factory.annotation.Autowired)
public class AdditionalSpellCostService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ObjectProvider<CastingCostService> castingCostService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    /** The handlers that judge the costs that have one. */
    @Autowired
    @Lazy
    private CostHandlerRegistry costHandlerRegistry;

    /**
     * Compatibility constructor for isolated additional-cost queries without a casting-cost service, judging the costs
     * that have a handler through {@code costHandlerRegistry} (the application's, or one a test builds).
     */
    public AdditionalSpellCostService(GameQueryService gameQueryService,
                                      PredicateEvaluationService predicateEvaluationService,
                                      CostHandlerRegistry costHandlerRegistry) {
        this(gameQueryService, predicateEvaluationService, (ObjectProvider<CastingCostService>) null);
        this.costHandlerRegistry = costHandlerRegistry;
    }

    private CostHandlerRegistry costHandlers() {
        if (costHandlerRegistry == null) {
            throw new IllegalStateException("No cost handler registry to judge a cost with");
        }
        return costHandlerRegistry;
    }

    private static CostContext castContext(GameData gameData, UUID playerId, Card card) {
        return CostContext.spellCast(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)), card);
    }

    private static CostContext castContext(GameData gameData, Player player, Card card) {
        return CostContext.spellCast(gameData, player, card);
    }

    /** Returns the spell's optional counter-removal cost reduction, if it has one. */
    public RemoveCountersForCostReductionEffect findRemoveCountersForCostReductionEffect(Card card) {
        if (card == null) {
            return null;
        }
        return card.getStaticEffects().stream()
                .filter(RemoveCountersForCostReductionEffect.class::isInstance)
                .map(RemoveCountersForCostReductionEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** Maximum generic reduction available from the counters on the caster's creatures. */
    public int maximumRemoveCountersForCostReduction(GameData gameData, UUID playerId, Card card) {
        RemoveCountersForCostReductionEffect effect = findRemoveCountersForCostReductionEffect(card);
        if (effect == null) {
            return 0;
        }
        int counterCount = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .mapToInt(permanent -> removableCostCounters(gameData, permanent, effect.counterType()))
                .sum();
        return counterCount * effect.reductionPerCounter();
    }

    /**
     * The most the hand cards an additional cost of {@code face}, a face of the card {@code castCardId}, lets
     * {@code playerId} exile, each reducing the cost, could take off its total cost (the March cycle).
     */
    public int maximumHandExileReduction(GameData gameData, UUID playerId, Card face, UUID castCardId) {
        return face.getCastingCosts().stream()
                .filter(ExileCardFromHandCost.class::isInstance).map(ExileCardFromHandCost.class::cast)
                .filter(exile -> exile.genericReductionPerCard() > 0)
                .mapToInt(exile -> exile.genericReductionPerCard()
                        * (int) candidates(gameData, playerId, exile).handCards().stream()
                        .filter(card -> !card.getId().equals(castCardId)).count())
                .sum();
    }

    /** Validates the selected creatures for an optional counter-removal cost reduction. */
    public void validateRemoveCountersForCostReduction(
            GameData gameData, Player player, Card card,
            RemoveCountersForCostReductionEffect effect, List<UUID> permanentIds) {
        if (effect == null) {
            return;
        }
        Map<UUID, Integer> selectedCounts = new HashMap<>();
        for (UUID permanentId : permanentIds == null ? List.<UUID>of() : permanentIds) {
            if (permanentId == null) {
                throw new IllegalStateException("Invalid creature selected for the counter cost");
            }
            selectedCounts.merge(permanentId, 1, Integer::sum);
        }
        for (var selected : selectedCounts.entrySet()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, selected.getKey());
            if (permanent == null
                    || !player.getId().equals(gameQueryService.findPermanentController(gameData, selected.getKey()))
                    || !gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Counters must be removed from creatures you control");
            }
            if (removableCostCounters(gameData, permanent, effect.counterType()) < selected.getValue()) {
                throw new IllegalStateException("Creature does not have enough counters to reduce "
                        + card.getName() + "'s cost");
            }
        }
    }

    /**
     * Takes the costs out of {@code effects}, a mutable copy of a spell's effects (never the frozen card's own list),
     * and returns them in order: what is left goes on the stack, as a cost is paid while the spell is cast.
     *
     * @throws IllegalStateException for a cost no spell is cast for ({@link PaidWith#NOT_FOR_SPELLS})
     */
    public static List<CostEffect> takeCosts(List<CardEffect> effects) {
        List<CostEffect> costs = effects.stream().filter(CostEffect.class::isInstance).map(CostEffect.class::cast)
                .toList();
        for (CostEffect cost : costs) {
            if (cost.paidWith() == PaidWith.NOT_FOR_SPELLS
                    || cost instanceof SacrificePermanentCost sacrifice && sacrifice.xForm()
                    || cost instanceof ExileCardFromHandCost exile && exile.exactCount()) {
                throw new IllegalStateException("No spell has the additional cost " + cost);
            }
        }
        effects.removeIf(CostEffect.class::isInstance);
        return costs;
    }

    /**
     * Takes the costs out of {@code effects}, those of {@code card} as {@code playerId} casts it ({@link
     * #takeCosts(List)}), and returns them with the ones granted to it after its own. {@code includeBaseManaReduction}
     * is whether the cast pays the mana cost a "you may pay life rather than" part of it takes its mana from.
     */
    public List<CostEffect> takeCosts(GameData gameData, UUID playerId, Card card, List<CardEffect> effects,
                                      boolean includeBaseManaReduction) {
        if (effects.stream().noneMatch(DelveCost.class::isInstance)
                && gameQueryService.castGrants().hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.DELVE)) {
            effects.add(new DelveCost());
        }
        if (hasCreatureSpellAdditionalCountersCost(gameData, playerId, card)) {
            effects.add(new RepeatableAdditionalManaCost(List.of("{1}")));
        }
        // An offspring perpetually granted to a card that has a kicker of its own, then those static abilities give
        // the creature spell (CR 702.175a, 702.175b).
        gameData.perpetualStaticEffects(card.getId()).stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .forEach(effects::add);
        grantedOffspringCosts(gameData, playerId, card).forEach(cost ->
                effects.add(RepeatableAdditionalManaCost.singlePayment(List.of(cost))));
        ManaCost ownManaCost = gameData.manaCostOf(card);
        if (ownManaCost != null) {
            gameQueryService.castGrants().getSpellCastingAbilityGrantValues(gameData, playerId, card, Keyword.REPLICATE)
                    .stream()
                    .map(value -> value > 0 ? "{" + value + "}" : ownManaCost.toManaCostString())
                    .distinct()
                    .forEach(replicateCost ->
                            effects.add(new RepeatableAdditionalManaCost(List.of(replicateCost))));
        }
        addPayLifeToReduceColoredCastCost(gameData, playerId, card, effects, includeBaseManaReduction);
        return takeCosts(effects);
    }

    private void addPayLifeToReduceColoredCastCost(GameData gameData, UUID playerId, Card card,
                                                   List<CardEffect> effects, boolean includeBaseManaReduction) {
        ManaCost ownManaCost = gameData.manaCostOf(card);
        ManaCost remaining = includeBaseManaReduction && ownManaCost != null ? ownManaCost : new ManaCost("");
        for (PayLifeToReduceColoredCastCostEffect effect : lifeForColoredCostEffects(gameData, playerId, card)) {
            ManaCost reduced = remaining.reducedByColoredOnly(new ManaCost(effect.reductionManaCost()));
            StringBuilder restored = new StringBuilder();
            for (var color : remaining.getColoredCosts().entrySet()) {
                int count = color.getValue() - reduced.getColoredCosts().getOrDefault(color.getKey(), 0);
                restored.append(("{" + color.getKey().getCode() + "}").repeat(Math.max(0, count)));
            }
            effects.add(AnyOfCost.lifeOrMana(effect.lifeAmount(), restored.toString()));
            remaining = reduced;
        }
    }

    /** The {@link PayLifeToReduceColoredCastCostEffect}s in force for {@code card} as {@code playerId} casts it. */
    private List<PayLifeToReduceColoredCastCostEffect> lifeForColoredCostEffects(GameData gameData, UUID playerId,
                                                                                 Card card) {
        return gameQueryService.staticAbilitiesInForce()
                .all(gameData, PayLifeToReduceColoredCastCostEffect.class).stream()
                .filter(active -> appliesToCaster(active.effect().scope(), active.controllerId(), playerId)
                        && predicateEvaluationService.matchesCardPredicate(
                        card, active.effect().spellFilter(), active.cardId(), gameData, playerId))
                .map(StaticAbilitiesInForce.InForce::effect)
                .toList();
    }

    private boolean appliesToCaster(CostModificationScope scope,
                                    UUID sourceControllerId, UUID casterId) {
        return switch (scope) {
            case SELF -> sourceControllerId.equals(casterId);
            case OPPONENT -> !sourceControllerId.equals(casterId);
            case ALL -> true;
        };
    }

    /**
     * Returns whether an active Chorus of the Conclave-style effect applies to this spell: "creature spells you cast"
     * names the effect's controller (CR 109.5), so only a permanent {@code playerId} controls offers it.
     */
    public boolean hasCreatureSpellAdditionalCountersCost(GameData gameData, UUID playerId, Card card) {
        if (!gameQueryService.cardHasType(card, CardType.CREATURE, gameData, playerId)) {
            return false;
        }
        return !gameQueryService.staticAbilitiesInForce()
                .controlledBy(gameData, playerId, CreatureSpellAdditionalCountersCostEffect.class).isEmpty();
    }

    /**
     * The costs of the offspring that the static abilities of permanents {@code playerId} controls give {@code card} as
     * a creature spell they cast, from whichever zone (Zinnia, Valley's Voice): one per granting ability, each an
     * instance of its own (CR 702.175b).
     */
    public List<String> grantedOffspringCosts(GameData gameData, UUID playerId, Card card) {
        if (card == null || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, playerId)) {
            return List.of();
        }
        return gameQueryService.staticAbilitiesInForce()
                .controlledBy(gameData, playerId, GrantOffspringToCreatureSpellsEffect.class).stream()
                .map(active -> active.effect().offspringCost())
                .toList();
    }

    /**
     * The enters triggers of the offspring {@link #grantedOffspringCosts} gives {@code card} (CR 702.175a), which the
     * spell keeps for the permanent it becomes (CR 400.7b). Each is a single-payment cost added after the card's own
     * and perpetually granted ones, so its trigger reads the payment of that mana after theirs (CR 702.175b).
     */
    public List<TriggeredAbility> grantedOffspringEntryAbilities(GameData gameData, UUID playerId, Card card) {
        List<String> costs = grantedOffspringCosts(gameData, playerId, card);
        if (costs.isEmpty()) {
            return List.of();
        }
        List<TriggeredAbility> abilities = new ArrayList<>();
        Map<String, Integer> earlierGrants = new HashMap<>();
        for (String cost : costs) {
            int instance = 1 + RepeatableAdditionalManaCost.singlePaymentOptionCount(card.getCastingCosts(), cost)
                    + RepeatableAdditionalManaCost.singlePaymentOptionCount(
                            gameData.perpetualStaticEffects(card.getId()), cost)
                    + earlierGrants.merge(cost, 1, Integer::sum) - 1;
            abilities.add(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                    TriggerOptions.DEFAULT.withInterveningIf(Conditions.additionalCostPaid(cost, instance)),
                    CreateTokenCopyOfTargetPermanentEffect.offspringCopy()));
        }
        return abilities;
    }

    /**
     * The additional costs {@code playerId} would cast {@code card} for, in the order of its text with those granted to
     * it after its own; the ones inside its modes aren't among them. The card isn't touched.
     */
    public List<CostEffect> costsOf(GameData gameData, UUID playerId, Card card) {
        return takeCosts(gameData, playerId, card, new ArrayList<>(card.getCastingCostsAndSpellEffects()), true);
    }

    /**
     * The mana of the sides of the "[A] or [B]" costs among {@code costs} announced as paid with mana, by the cost's
     * position ({@code sides}, {@link CastCosts#announcedSides}): a part of the total cost (CR 601.2f).
     */
    public static String announcedMana(List<CostEffect> costs, Map<Integer, Integer> sides) {
        StringBuilder mana = new StringBuilder();
        for (int position = 0; position < costs.size(); position++) {
            Integer side = sides.get(position);
            if (side != null && costs.get(position) instanceof AnyOfCost either
                    && either.alternatives().get(side) instanceof PayManaCost paid) {
                mana.append(paid.manaCost());
            }
        }
        return mana.toString();
    }

    /**
     * The alternative of an "[A] or [B]" additional cost the caster announced (CR 601.2b): {@code announcedSide}, the
     * side a payment is keyed to (the {@code alternative} of its {@link CostKey}), whether that side takes objects or,
     * as paying life or mana does, none. With no side announced ({@code null}) the mana alternative is paid, else the
     * life alternative; a cost with neither must be announced, and a side it doesn't have is refused.
     */
    public static CostEffect chosenAlternative(AnyOfCost cost, Integer announcedSide, Card card) {
        String mustPay = mustPayMessage(cost, card);
        if (announcedSide != null) {
            if (announcedSide < 0 || announcedSide >= cost.alternatives().size()) {
                throw new IllegalStateException(mustPay + ": the cost has no such alternative");
            }
            return cost.alternatives().get(announcedSide);
        }
        return cost.alternatives().stream().filter(PayManaCost.class::isInstance).findFirst()
                .or(() -> cost.alternatives().stream().filter(PayLifeCost.class::isInstance).findFirst())
                .orElseThrow(() -> new IllegalStateException(mustPay));
    }

    public static String mustPayMessage(AnyOfCost cost, Card card) {
        return "Must " + String.join(" or ",
                cost.alternatives().stream().map(AdditionalSpellCostService::alternativeWords).toList())
                + " to cast " + card.getName();
    }

    /** The words "Must [alternative] or [alternative]" names an alternative of an "[A] or [B]" cost with. */
    public static String alternativeWords(CostEffect alternative) {
        return switch (alternative) {
            case SacrificePermanentCost cost -> "sacrifice " + cost.description();
            case DiscardCardTypeCost ignored -> "discard a card";
            case PayLifeCost cost -> "pay " + cost.fixedAmount() + " life";
            case PayManaCost cost -> "pay " + cost.manaCost();
            case PutCounterOnControlledCreatureCost ignored -> "put counters on a creature you control";
            case ExileCardsFromGraveyardCost cost -> "exile " + cost.count() + " cards from your graveyard";
            case TapMultiplePermanentsCost ignored -> "tap an untapped permanent";
            case ForageCost ignored -> "forage";
            case RevealCardFromHandCost cost -> "reveal " + revealedCard(cost) + " from your hand";
            default -> alternative.getClass().getSimpleName();
        };
    }

    /** The option text a caster choosing how to pay an "[A] or [B]" cost is offered one alternative with. */
    public static String alternativeLabel(CostEffect alternative) {
        return switch (alternative) {
            case DiscardCardTypeCost ignored -> "Discard a card";
            case PayLifeCost cost -> "Pay " + cost.fixedAmount() + " life";
            case SacrificePermanentCost cost -> "Sacrifice " + cost.description();
            case PayManaCost cost -> "Pay " + cost.manaCost();
            case PutCounterOnControlledCreatureCost ignored -> "Put counters on a creature you control";
            case TapMultiplePermanentsCost ignored -> "Tap an untapped permanent";
            case ExileCardsFromGraveyardCost cost -> "Exile " + cost.count() + " cards from your graveyard";
            case RevealCardFromHandCost cost -> "Reveal " + revealedCard(cost) + " from your hand";
            default -> alternativeWords(alternative);
        };
    }

    /** The card {@code cost} reveals in words: "an Elf card", "a creature card", "a card". */
    private static String revealedCard(RevealCardFromHandCost cost) {
        String label = cost.label();
        if (label == null || label.isBlank()) {
            return "a card";
        }
        return ("aeiou".indexOf(Character.toLowerCase(label.charAt(0))) >= 0 ? "an " : "a ") + label + " card";
    }

    /**
     * True when every additional cast cost on the card could be paid by some selection right now.
     * The engine's single satisfiability query: the AI castability check, the MCTS simulator and
     * the playable-card computation all route here, so they can never disagree with the
     * validation below.
     */
    public boolean satisfiable(GameData gameData, UUID playerId, Card card) {
        return satisfiable(gameData, playerId, card, gameData.playerManaPools.get(playerId),
                gameData.castingSourceZone(playerId));
    }

    /** True when the additional costs on a graveyard cast can be paid at all. */
    public boolean satisfiableForGraveyardCast(GameData gameData, UUID playerId, Card card) {
        return satisfiable(gameData, playerId, card, true, false, gameData.playerManaPools.get(playerId),
                Zone.GRAVEYARD);
    }

    /**
     * {@link #satisfiable(GameData, UUID, Card)} with the mana the costs may take instead of other objects ("[A] or pay
     * {N}") judged, beside the spell's mana cost, against {@code pool}: the mana its caster could have, for one who
     * hasn't activated their mana abilities yet, with the cost changes of a cast from {@code sourceZone}.
     */
    public boolean satisfiable(GameData gameData, UUID playerId, Card card, ManaPool pool, Zone sourceZone) {
        return satisfiable(gameData, playerId, card, false, false, pool, sourceZone);
    }

    /** Checks required additional costs when the spell's printed mana cost will not be paid. */
    public boolean satisfiableWithoutManaCost(GameData gameData, UUID playerId, Card card) {
        return satisfiable(gameData, playerId, card, false, true, gameData.playerManaPools.get(playerId),
                gameData.castingSourceZone(playerId));
    }

    private boolean satisfiable(GameData gameData, UUID playerId, Card card,
                                boolean fromGraveyard, boolean withoutManaCost, ManaPool pool,
                                Zone sourceZone) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (!costSatisfiable(gameData, playerId, card, effect, fromGraveyard, withoutManaCost, pool,
                    sourceZone)) {
                return false;
            }
        }
        return true;
    }

    /**
     * True when the caster could pay one additional cast cost of {@code card} right now. An "[A] or [B]" cost can be
     * paid while any alternative can (CR 118.3).
     */
    public boolean alternativeSatisfiable(GameData gameData, UUID playerId, Card card, CostEffect alternative,
                                          boolean withoutManaCost) {
        return costSatisfiable(gameData, playerId, card, alternative, false, withoutManaCost,
                gameData.playerManaPools.get(playerId),
                gameData.castingSourceZone(playerId));
    }

    private boolean costSatisfiable(GameData gameData, UUID playerId, Card card, CardEffect effect,
                                    boolean fromGraveyard, boolean withoutManaCost, ManaPool pool,
                                    Zone sourceZone) {
        return switch (effect) {
            case AnyOfCost cost -> cost.alternatives().stream().anyMatch(alternative -> costSatisfiable(gameData,
                    playerId, card, alternative, fromGraveyard, withoutManaCost, pool, sourceZone));
            // A mode's own costs are owed only when that mode is chosen (CR 601.2b), so some mode's have to be payable.
            // Of a modal double-faced card the first mode stands for the front face, the only one judged as the card
            // itself (CR 712.8c); its back face is judged by its own characteristics.
            case ChooseOneEffect modal when modal.chosenByCaster() -> {
                List<ChooseOneEffect.ChooseOneOption> modes = CastAnnouncer.selectsFace(card)
                        ? modal.options().subList(0, 1) : modal.options();
                yield modes.stream().anyMatch(mode -> mode.effectsForSelection().stream()
                        .filter(CostEffect.class::isInstance)
                        .allMatch(cost -> costSatisfiable(gameData, playerId, card, cost, fromGraveyard,
                                withoutManaCost, pool, sourceZone)));
            }
            case PayManaCost cost ->
                    canAffordManaOption(gameData, playerId, card, cost.manaCost(), pool, withoutManaCost, sourceZone);
            // Declining an optional cost is always legal.
            case PutCounterOnControlledCreatureCost cost when cost.optional() -> true;
            case CollectEvidenceCost cost when cost.optional() -> true;
            case TeamworkCost ignored -> true;
            case WaterbendCost cost -> {
                int amount = cost.optional() ? 0 : cost.effectiveAmount(0);
                int mana = gameData.playerManaPools.getOrDefault(playerId, new ManaPool()).getTotalAllMana();
                yield amount == 0 || mana + candidates(gameData, playerId, cost).permanentIds().size() >= amount;
            }
            case ExileCardsFromGraveyardCost cost when cost.onlyFromGraveyard() && !fromGraveyard -> true;
            // An X-form cast names its cards; the spell is cast only with at least one to name.
            case ExileCardsFromGraveyardCost cost when cost.xForm() ->
                    canPay(gameData, playerId, card, cost, 1);
            case CollectEvidenceCost cost -> canPay(gameData, playerId, card, cost, cost.minimumManaValue());
            // Paid by beholding or with mana; a required one is owed by a cast from a graveyard only.
            case BeholdCost cost when cost.alternativeManaCost() != null ->
                    costHandlers().handlerFor(cost).candidates(castContext(gameData, playerId, card), cost, 0).size()
                            >= cost.count() || canAffordManaOption(gameData, playerId, card,
                            cost.alternativeManaCost(), pool, withoutManaCost, sourceZone);
            case BeholdCost ignored when !fromGraveyard -> true;
            // One that takes X can be paid with X = 0; the X announced is checked against it as the spell is cast.
            case EscalateCost ignored -> true;
            case CostEffect cost -> settledByTheCast(cost) || canPay(gameData, playerId, card, cost, 0);
            default -> true;
        };
    }

    /**
     * Hand indices (as the caller/UI sees them, with the spell still in hand) whose card can pay
     * the spell's "discard a card" or "reveal a card from your hand" additional cast cost (alone, or as an
     * alternative of an "[A] or [B]" one). Returns {@code null} when the card has no such cost, an empty list when
     * the cost exists but is unpayable via discard (the discard alternative of an "[A] or [B]" cost included). Any card
     * other than the spell itself that
     * matches the cost's predicate qualifies (CR 601.2b — the spell is on the stack when costs are
     * paid, so it can never be its own discard).
     */
    public List<Integer> validDiscardCostIndices(GameData gameData, UUID playerId, Card card) {
        List<CostEffect> costs = card.getCastingCosts().stream().filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .flatMap(cost -> cost instanceof AnyOfCost anyOf ? anyOf.alternatives().stream() : Stream.of(cost))
                .toList();
        return Stream.concat(costs.stream().filter(DiscardCardTypeCost.class::isInstance),
                        costs.stream().filter(RevealCardFromHandCost.class::isInstance)).findFirst()
                .map(cost -> handIndices(gameData, playerId, card, cost)).orElse(null);
    }

    /** The hand indices of the cards {@code cost}, a discard cost of {@code card}'s cast, could discard. */
    public List<Integer> validDiscardCostIndices(GameData gameData, UUID playerId, Card card, DiscardCardTypeCost cost) {
        return handIndices(gameData, playerId, card, cost);
    }

    /** The hand indices of the cards that could each pay {@code cost}, one of {@code card}'s costs. */
    private <C extends CostEffect> List<Integer> handIndices(GameData gameData, UUID playerId, Card card, C cost) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Card> candidates = costHandlers().handlerFor(cost)
                .candidates(castContext(gameData, playerId, card), cost, 0).handCards();
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (candidates.contains(hand.get(i))) {
                indices.add(i);
            }
        }
        return indices;
    }

    /**
     * The costs of {@code costs}, those of {@code card}'s cast, whose objects or life it pays, in order: the ones its
     * caster declined and those that are only mana, a choice or the taps of waterbend are left out.
     *
     * @param announcedX             the X the spell is cast with
     * @param modesChosen            how many modes its caster chose, for escalate and entwine
     * @param evidenceMinimum        the mana value its evidence must have, which its targets may set
     * @throws IllegalStateException when its caster names objects for escalate or entwine and owes none, or not as many
     *                               graveyard cards as its {X} says
     */
    public List<AdditionalCosts.Owed> owedCosts(GameData gameData, Card card, AdditionalCosts costs, int announcedX,
                                                int modesChosen, int evidenceMinimum) {
        List<AdditionalCosts.Owed> owed = new ArrayList<>();
        for (AdditionalCosts.Part part : costs.parts()) {
            if (part.declined()) {
                continue;
            }
            CostEffect cost = part.cost();
            CostObjects objects = part.objects();
            int xValue = announcedX;
            switch (cost) {
                case WaterbendCost ignored -> {
                    continue;
                }
                case EscalateCost escalate -> {
                    int payments = escalatePayments(card, escalate, modesChosen);
                    if (payments == 0 || escalate.manaCost() != null) {
                        if (!objects.isEmpty()) {
                            throw new IllegalStateException("Nothing is owed to " + escalate.verb() + " "
                                    + card.getName());
                        }
                        continue;
                    }
                    cost = escalate.objectsOf(payments);
                }
                case CollectEvidenceCost ignored -> xValue = evidenceMinimum;
                case ExileCardsFromGraveyardCost exile when exile.xForm() -> {
                    xValue = objects.graveyardCards().size();
                    if (gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX() && xValue != announcedX) {
                        throw new IllegalStateException("Must exile exactly " + announcedX
                                + " cards from your graveyard to cast " + card.getName());
                    }
                }
                default -> {
                    if (settledByTheCast(cost)) {
                        continue;
                    }
                }
            }
            owed.add(new AdditionalCosts.Owed(new ChosenCost(cost, objects), xValue));
        }
        return owed;
    }

    /**
     * Whether the cast itself settles {@code cost}, as it is only mana of the total cost or a choice its caster makes;
     * every other cost is a {@link CostHandler}'s to judge and pay.
     */
    private static boolean settledByTheCast(CostEffect cost) {
        return switch (cost) {
            case PayManaCost ignored -> true;
            case RepeatableAdditionalManaCost ignored -> true;
            case TieredManaCost ignored -> true;
            case SpreeAdditionalManaCost ignored -> true;
            case ChooseXValueCost ignored -> true;
            case ChooseCreatureTypeCost ignored -> true;
            default -> false;
        };
    }

    /**
     * Refuses the cast of {@code card} when its additional costs {@code costs} can't be paid as its caster announced
     * them, before any cost of the cast is paid (CR 601.2h).
     *
     * @param owed          the costs among them it pays objects or life for ({@link #owedCosts})
     * @param announcedX    the X the spell is cast with, the mode chosen of a tiered one
     * @param modesChosen   how many modes its caster chose, for escalate and entwine
     * @param creatureType  the creature type its caster chose, or {@code null}
     */
    public void validateAll(GameData gameData, Player player, Card card, AdditionalCosts costs,
                            List<AdditionalCosts.Owed> owed, int announcedX, int modesChosen,
                            CardSubtype creatureType) {
        for (AdditionalCosts.Part part : costs.parts()) {
            switch (part.cost()) {
                case EscalateCost escalate when escalate.manaCost() != null && modesChosen < 1 ->
                        throw new IllegalStateException("Must choose at least one mode to cast " + card.getName());
                case TieredManaCost tiered -> validateTieredManaCost(card, tiered, announcedX);
                case ChooseXValueCost chooseX -> validateChooseXValueCost(card, chooseX, announcedX);
                case ChooseCreatureTypeCost ignored -> validateChooseCreatureTypeCost(card, creatureType);
                default -> {
                }
            }
        }
        for (AdditionalCosts.Owed cost : owed) {
            validate(gameData, player, card, cost.chosen().cost(), cost.xValue(), cost.chosen().objects());
        }
    }

    /** Refuses {@code objects} that don't pay {@code cost} of {@code card}'s cast in full (CR 601.2h). */
    public <C extends CostEffect> void validate(GameData gameData, Player player, Card card, C cost, int xValue,
                                                CostObjects objects) {
        GameActionException.throwIfPresent(costHandlers().handlerFor(cost)
                .check(castContext(gameData, player, card), cost, xValue, objects));
    }

    /** The permanent or exiled card {@code objectId} names for a cost that chooses one, or nothing. */
    public CostObjects chosenObjects(GameData gameData, UUID objectId) {
        if (objectId == null) {
            return CostObjects.NONE;
        }
        ExiledCardEntry exiled = gameData.findExiledCard(objectId);
        return exiled == null ? CostObjects.permanents(List.of(objectId))
                : CostObjects.exiledCards(List.of(exiled.card()));
    }

    /** What a "choose a creature you control or a warped creature card you own in exile" cost chose, with its power. */
    public record ChosenCreatureOrWarpedCard(UUID permanentId, Card card, int power) {
    }

    /** The object {@code chosen} names for such a cost, which its handler accepted. */
    public ChosenCreatureOrWarpedCard chosenCreatureOrWarpedCard(GameData gameData, CostObjects chosen) {
        if (!chosen.exiledCards().isEmpty()) {
            Card warped = chosen.exiledCards().getFirst();
            return new ChosenCreatureOrWarpedCard(null, warped,
                    warped.getPower() == null ? 0 : Math.max(0, warped.getPower()));
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, chosen.permanentIds().getFirst());
        return new ChosenCreatureOrWarpedCard(permanent.getId(), null,
                Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)));
    }

    /** Validates the creature subtype chosen as an additional cast cost. */
    public void validateChooseCreatureTypeCost(Card card, CardSubtype chosenSubtype) {
        if (chosenSubtype == null || !CardSubtype.rulesCreatureTypes().contains(chosenSubtype)) {
            throw new IllegalStateException("Choose a creature type to cast " + card.getName());
        }
    }

    /** Validates the caster's chosen X against a range declared by an additional cast cost. */
    public void validateChooseXValueCost(Card card, ChooseXValueCost cost, int chosenXValue) {
        if (chosenXValue < cost.minValue() || chosenXValue > cost.maxValue()) {
            throw new IllegalStateException("X must be between " + cost.minValue() + " and "
                    + cost.maxValue() + " for " + card.getName());
        }
    }

    /**
     * Builds the mana-symbol suffix paid for a mana escalate or entwine cost: the cost repeated once per payment
     * {@link #escalatePayments} owes. Empty when there is no mana escalate or entwine cost or nothing is owed.
     */
    public String escalateManaSuffix(Card card, EscalateCost cost, int modesChosen) {
        if (cost == null || cost.manaCost() == null) {
            return "";
        }
        return cost.manaCost().repeat(escalatePayments(card, cost, modesChosen));
    }

    /**
     * How many times an escalate or entwine cost is paid for {@code modesChosen} modes of {@code card}'s modal
     * choice (CR 702.120a: one payment per mode beyond the first; CR 702.42a: one payment for choosing all modes
     * instead of the number specified); none when no mode count is known. Rejects an entwine choice of more modes
     * than specified but fewer than all.
     */
    public int escalatePayments(Card card, EscalateCost cost, int modesChosen) {
        if (modesChosen < 1) {
            return 0;
        }
        ChooseOneEffect modal = card.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Escalate and entwine require a modal spell: " + card.getName()));
        if (cost.kind() == EscalateCost.Kind.ENTWINE && modesChosen > modal.choicesRequired()
                && modesChosen != modal.options().size()) {
            throw new IllegalStateException("Choose exactly " + modal.choicesRequired()
                    + " modes, or all modes when paying entwine for " + card.getName());
        }
        return cost.payments(modesChosen, modal.choicesRequired());
    }

    /** Builds the selected mode's additional mana-cost suffix for a tiered spell. */
    public String tieredManaSuffix(TieredManaCost cost, int modeIndex) {
        if (cost == null) {
            return "";
        }
        if (modeIndex < 0 || modeIndex >= cost.additionalManaCosts().size()) {
            throw new IllegalStateException("Invalid tiered mode index: " + modeIndex);
        }
        return cost.additionalManaCosts().get(modeIndex);
    }

    /** Validates the selected mode for a tiered spell's additional mana cost. */
    public void validateTieredManaCost(Card card, TieredManaCost cost, int modeIndex) {
        if (modeIndex < 0 || modeIndex >= cost.additionalManaCosts().size()) {
            throw new IllegalStateException("Invalid tiered mode for " + card.getName());
        }
    }

    /**
     * Builds the mana-symbol suffix paid for a {@link RepeatableAdditionalManaCost} — the caster's
     * chosen payments concatenated, so the normal mana path pays them as part of the spell's total
     * cost (CR 601.2f–h), exactly as escalate's suffix is paid. Rejects a payment that is not one
     * of the cost's declared options, and any payment at all on a spell without the cost.
     */
    public String repeatedAdditionalCostSuffix(Card card, RepeatableAdditionalManaCost cost, List<String> payments) {
        if (payments == null || payments.isEmpty()) {
            return "";
        }
        if (cost == null) {
            throw new IllegalStateException(card.getName() + " has no repeatable additional cost to pay");
        }
        int[] paymentCounts = new int[cost.paymentOptions().size()];
        for (String payment : payments) {
            int optionIndex = -1;
            int matchingOptionIndex = -1;
            for (int i = 0; i < cost.paymentOptions().size(); i++) {
                RepeatableAdditionalManaCost.PaymentOption option = cost.paymentOptions().get(i);
                if (option.manaCost().equals(payment)) {
                    matchingOptionIndex = i;
                    if (paymentCounts[i] < option.maxPayments()) {
                        optionIndex = i;
                        break;
                    }
                }
            }
            if (optionIndex < 0) {
                if (matchingOptionIndex >= 0
                        && cost.paymentOptions().get(matchingOptionIndex).maxPayments() != Integer.MAX_VALUE) {
                    throw new IllegalStateException("Additional cost payment " + payment
                            + " may be paid at most "
                            + cost.paymentOptions().get(matchingOptionIndex).maxPayments() + " time(s) for "
                            + card.getName());
                }
                throw new IllegalStateException("Invalid additional cost payment " + payment
                        + " for " + card.getName());
            }
            paymentCounts[optionIndex]++;
        }
        return String.join("", payments);
    }

    /**
     * True when {@code pool} can pay the spell's mana cost with the mana alternative of its "[A] or [B]" additional
     * cost added, as one total cost (CR 601.2f).
     */
    public boolean canAffordManaAlternative(GameData gameData, UUID playerId, Card card, PayManaCost alternative,
                                            ManaPool pool, Zone sourceZone) {
        return canAffordManaOption(gameData, playerId, card, alternative.manaCost(), pool, false, sourceZone);
    }

    private boolean canAffordManaOption(GameData gameData, UUID playerId, Card card,
                                        String optionManaCost, ManaPool pool, boolean baseManaCostWaived,
                                        Zone sourceZone) {
        if (pool == null) {
            return false;
        }
        ManaCost ownManaCost = gameData.manaCostOf(card);
        ManaCost baseCost = !baseManaCostWaived && ownManaCost != null ? ownManaCost : new ManaCost("");
        for (PayLifeToReduceColoredCastCostEffect effect : lifeForColoredCostEffects(gameData, playerId, card)) {
            baseCost = baseCost.reducedByColoredOnly(new ManaCost(effect.reductionManaCost()));
        }
        ManaCost optionCost = new ManaCost(optionManaCost);
        ManaCost totalCost = baseCost.increasedBy(optionCost);
        if (castingCostService == null) {
            return totalCost.canPay(pool, ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                    new ManaPaidFor.Spell(card).withCast(ManaSpendRules.castFacts(gameData, playerId, sourceZone))), 0);
        }
        CastingCostService castCosts = castingCostService.getObject();
        // The option's mana, less what its life side would have taken off the mana cost, counts toward a minimum total cost.
        int outsideCostChanges = totalCost.getManaValue()
                - (baseManaCostWaived || ownManaCost == null ? 0 : ownManaCost.getManaValue());
        int genericChange = castCosts.getTotalCostChange(gameData, playerId, card, 0, sourceZone,
                baseManaCostWaived ? "" : null, outsideCostChanges) - outsideCostChanges;
        return castCosts.canPayTotalMana(gameData, playerId, card,
                castCosts.applyColoredManaCostReductions(gameData, playerId, card, totalCost), genericChange, pool,
                sourceZone);
    }

    /**
     * Runs the single-sacrifice legality checks without mutating anything
     * ({@link PermanentSacrificePaymentSupport#checkChosenForSpell}). Returns the permanent that would be sacrificed.
     * Also used for kicker sacrifice costs.
     */
    public Permanent validateSingleSacrificeCost(GameData gameData, Player player, Card sourceCard,
                                                 UUID sacrificePermanentId, String typeDescription,
                                                 Predicate<Permanent> typeCheck) {
        GameActionException.throwIfPresent(PermanentSacrificePaymentSupport.checkChosenForSpell(gameData,
                gameQueryService, player, sourceCard, sacrificePermanentId, typeDescription, typeCheck));
        return gameQueryService.findPermanentById(gameData, sacrificePermanentId);
    }

    /**
     * How many counters a spell-casting "remove counters" cost can take from {@code permanent}: of any kind for a null
     * {@code counterType}, -1/-1 and +1/+1 counters for {@link CounterType#ANY}, else of that kind. A stun counter an
     * opponent's Fear of Sleep Paralysis keeps on it never counts ({@link CounterReplacements#removableCounterCount}):
     * the cost can't be paid with it (CR 118.3).
     */
    public int removableCostCounters(GameData gameData, Permanent permanent, CounterType counterType) {
        if (counterType == null) {
            return gameQueryService.counterReplacements().removableCounterTotal(gameData, permanent);
        }
        if (counterType == CounterType.ANY) {
            return gameQueryService.counterReplacements()
                    .removableCounterCount(gameData, permanent, CounterType.MINUS_ONE_MINUS_ONE)
                    + gameQueryService.counterReplacements()
                            .removableCounterCount(gameData, permanent, CounterType.PLUS_ONE_PLUS_ONE);
        }
        return gameQueryService.counterReplacements().removableCounterCount(gameData, permanent, counterType);
    }

    /**
     * What {@code playerId} could each name to pay {@code cost}, one of a spell's costs, as its {@link CostHandler} says
     * it before X is announced; nothing for a cost without one. The card cast is among them when it is still in a zone
     * the cost takes cards from, as no card is named here.
     */
    public <C extends CostEffect> CostObjects candidates(GameData gameData, UUID playerId, C cost) {
        return costHandlers().find(cost)
                .map(handler -> handler.candidates(castContext(gameData, playerId, null), cost, 0))
                .orElse(CostObjects.NONE);
    }

    /** Whether {@code cost}'s {@link CostHandler} could pay it for the cast of {@code card} with {@code xValue}. */
    public <C extends CostEffect> boolean canPay(GameData gameData, UUID playerId, Card card, C cost, int xValue) {
        return costHandlers().handlerFor(cost).canPay(castContext(gameData, playerId, card), cost, xValue);
    }

    /**
     * How many counters {@code cost}, one that removes counters from among permanents, could still take from each of
     * {@code playerId}'s permanents once one is taken for each time {@code chosen} names a permanent; empty for any
     * other cost.
     */
    public <C extends CostEffect> Map<UUID, Integer> removableCounters(GameData gameData, UUID playerId, C cost,
                                                                       List<UUID> chosen) {
        return costHandlers().handlerFor(cost) instanceof ChosenCountersCostHandler<C> handler
                ? handler.countersLeft(castContext(gameData, playerId, null), cost, chosen) : Map.of();
    }

    public int resolveCollectEvidenceMinimumManaValue(GameData gameData, CollectEvidenceCost cost,
                                                      UUID targetId, List<UUID> targetIds) {
        if (cost == null) {
            return 0;
        }
        if (!cost.usesTargetManaValue()) {
            return cost.minimumManaValue();
        }
        List<UUID> allTargetIds = new ArrayList<>();
        if (targetIds != null) {
            allTargetIds.addAll(targetIds);
        }
        if (targetId != null) {
            allTargetIds.add(targetId);
        }
        return allTargetIds.stream()
                .distinct()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .mapToInt(p -> gameQueryService.getPermanentManaValue(gameData, p))
                .sum();
    }

    /**
     * Counts how many modes a modal encoding selects for an escalate payment. Returns 0 when the
     * card has no {@link ChooseOneEffect} (caller should not have an escalate cost in that case).
     */
    public int countChosenModes(Card card, int modeEncoding) {
        return card.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .map(coe -> coe.decodeModeIndices(modeEncoding).size())
                .orElse(0);
    }
}
