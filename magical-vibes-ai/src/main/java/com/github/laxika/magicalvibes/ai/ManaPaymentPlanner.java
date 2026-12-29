package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForManaEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Finds the mana abilities with which an AI pays a cost: of the payments its mana sources can make, the one that takes
 * the least from it. Whether a cost can be paid and how it is paid are both answered by this search, so they agree.
 *
 * <p>Every payment may use the abilities that tap their source and cost no mana. One worth more than that
 * ({@link PaymentWorth}) also uses the others {@link #plans} accepts: those without {@code {T}} (a counter, life, their
 * source's sacrifice), and those that cost mana themselves ({@link Conversion}). An ability that costs mana is used at
 * most once a payment, after sources whose mana pays for it, and that mana is spent as the engine will spend it, so only
 * what is left counts.
 *
 * <p>The least taken is, in this order: untapped sources, counters and energy, an artifact or token made to be given up
 * for mana, life, and any other permanent. An AI never pays its last life, and which of these it takes at all is the
 * worth of the payment. Of plans that take the same, it is the one that leaves the mana more can be paid with
 * ({@link #flexibilityPrice}).
 *
 * <p>Mana with a spending restriction or a rider (CR 106.6) is planned as the ability makes it, so a cost is paid with
 * mana that only some spells may be paid with whenever it is one of them.
 */
final class ManaPaymentPlanner {

    private static final int MAX_SEARCH_NODES = 100_000;
    private static final int MAX_CONVERSION_NODES = 20_000;
    /** The most abilities that cost mana in one payment. */
    private static final int MOST_CONVERSIONS = 3;
    /** The most times one ability without {T} is activated in one payment. */
    private static final int MOST_REPEATS = 10;

    private static final int ACTIVATION_PRICE = 100;
    private static final int COUNTER_PRICE = 1_000;
    private static final int ONE_SHOT_PRICE = 2_000;
    private static final int TOKEN_CREATURE_PRICE = 5_000;
    private static final int LIFE_PRICE = 10_000;
    private static final int PERMANENT_PRICE = 40_000;
    private static final int PRICE_PER_MANA_VALUE = 1_000;
    private static final int ATTACHED_TAP_TRIGGER_PRICE = 1_000_000;

    private static final ManaPool PLENTY_OF_MANA = new ManaPool();

    static {
        for (ManaColor color : ManaColor.values()) {
            PLENTY_OF_MANA.add(color, 100);
        }
    }

    /** The permanents whose mana a cost may be paid with. */
    enum Sources { ANY, CREATURES, BASIC_LANDS }

    /**
     * A payment to plan.
     *
     * @param pool         the player's pool before it
     * @param judge        how the payment is judged with the kinds of mana a pool holds
     * @param excluded     permanents that may not be used
     * @param kept         permanents that give only the mana they are tapped for at no other cost, and that no other
     *                     ability's cost takes
     * @param givenUp      permanents that must still be on the battlefield once the mana is made, to be given up for
     *                     another cost: they give only mana that leaves them there
     * @param besides      what is paid besides the mana
     * @param whileCasting whether a spell is being cast, so that no ability needing priority gives any mana
     */
    record Payment(GameData gameData, UUID playerId, ManaPool pool, Function<ManaPool, Judge> judge, Sources sources,
                   Set<UUID> excluded, Set<UUID> kept, Set<UUID> givenUp, OtherCosts besides, boolean whileCasting,
                   PaymentWorth worth) {

        /** Paying what {@code judge} judges from {@code playerId}'s pool and any of their permanents. */
        static Payment of(GameData gameData, UUID playerId, Function<ManaPool, Judge> judge, PaymentWorth worth) {
            return new Payment(gameData, playerId, gameData.playerManaPools.get(playerId), judge, Sources.ANY, Set.of(),
                    Set.of(), Set.of(), OtherCosts.NONE, false, worth);
        }

        /** Whether the pool as it is now covers the cost. */
        boolean isPaid() {
            return judge.apply(pool).pays().test(pool);
        }

        Payment sparing(Set<UUID> newExcluded, Set<UUID> newKept) {
            return new Payment(gameData, playerId, pool, judge, sources, newExcluded, newKept, givenUp, besides,
                    whileCasting, worth);
        }

        Payment givingUp(Set<UUID> newGivenUp) {
            return new Payment(gameData, playerId, pool, judge, sources, excluded, kept, newGivenUp, besides,
                    whileCasting, worth);
        }

        Payment besides(OtherCosts costs) {
            return new Payment(gameData, playerId, pool, judge, sources, excluded, kept, givenUp, costs, whileCasting,
                    worth);
        }

        Payment ofSpell(Sources spendableSources) {
            return new Payment(gameData, playerId, pool, judge, spendableSources, excluded, kept, givenUp, besides, true,
                    worth);
        }
    }

    /**
     * What a payment does with mana of the kinds it was made for: whether a pool of it covers the cost, and whether mana
     * with a restriction may be spent on it.
     */
    record Judge(Predicate<ManaPool> pays, Predicate<ManaRestriction> spends) {
    }

    /**
     * What is paid once the mana is there, which the mana abilities must leave: {@code costs} of the ability of
     * {@code source}, {@code tapped} tapped permanents besides, and {@code life} besides what the costs take.
     */
    record OtherCosts(Permanent source, List<CostEffect> costs, Claim tapped, int life) {

        static final OtherCosts NONE = new OtherCosts(null, List.of(), null, 0);

        /** Whether these take of the same things as {@code cost}, uncounted ones: only one of the two is planned with. */
        private boolean compete(CostEffect cost) {
            return !(cost instanceof PayLifeCost || cost instanceof SacrificePermanentCost
                    || cost.tappedPermanentCount() != null || cost.consumesSourcePermanent()
                    || takenBy(cost, source) != null)
                    && costs.stream().anyMatch(other -> other.getClass() == cost.getClass());
        }
    }

    /**
     * One activation of a mana ability of a permanent, or, without {@code abilityIndex}, tapping a land whose types an
     * effect set, for one of the outputs it can have.
     *
     * @param spendsSource whether its cost takes the permanent itself off the battlefield
     * @param life         the life it takes, as a cost or as damage
     * @param claims       the other permanents its cost takes
     * @param takes        how much its cost takes of what other costs may take too
     */
    record ManaUse(UUID permanentId, Integer abilityIndex, boolean taps, Map<ManaUnit, Integer> output, int price,
                   int life, boolean spendsSource, List<Claim> claims, Map<Shared, Integer> takes) {

        private boolean isRestricted() {
            return output.keySet().stream().anyMatch(unit -> !unit.isUnrestricted());
        }

        private ManaUse pricedMore(int more) {
            return more == 0 ? this : new ManaUse(permanentId, abilityIndex, taps, output, price + more, life,
                    spendsSource, claims, takes);
        }
    }

    /** What several costs take of by number: a player's energy or hand, or one kind of counter on a permanent. */
    record Shared(Kind kind, UUID permanentId, CounterType counterType) {

        enum Kind { ENERGY, HAND_CARDS, COUNTERS }

        private static final Shared ENERGY = new Shared(Kind.ENERGY, null, null);
        private static final Shared HAND_CARDS = new Shared(Kind.HAND_CARDS, null, null);

        private int held(GameData gameData, UUID playerId) {
            return switch (kind) {
                case ENERGY -> gameData.playerEnergyCounters.getOrDefault(playerId, 0);
                case HAND_CARDS -> gameData.playerHands.getOrDefault(playerId, List.of()).size();
                case COUNTERS -> gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .filter(permanent -> permanent.getId().equals(permanentId))
                        .mapToInt(permanent -> permanent.getCounterCount(counterType)).sum();
            };
        }
    }

    /** {@code count} of the permanents {@code candidateIds}, tapped for a cost, or sacrificed for it, for {@code price}. */
    record Claim(int count, List<UUID> candidateIds, boolean tapped, int price) {
    }

    /** The abilities to activate, in order. */
    record Plan(List<ManaUse> uses) {
    }

    /** What {@code cost} of an ability of {@code source} takes by number, {@code null} for any other cost. */
    private static Map.Entry<Shared, Integer> takenBy(CostEffect cost, Permanent source) {
        return switch (cost) {
            case PayEnergyCost energy when energy.amount() instanceof Fixed(int amount) ->
                    Map.entry(Shared.ENERGY, amount);
            case HandCardCost cards when cards.exactCount() -> Map.entry(Shared.HAND_CARDS, cards.count());
            case RemoveCounterFromSourceCost remove when remove.counterType() != CounterType.ANY && source != null ->
                    Map.entry(new Shared(Shared.Kind.COUNTERS, source.getId(), remove.counterType()), remove.count());
            default -> null;
        };
    }

    private static Map<Shared, Integer> takenBy(List<? extends CardEffect> costs, Permanent source) {
        Map<Shared, Integer> taken = Map.of();
        for (CardEffect effect : costs) {
            Map.Entry<Shared, Integer> takes = effect instanceof CostEffect cost ? takenBy(cost, source) : null;
            if (takes != null) {
                taken = taken.isEmpty() ? new HashMap<>() : taken;
                taken.merge(takes.getKey(), takes.getValue(), Integer::sum);
            }
        }
        return taken;
    }

    /** One activation's exclusive uses; {@code alikeBefore} is an earlier source as good as this one, or -1. */
    private record ManaSource(List<ManaUse> uses, int alikeBefore) {
    }

    /** An ability that makes mana of mana: its exclusive uses and what one activation costs. */
    private record Conversion(List<ManaUse> uses, ManaCost cost, int moreGeneric, ManaPaidFor paidFor,
                              ManaSpendContext context, int alikeBefore) {

        private Conversion with(List<ManaUse> newUses) {
            return new Conversion(newUses, cost, moreGeneric, paidFor, context, alikeBefore);
        }

        private Conversion in(ManaSpendContext newContext) {
            return new Conversion(uses, cost, moreGeneric, paidFor, newContext, alikeBefore);
        }

        private boolean spends(ManaRestriction restriction) {
            return cost.spends(context, restriction);
        }

        private boolean payableFrom(ManaPool pool) {
            return cost.canPay(pool, context, 0, moreGeneric);
        }

        private ManaPool paidFrom(ManaPool pool) {
            ManaPool left = pool.copy();
            cost.pay(left, context, 0, moreGeneric);
            return left;
        }
    }

    private final GameQueryService gameQueryService;
    private final PotentialManaService potentialManaService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final ManaSpendRules manaSpendRules;

    ManaPaymentPlanner(GameQueryService gameQueryService, PotentialManaService potentialManaService,
                       ManaSpendRules manaSpendRules) {
        this.gameQueryService = gameQueryService;
        this.potentialManaService = potentialManaService;
        this.manaSpendRules = manaSpendRules;
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
    }

    /**
     * Whether a payment worth it is also made with {@code ability}, a mana ability that isn't just tapped for: one that
     * costs mana, or a counter, life or its source's sacrifice without {@code {T}}. Not one that asks for an X or needs
     * its player to have priority, nor one that takes another permanent or a card without tapping its source: what those
     * are worth depends on more than what is paid for.
     */
    static boolean plans(ActivatedAbility ability) {
        String manaCost = ability.getManaCost();
        if (ability.isRequiresTap() && manaCost == null || !AbilityActivationService.isManaAbility(ability)
                || PotentialManaService.needsPriority(ability)
                || ability.getTimingRestriction() == ActivationTimingRestriction.SORCERY_SPEED
                || manaCost != null && (manaCost.contains("X") || manaCost.contains("/P"))) {
            return false;
        }
        boolean costs = manaCost != null;
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof RemoveCountersForManaEffect) {
                return false;
            }
            if (effect instanceof CostEffect) {
                if (!(effect instanceof SacrificeSelfCost || effect instanceof PayLifeCost
                        || effect instanceof RemoveCounterFromSourceCost
                        || effect instanceof TapMultiplePermanentsCost tap && tap.count() instanceof Fixed)) {
                    return false;
                }
                costs = true;
            }
        }
        return costs;
    }

    /** The cheapest plan of {@code payment}, empty of uses when its pool pays already, {@code null} when none pays. */
    Plan cheapest(Payment payment) {
        return search(payment, false);
    }

    /** Whether {@link #cheapest} finds a plan, looking no further than the first. */
    boolean canPay(Payment payment) {
        return search(payment, true) != null;
    }

    private Plan search(Payment payment, boolean firstPlanOnly) {
        Judge judge = payment.judge().apply(payment.pool());
        if (judge.pays().test(payment.pool())) {
            return new Plan(List.of());
        }
        return gameQueryService.withQueryScope(payment.gameData(), () -> {
            Search search = new Search(payment, firstPlanOnly);
            search.judge = judge;
            collectSources(payment, search);
            search.run();
            return search.best;
        });
    }

    /** One search: every way to use the sources, cut off where it takes more than the best plan so far. */
    private final class Search {

        private final Payment payment;
        private final boolean firstPlanOnly;
        private final List<ManaSource> sources = new ArrayList<>();
        private final List<Conversion> conversions = new ArrayList<>();
        private final int spareLife;
        private final List<Claim> besides;
        private final Map<Shared, Integer> shared;
        private Judge judge;
        private boolean[] sourcesTaken;
        private boolean[] conversionsTaken;
        private final List<ManaUse> uses = new ArrayList<>();
        private final Set<UUID> tapped = new HashSet<>();
        private final Set<UUID> spent = new HashSet<>();
        private int price;
        private int life;
        private int nodes;
        private int mostNodes = MAX_SEARCH_NODES;
        private Plan best;
        private int bestPrice = Integer.MAX_VALUE;

        private Search(Payment payment, boolean firstPlanOnly) {
            this.payment = payment;
            this.firstPlanOnly = firstPlanOnly;
            this.spareLife = payment.gameData().getLife(payment.playerId()) - 1 - lifeBesides(payment);
            this.besides = claimsBesides(payment);
            this.shared = new HashMap<>(takenBy(payment.besides().costs(), payment.besides().source()));
        }

        /** Abilities that cost mana are tried only while nothing else pays, or only something worse than a source. */
        private void run() {
            sourcesTaken = new boolean[sources.size()];
            conversionsTaken = new boolean[conversions.size()];
            payFrom(payment.pool(), 0, 0);
            mostNodes = nodes + MAX_CONVERSION_NODES;
            for (int count = 1; count <= Math.min(MOST_CONVERSIONS, conversions.size()); count++) {
                if (best != null && (firstPlanOnly || bestPrice < LIFE_PRICE)) {
                    return;
                }
                convert(payment.pool(), count);
            }
        }

        private boolean cutOff() {
            return ++nodes > mostNodes || price >= bestPrice || firstPlanOnly && best != null;
        }

        /** Pays from {@code pool} and the sources from {@code from} on; the first {@code ordered} uses stay first. */
        private void payFrom(ManaPool pool, int from, int ordered) {
            if (cutOff()) {
                return;
            }
            if (judge.pays().test(pool)) {
                // More uses leave the costs that take permanents no more of them.
                if (claimsMet()) {
                    bestPrice = price;
                    best = new Plan(inOrder(uses, ordered));
                }
                return;
            }
            for (int i = from; i < sources.size(); i++) {
                if (!worthTrying(i)) {
                    continue;
                }
                sourcesTaken[i] = true;
                for (ManaUse use : sources.get(i).uses()) {
                    if (take(use)) {
                        payFrom(with(pool, use), i + 1, ordered);
                        giveBack(use);
                    }
                }
                sourcesTaken[i] = false;
            }
        }

        /** Uses {@code count} more abilities that cost mana, then pays from what they leave. */
        private void convert(ManaPool pool, int count) {
            if (count == 0) {
                payFrom(pool, 0, uses.size());
                return;
            }
            for (int i = 0; i < conversions.size(); i++) {
                int alike = conversions.get(i).alikeBefore();
                if (conversionsTaken[i] || alike >= 0 && !conversionsTaken[alike]) {
                    continue;
                }
                conversionsTaken[i] = true;
                feed(conversions.get(i), pool, 0, count);
                conversionsTaken[i] = false;
            }
        }

        /** Uses sources from {@code from} on until {@code pool} pays for {@code conversion}, then that. */
        private void feed(Conversion conversion, ManaPool pool, int from, int count) {
            if (cutOff()) {
                return;
            }
            if (conversion.payableFrom(pool)) {
                ManaPool left = conversion.paidFrom(pool);
                for (ManaUse use : conversion.uses()) {
                    if (take(use)) {
                        convert(with(left, use), count - 1);
                        giveBack(use);
                    }
                }
                return;
            }
            UUID fed = conversion.uses().getFirst().permanentId();
            for (int i = from; i < sources.size(); i++) {
                if (!worthTrying(i)) {
                    continue;
                }
                sourcesTaken[i] = true;
                for (ManaUse use : sources.get(i).uses()) {
                    // What takes other permanents waits until those have given their mana.
                    if (use.claims().isEmpty() && !use.permanentId().equals(fed) && take(use)) {
                        feed(conversion, with(pool, use), i + 1, count);
                        giveBack(use);
                    }
                }
                sourcesTaken[i] = false;
            }
        }

        private boolean worthTrying(int source) {
            int alike = sources.get(source).alikeBefore();
            return !sourcesTaken[source] && (alike < 0 || sourcesTaken[alike]);
        }

        private boolean take(ManaUse use) {
            if (use.taps() && tapped.contains(use.permanentId()) || spent.contains(use.permanentId())
                    || use.life() > 0 && life + use.life() > spareLife || !leavesEnough(use)) {
                return false;
            }
            use.takes().forEach((what, count) -> shared.merge(what, count, Integer::sum));
            uses.add(use);
            if (use.taps()) {
                tapped.add(use.permanentId());
            }
            if (use.spendsSource()) {
                spent.add(use.permanentId());
            }
            price += use.price();
            life += use.life();
            return true;
        }

        /** Whether what the uses and the other costs share has enough left for {@code use} too (CR 118.3). */
        private boolean leavesEnough(ManaUse use) {
            for (Map.Entry<Shared, Integer> takes : use.takes().entrySet()) {
                if (shared.getOrDefault(takes.getKey(), 0) + takes.getValue()
                        > takes.getKey().held(payment.gameData(), payment.playerId())) {
                    return false;
                }
            }
            return true;
        }

        private void giveBack(ManaUse use) {
            uses.removeLast();
            use.takes().forEach((what, count) -> shared.merge(what, -count, Integer::sum));
            if (use.taps()) {
                tapped.remove(use.permanentId());
            }
            if (use.spendsSource()) {
                spent.remove(use.permanentId());
            }
            price -= use.price();
            life -= use.life();
        }

        private static ManaPool with(ManaPool pool, ManaUse use) {
            ManaPool next = pool.copy();
            use.output().forEach(next::add);
            return next;
        }

        /** Whether each cost that takes other permanents can have its own. */
        private boolean claimsMet() {
            List<List<UUID>> candidates = new ArrayList<>();
            for (ManaUse use : uses) {
                if (!claim(use.claims(), candidates)) {
                    return false;
                }
            }
            if (!claim(besides, candidates)) {
                return false;
            }
            candidates.sort(Comparator.comparingInt(List::size));
            Map<UUID, Integer> takenBy = new HashMap<>();
            for (int i = 0; i < candidates.size(); i++) {
                if (!assign(i, candidates, takenBy, new HashSet<>())) {
                    return false;
                }
            }
            return true;
        }

        /** Adds what {@code claims} may take to {@code candidates}; false when the uses leave too few. */
        private boolean claim(List<Claim> claims, List<List<UUID>> candidates) {
            for (Claim claim : claims) {
                List<UUID> left = claim.candidateIds().stream()
                        .filter(id -> !spent.contains(id) && !(claim.tapped() && tapped.contains(id))).toList();
                if (left.size() < claim.count()) {
                    return false;
                }
                for (int i = 0; i < claim.count(); i++) {
                    candidates.add(left);
                }
            }
            return true;
        }

        private static boolean assign(int index, List<List<UUID>> candidates, Map<UUID, Integer> takenBy,
                                      Set<UUID> visited) {
            for (UUID candidate : candidates.get(index)) {
                if (visited.add(candidate) && (!takenBy.containsKey(candidate)
                        || assign(takenBy.get(candidate), candidates, takenBy, visited))) {
                    takenBy.put(candidate, index);
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * {@code uses}, those after the first {@code ordered} sorted: a source that takes itself off the battlefield after
     * its other uses, and one that takes other permanents after those have given their mana, else the cheapest first.
     */
    private static List<ManaUse> inOrder(List<ManaUse> uses, int ordered) {
        List<ManaUse> all = new ArrayList<>(uses);
        all.subList(ordered, all.size()).sort(Comparator.comparingInt(
                (ManaUse use) -> use.claims().isEmpty() ? use.spendsSource() ? 1 : 0 : 2)
                .thenComparingInt(ManaUse::price));
        return List.copyOf(all);
    }

    private void collectSources(Payment payment, Search search) {
        GameData gameData = payment.gameData();
        List<List<ManaUse>> uses = new ArrayList<>();
        List<Conversion> conversions = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(payment.playerId(), List.of())) {
            if (payment.excluded().contains(permanent.getId()) || !isOf(payment, permanent)) {
                continue;
            }
            List<List<ManaUse>> own = new ArrayList<>();
            List<Conversion> ownConversions = new ArrayList<>();
            List<ManaUse> tapping = tapUses(payment, permanent);
            if (!tapping.isEmpty()) {
                own.add(tapping);
            }
            if (payment.worth().otherAbilities() && !payment.kept().contains(permanent.getId())) {
                addOtherUses(payment, permanent, own, ownConversions);
            }
            Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
            Stream.concat(own.stream(), ownConversions.stream().map(Conversion::uses)).flatMap(List::stream)
                    .flatMap(use -> use.output().keySet().stream())
                    .filter(ManaUnit::isUnrestricted).forEach(unit -> colors.add(unit.color()));
            own.forEach(source -> uses.add(flexiblyPriced(source, colors)));
            ownConversions.forEach(conversion ->
                    conversions.add(conversion.with(flexiblyPriced(conversion.uses(), colors))));
        }
        judgeWithManaOf(uses, conversions, payment, search);
        Set<UUID> particular = particularPermanents(uses, conversions);
        Map<Object, Integer> latest = new HashMap<>();
        for (List<ManaUse> source : uses) {
            search.sources.add(new ManaSource(source, alikeBefore(source, null, particular, search.besides, latest,
                    search.sources.size())));
        }
        latest.clear();
        for (Conversion conversion : conversions) {
            search.conversions.add(new Conversion(conversion.uses(), conversion.cost(), conversion.moreGeneric(),
                    conversion.paidFor(), conversion.context(),
                    alikeBefore(conversion.uses(), conversion.cost().toManaCostString()
                    + conversion.moreGeneric(), particular, search.besides, latest, search.conversions.size())));
        }
    }

    private static List<ManaUse> flexiblyPriced(List<ManaUse> uses, Set<ManaColor> colors) {
        return uses.stream().map(use -> use.pricedMore(flexibilityPrice(use, colors))).toList();
    }

    /**
     * What {@code use} costs more or less for what else its mana could pay, never enough to be worth another source: mana
     * only some payments may be made with goes first, and a source that can make more {@code colors} is kept for later.
     */
    private static int flexibilityPrice(ManaUse use, Set<ManaColor> colors) {
        return use.isRestricted() ? -1 : Math.max(0, colors.size() - 1) * 5;
    }

    /**
     * Has {@code payment} and what the {@code conversions} cost judged with every kind of mana there may be to pay with,
     * as only the mana a payment is judged with may be spent on it, and leaves out the uses that make none for either.
     */
    private void judgeWithManaOf(List<List<ManaUse>> uses, List<Conversion> conversions, Payment payment, Search search) {
        ManaPool kinds = payment.pool().copy();
        Stream.concat(uses.stream(), conversions.stream().map(Conversion::uses)).flatMap(List::stream)
                .forEach(use -> use.output().forEach((unit, amount) -> {
                    if (!unit.isUnrestricted() || !unit.riders().isEmpty()) {
                        kinds.add(unit, 1);
                    }
                }));
        if (kinds.getTotalAllMana() > payment.pool().getTotalAllMana()) {
            search.judge = payment.judge().apply(kinds);
        }
        conversions.replaceAll(conversion -> conversion.in(ManaSpendRules.contextFor(manaSpendRules,
                payment.gameData(), payment.playerId(), kinds, conversion.paidFor())));
        Set<ManaRestriction> unspendable = kinds.getUnitRestrictions().stream()
                .filter(restriction -> !search.judge.spends().test(restriction)
                        && conversions.stream().noneMatch(conversion -> conversion.spends(restriction)))
                .collect(Collectors.toSet());
        if (unspendable.isEmpty()) {
            return;
        }
        Predicate<ManaUse> useless = use -> use.output().keySet().stream()
                .allMatch(unit -> !unit.isUnrestricted() && unspendable.contains(unit.restriction()));
        uses.replaceAll(source -> source.stream().filter(useless.negate()).toList());
        uses.removeIf(List::isEmpty);
        conversions.replaceAll(conversion -> conversion.with(conversion.uses().stream().filter(useless.negate()).toList()));
        conversions.removeIf(conversion -> conversion.uses().isEmpty());
    }

    /** Whether {@code permanent} is one of the sources {@code payment} may use. */
    private boolean isOf(Payment payment, Permanent permanent) {
        return switch (payment.sources()) {
            case ANY -> true;
            case CREATURES -> gameQueryService.isCreature(payment.gameData(), permanent);
            case BASIC_LANDS -> gameQueryService.hasEffectiveSupertype(payment.gameData(), permanent,
                    CardSupertype.BASIC);
        };
    }

    /** The permanents one of which isn't as good as another like it: those with several uses, or that a cost may take. */
    private static Set<UUID> particularPermanents(List<List<ManaUse>> sources, List<Conversion> conversions) {
        Set<UUID> particular = new HashSet<>();
        Set<UUID> seen = new HashSet<>();
        List<List<ManaUse>> all = new ArrayList<>(sources);
        conversions.forEach(conversion -> all.add(conversion.uses()));
        for (List<ManaUse> uses : all) {
            if (!seen.add(uses.getFirst().permanentId())) {
                particular.add(uses.getFirst().permanentId());
            }
            uses.forEach(use -> use.claims().forEach(claim -> particular.addAll(claim.candidateIds())));
        }
        return particular;
    }

    /**
     * The latest source before {@code index} with uses as good as {@code uses}, -1 when there is none: leaving that out
     * and using this instead makes no other payment, nor leaves other permanents for the costs {@code besides} it.
     */
    private static int alikeBefore(List<ManaUse> uses, String cost, Set<UUID> particular, List<Claim> besides,
                                   Map<Object, Integer> latest, int index) {
        UUID permanentId = uses.getFirst().permanentId();
        List<Object> key = new ArrayList<>();
        key.add(cost);
        key.add(particular.contains(permanentId) ? List.of(permanentId, uses.getFirst().abilityIndex() == null
                ? -1 : uses.getFirst().abilityIndex()) : null);
        besides.forEach(claim -> key.add(claim.candidateIds().contains(permanentId)));
        for (ManaUse use : uses) {
            if (!use.claims().isEmpty()) {
                key.add(use.permanentId());
            }
            // Counters are the source's own; energy and cards are the same for all.
            key.add(Arrays.asList(use.output(), use.price(), use.life(), use.spendsSource(), use.takes().isEmpty() ? null
                    : use.takes().entrySet().stream().map(takes -> List.of(takes.getKey().kind(), takes.getValue(),
                    String.valueOf(takes.getKey().counterType()))).toList()));
        }
        Integer before = latest.put(key, index);
        return before == null ? -1 : before;
    }

    /** The ways to tap {@code permanent} for mana that cost none, only one of which can be used. */
    private List<ManaUse> tapUses(Payment payment, Permanent permanent) {
        GameData gameData = payment.gameData();
        UUID playerId = payment.playerId();
        if (permanent.isTapped() || !gameQueryService.canActivateManaAbility(gameData, permanent)
                || gameQueryService.isSummoningSickForTapCost(gameData, permanent, playerId)) {
            return List.of();
        }
        Card card = permanent.getCard();
        List<Map<ManaUnit, Integer>> landTypes = potentialManaService.landTypeOutputs(gameData, playerId, permanent);
        if (!landTypes.isEmpty()) {
            int price = ACTIVATION_PRICE + tapTriggerPrice(gameData, permanent);
            return landTypes.stream().map(output -> new ManaUse(permanent.getId(), null, true, output, price, 0, false,
                    List.of(), Map.of())).toList();
        }
        List<ManaUse> uses = new ArrayList<>();
        List<ActivatedAbility> abilities = potentialManaService.activatedAbilitiesFor(gameData, permanent, card);
        for (int i = 0; i < abilities.size(); i++) {
            ActivatedAbility ability = abilities.get(i);
            if (competes(payment, permanent, ability)) {
                continue;
            }
            if (payment.whileCasting()
                    ? potentialManaService.canTapForManaWhileCasting(ability, i, permanent, gameData, playerId)
                    : potentialManaService.canTapForManaNow(ability, i, permanent, gameData, playerId)) {
                uses.addAll(usesOf(payment, permanent, ability, i));
            }
        }
        return uses;
    }

    /** Whether {@code ability} gives up what {@code payment} keeps or needs for its other costs. */
    private static boolean competes(Payment payment, Permanent permanent, ActivatedAbility ability) {
        boolean kept = payment.kept().contains(permanent.getId());
        return (kept || !payment.besides().costs().isEmpty()) && ability.getEffects().stream()
                .anyMatch(effect -> effect instanceof CostEffect cost && (kept || payment.besides().compete(cost)));
    }

    /** Adds what {@code permanent} can give besides being tapped for mana at no mana cost ({@link #plans}). */
    private void addOtherUses(Payment payment, Permanent permanent, List<List<ManaUse>> sources,
                              List<Conversion> conversions) {
        GameData gameData = payment.gameData();
        UUID playerId = payment.playerId();
        List<ActivatedAbility> abilities = potentialManaService.activatedAbilitiesFor(gameData, permanent,
                permanent.getCard());
        for (int i = 0; i < abilities.size(); i++) {
            ActivatedAbility ability = abilities.get(i);
            if (!plans(ability) || !gameQueryService.canActivateManaAbility(gameData, permanent)
                    || !potentialManaService.canActivateWith(PLENTY_OF_MANA, gameData, playerId, permanent, i)
                    || !worthSpending(payment, permanent, ability)) {
                continue;
            }
            List<ManaUse> uses = usesOf(payment, permanent, ability, i);
            if (uses.isEmpty()) {
                continue;
            }
            int moreGeneric = potentialManaService.genericCostChange(gameData, playerId, permanent, i);
            if (ability.getManaCost() != null || moreGeneric > 0) {
                conversions.add(new Conversion(uses,
                        new ManaCost(ability.getManaCost() == null ? "{0}" : ability.getManaCost()), moreGeneric,
                        ManaPaidFor.ability(permanent, ability), null, -1));
                continue;
            }
            int most = Math.min(MOST_REPEATS, Math.min(countersToSpare(gameData, permanent, ability),
                    potentialManaService.activationsPayable(gameData, playerId, permanent, ability)));
            for (int activation = 0; activation < most; activation++) {
                sources.add(uses);
            }
        }
    }

    /** Whether {@code payment} is worth what {@code ability} takes ({@link PaymentWorth}). */
    private boolean worthSpending(Payment payment, Permanent permanent, ActivatedAbility ability) {
        GameData gameData = payment.gameData();
        PaymentWorth worth = payment.worth();
        if (!worth.likeSpell()
                && lifeTaken(gameData, payment.playerId(), permanent, ability.getEffects()) > 0) {
            return false;
        }
        return ability.isRequiresTap() || !spendsSource(ability)
                || worth(gameData, permanent) <= TOKEN_CREATURE_PRICE
                || worth.manaValue() > gameQueryService.getPermanentManaValue(gameData, permanent);
    }

    /** How often {@code ability} can remove its counters from {@code permanent} without a creature dying of it. */
    private int countersToSpare(GameData gameData, Permanent permanent, ActivatedAbility ability) {
        int most = Integer.MAX_VALUE;
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof RemoveCounterFromSourceCost remove
                    && remove.counterType() == CounterType.PLUS_ONE_PLUS_ONE
                    && gameQueryService.isCreature(gameData, permanent)) {
                most = Math.min(most, (gameQueryService.getEffectiveToughness(gameData, permanent)
                        - permanent.getMarkedDamage() - 1) / Math.max(1, remove.count()));
            }
        }
        return most;
    }

    /** One use for each output {@code ability} can have, none when it takes more than {@code payment} is worth. */
    private List<ManaUse> usesOf(Payment payment, Permanent permanent, ActivatedAbility ability, int abilityIndex) {
        GameData gameData = payment.gameData();
        UUID playerId = payment.playerId();
        boolean spendsSource = spendsSource(ability);
        if (spendsSource && payment.givenUp().contains(permanent.getId())) {
            return List.of();
        }
        List<CardEffect> effects = ability.getEffects();
        List<Map<ManaUnit, Integer>> outputs = potentialManaService.manaOutputs(gameData, playerId, permanent, ability);
        if (outputs.isEmpty()) {
            return List.of();
        }
        int life = lifeTaken(gameData, playerId, permanent, effects);
        int price = ACTIVATION_PRICE + life * LIFE_PRICE
                + (ability.isRequiresTap() ? tapTriggerPrice(gameData, permanent) : 0);
        int givenUp = 0;
        List<Claim> claims = new ArrayList<>();
        Set<UUID> spared = new HashSet<>(payment.excluded());
        spared.addAll(payment.kept());
        for (CardEffect effect : effects) {
            if (effect instanceof CostEffect cost) {
                Claim claim = claimOf(payment, permanent, cost, spared);
                if (claim != null) {
                    claims.add(claim);
                }
                givenUp += priceOf(gameData, permanent, cost, claim);
            } else if (effect instanceof RemoveCountersForManaEffect remove
                    && permanent.getCounterCount(remove.counterType()) > 0) {
                givenUp += COUNTER_PRICE;
            }
        }
        if (!givesUp(payment.worth(), givenUp, life)) {
            return List.of();
        }
        price += givenUp;
        Map<Shared, Integer> takes = takenBy(effects, permanent);
        List<ManaUse> uses = new ArrayList<>();
        for (Map<ManaUnit, Integer> output : outputs) {
            uses.add(new ManaUse(permanent.getId(), abilityIndex, ability.isRequiresTap(), output, price, life,
                    spendsSource, claims, takes));
        }
        return uses;
    }

    /**
     * Whether a payment of {@code worth} gives up counters, cards and permanents priced {@code givenUp} and {@code life}
     * for one use of an ability.
     */
    private static boolean givesUp(PaymentWorth worth, int givenUp, int life) {
        return worth.likeSpell()
                || (worth.otherAbilities() ? givenUp <= ONE_SHOT_PRICE : givenUp < COUNTER_PRICE && life == 0);
    }

    private static boolean spendsSource(ActivatedAbility ability) {
        return ability.getEffects().stream().anyMatch(effect -> effect instanceof ExileSelfCost
                || effect instanceof CostEffect cost && cost.consumesSourcePermanent());
    }

    /** The life {@code effects} take from their controller, paid or as damage. */
    private int lifeTaken(GameData gameData, UUID playerId, Permanent permanent, List<CardEffect> effects) {
        int life = lifePaid(gameData, playerId, permanent, effects);
        for (CardEffect effect : effects) {
            if (effect instanceof DamageDealingEffect damage && damage.damagesController()) {
                life += Math.max(0, amountEvaluationService.evaluate(gameData, damage.damageAmount(),
                        AmountContext.forManaAbility(permanent, playerId)));
            }
        }
        return life;
    }

    /** The life {@code playerId} pays for {@code costs} of an ability of {@code permanent}. */
    int lifePaid(GameData gameData, UUID playerId, Permanent permanent, List<? extends CardEffect> costs) {
        int life = 0;
        for (CardEffect cost : costs) {
            if (cost instanceof PayLifeCost pay) {
                life += Math.max(0, amountEvaluationService.evaluateCost(gameData, pay.amount(), playerId, permanent, 0));
            }
        }
        return life;
    }

    private int lifeBesides(Payment payment) {
        OtherCosts besides = payment.besides();
        return besides.life() + lifePaid(payment.gameData(), payment.playerId(), besides.source(), besides.costs());
    }

    /** The permanents {@code payment}'s other costs take. */
    private List<Claim> claimsBesides(Payment payment) {
        OtherCosts besides = payment.besides();
        List<Claim> claims = new ArrayList<>();
        if (besides.tapped() != null) {
            claims.add(besides.tapped());
        }
        for (CostEffect cost : besides.costs()) {
            Claim claim = claimOf(payment, besides.source(), cost, Set.of());
            if (claim != null) {
                claims.add(claim);
            }
        }
        return claims;
    }

    /**
     * The permanents {@code cost} takes besides {@code source} leaving, none of them among {@code sparedIds}, and none
     * {@code payment} gives up for another cost unless it only taps them; {@code null} when it takes none or not
     * a fixed number.
     */
    private Claim claimOf(Payment payment, Permanent source, CostEffect cost, Set<UUID> sparedIds) {
        GameData gameData = payment.gameData();
        boolean taps = cost.tappedPermanentCount() != null;
        int count;
        if (taps) {
            count = amountEvaluationService.evaluate(gameData, cost.tappedPermanentCount(),
                    AmountContext.forManaAbility(source, payment.playerId()));
        } else if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.exactCount()) {
            count = sacrifice.count();
        } else {
            return null;
        }
        if (count <= 0 || cost.consumedPermanentFilter() == null) {
            return null;
        }
        boolean excludesSource = taps ? cost.excludesSourceFromConsumedPermanents()
                : ((SacrificePermanentCost) cost).excludeSource();
        List<UUID> candidates = new ArrayList<>();
        int least = Integer.MAX_VALUE;
        for (Permanent candidate : gameData.playerBattlefields.getOrDefault(payment.playerId(), List.of())) {
            if (!(taps ? candidate.isTapped() : payment.givenUp().contains(candidate.getId()))
                    && !sparedIds.contains(candidate.getId())
                    && !(excludesSource && candidate.getId().equals(source.getId()))
                    && predicateEvaluationService.matchesPermanentPredicate(gameData, candidate,
                    cost.consumedPermanentFilter())) {
                candidates.add(candidate.getId());
                least = Math.min(least, taps ? ACTIVATION_PRICE : worth(gameData, candidate));
            }
        }
        return new Claim(count, candidates, taps, candidates.isEmpty() ? 0 : count * least);
    }

    /** What {@code cost} takes besides life and tapping {@code permanent}. */
    private int priceOf(GameData gameData, Permanent permanent, CostEffect cost, Claim claim) {
        if (cost instanceof ExileSelfCost || cost.consumesSourcePermanent()) {
            return worth(gameData, permanent);
        }
        if (cost instanceof PayLifeCost) {
            return 0;
        }
        if (cost instanceof HandCardCost) {
            return PERMANENT_PRICE;
        }
        if (claim != null) {
            return claim.price();
        }
        if (cost instanceof RemoveCounterFromSourceCost remove
                && remove.counterType() == CounterType.MINUS_ONE_MINUS_ONE) {
            return 0;
        }
        return COUNTER_PRICE;
    }

    /**
     * What giving up {@code permanent} costs: little for a noncreature token or an artifact that only makes mana, more
     * for a creature token, most for anything else.
     */
    private int worth(GameData gameData, Permanent permanent) {
        Card card = permanent.getCard();
        if (gameQueryService.isCreature(gameData, permanent)) {
            if (card.isToken()) {
                return TOKEN_CREATURE_PRICE;
            }
        } else if (card.isToken() || card.hasType(CardType.ARTIFACT) && !card.hasType(CardType.LAND)
                && card.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .allMatch(AbilityActivationService::isManaAbility)) {
            return ONE_SHOT_PRICE;
        }
        return PERMANENT_PRICE + PRICE_PER_MANA_VALUE * gameQueryService.getPermanentManaValue(gameData, permanent);
    }

    private static int tapTriggerPrice(GameData gameData, Permanent permanent) {
        boolean[] triggers = {false};
        gameData.forEachPermanent((controllerId, attachment) -> triggers[0] |= attachment.isAttached()
                && permanent.getId().equals(attachment.getAttachedTo())
                && !WatchedAbilities.printed(attachment.getCard(), Triggers.enchantedPermanentBecomesTapped(),
                Zone.BATTLEFIELD).isEmpty());
        return triggers[0] ? ATTACHED_TAP_TRIGGER_PRICE : 0;
    }

    /** The colors {@code card} makes by being tapped for mana, by the lightweight mana estimator. */
    static Set<ManaColor> producedColors(Card card) {
        Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
        for (ActivatedAbility ability : ManaAbilities.withIntrinsic(card)) {
            if (PotentialManaService.isFreeTapManaAbility(ability)) {
                for (CardEffect effect : ability.getEffects()) {
                    addEstimatedColors(effect, colors);
                }
            }
        }
        return colors;
    }

    /**
     * Adds the colors an effect contributes to a card's producible-color set per the lightweight
     * mana estimator: a fixed single color, the listed ones of a choice of colors, or all five colors for a plain
     * any-color producer.
     * Special-routing producers contribute nothing (the estimator ignores them).
     */
    private static void addEstimatedColors(CardEffect effect, Set<ManaColor> colors) {
        if (effect instanceof ManaProducingEffect mp) {
            if (mp.estimatedManaColor() != null) {
                colors.add(mp.estimatedManaColor());
            } else if (mp.estimatedCountsAllColors()) {
                colors.addAll(ManaColor.COLORS);
            } else {
                colors.addAll(mp.estimatedMutuallyExclusiveManaColors());
            }
        }
    }
}
