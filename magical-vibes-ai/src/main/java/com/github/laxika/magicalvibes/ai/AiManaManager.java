package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.ability.ActivationMana;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ReturnSelfToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * Shared mana management logic for AI: virtual mana pool calculation,
 * land tapping, and X-cost spell management.
 */
public class AiManaManager {

    private final GameQueryService gameQueryService;
    private final PotentialManaService potentialManaService;
    private final ManaSpendRules manaSpendRules;
    private final ManaPaymentPlanner planner;

    /** A manager that judges payments with no spending permission and no restricted mana accepted. */
    public AiManaManager(GameQueryService gameQueryService, PotentialManaService potentialManaService) {
        this(gameQueryService, potentialManaService, null);
    }

    /** A manager that judges each payment by {@code manaSpendRules}, as the engine judges it. */
    public AiManaManager(GameQueryService gameQueryService, PotentialManaService potentialManaService,
                         ManaSpendRules manaSpendRules) {
        this.gameQueryService = gameQueryService;
        this.potentialManaService = potentialManaService;
        this.manaSpendRules = manaSpendRules;
        this.planner = new ManaPaymentPlanner(gameQueryService, potentialManaService, manaSpendRules);
    }

    /**
     * Callback for tapping a permanent for mana. When abilityIndex is null,
     * uses the basic tapPermanent path (for a land whose land types an effect set). When non-null,
     * activates the specific activated ability at that index.
     */
    @FunctionalInterface
    public interface ManaTapAction {
        void tap(int permanentIndex, Integer abilityIndex);

        /**
         * Answers the choice of a mana's color a tap opened with {@code key}, the color the payment was planned with.
         * An action that leaves the choice to be answered later does nothing.
         */
        default void chooseManaColor(String key) {
        }
    }

    /**
     * The payment {@code playerId} makes from {@code pool}, their pool or a copy of it, for {@code paidFor}: the mana
     * it may spend and how (CR 106.6, 609.4b). Building it only reads the game; nothing is opened on a pool.
     */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, paidFor);
    }

    /** As {@link #contextFor(GameData, UUID, ManaPool, ManaPaidFor)}, from {@code playerId}'s own pool. */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return contextFor(gameData, playerId, gameData.playerManaPools.get(playerId), paidFor);
    }

    public VirtualManaPool buildVirtualManaPool(GameData gameData, UUID aiPlayerId) {
        return potentialManaService.buildVirtualManaPool(gameData, aiPlayerId);
    }

    /**
     * The mana {@code playerId} could make for an activated ability: as {@link #buildVirtualManaPool}, with the mana of the
     * abilities a payment is planned with besides those that just tap their source. It may promise more than one
     * payment can give; {@link AiCostPayment#planAbility} tells.
     */
    public VirtualManaPool buildVirtualManaPoolForAbility(GameData gameData, UUID playerId) {
        return potentialManaService.buildVirtualManaPoolWith(gameData, playerId, ManaPaymentPlanner::plans);
    }

    /**
     * The mana {@code playerId} could pay for a spell with: as {@link #buildVirtualManaPool}, without the abilities that
     * can't be activated while casting ({@link PotentialManaService#buildVirtualManaPoolForCast}), but with those a spell's
     * payment is planned with besides the ones that just tap their source ({@link ManaPaymentPlanner#plans}). It may
     * promise more than one payment can give ({@link ManaPool#isUpperBound}); {@link #canPay} tells.
     */
    public VirtualManaPool buildVirtualManaPoolForCast(GameData gameData, UUID playerId) {
        return buildVirtualManaPoolForCast(gameData, playerId, Set.of());
    }

    /** As {@link #buildVirtualManaPoolForCast}, without the mana of the permanents {@code excludedPermanentIds}. */
    public VirtualManaPool buildVirtualManaPoolForCast(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds) {
        return potentialManaService.buildVirtualManaPoolForCast(gameData, playerId, excludedPermanentIds,
                ManaPaymentPlanner::plans);
    }

    /** As {@link #buildVirtualManaPool}, without the mana of the permanents {@code excludedPermanentIds}. */
    public VirtualManaPool buildVirtualManaPoolWithout(GameData gameData, UUID playerId,
                                                       Set<UUID> excludedPermanentIds) {
        return potentialManaService.buildVirtualManaPoolWithout(gameData, playerId, excludedPermanentIds);
    }

    /**
     * Builds a virtual mana pool from non-creature mana sources only (lands, artifacts, etc.).
     * Used to estimate mana available after an alpha strike where all creatures will be
     * tapped from attacking. Includes mana already in the pool plus untapped non-creature
     * permanents with mana abilities.
     */
    public VirtualManaPool buildLandOnlyVirtualManaPool(GameData gameData, UUID aiPlayerId) {
        return potentialManaService.buildLandOnlyVirtualManaPool(gameData, aiPlayerId);
    }

    /** The mana {@code playerId} takes to activate an ability ({@link PotentialManaService#activationMana}). */
    Optional<ActivationMana> activationMana(GameData gameData, UUID playerId, Permanent source, int abilityIndex,
                                            UUID targetId, List<UUID> targetIds, Integer announcedX) {
        return potentialManaService.activationMana(gameData, playerId, source, abilityIndex, targetId, targetIds,
                announcedX);
    }

    /** Whether {@code playerId}'s pool and mana sources pay {@code bill}. */
    public boolean canPay(GameData gameData, UUID playerId, ManaBill bill) {
        return canPay(paymentOf(gameData, playerId, bill));
    }

    /** Activates the mana abilities that pay {@code bill} for the least, none when they can't pay it. */
    public PaymentResult pay(GameData gameData, UUID playerId, ManaBill bill, ManaTapAction action) {
        return pay(paymentOf(gameData, playerId, bill), action);
    }

    /** The largest number from 1 to {@code most} whose {@code bill} {@code playerId} can pay, 0 when there is none. */
    public int mostPayable(GameData gameData, UUID playerId, int most, IntFunction<ManaBill> bill) {
        for (int number = most; number >= 1; number--) {
            if (canPay(gameData, playerId, bill.apply(number))) {
                return number;
            }
        }
        return 0;
    }

    boolean canPay(ManaPaymentPlanner.Payment payment) {
        return planner.canPay(payment);
    }

    /** The life {@code playerId} pays for {@code costs} of an ability of {@code source}. */
    int lifePaid(GameData gameData, UUID playerId, Permanent source, List<CostEffect> costs) {
        return planner.lifePaid(gameData, playerId, source, costs);
    }

    PaymentResult pay(ManaPaymentPlanner.Payment payment, ManaTapAction action) {
        ManaPaymentPlanner.Plan plan = planner.cheapest(payment);
        if (plan == null) {
            return PaymentResult.UNPAID;
        }
        UUID decision = activeDecision(payment.gameData());
        execute(payment, plan, action);
        return !Objects.equals(activeDecision(payment.gameData()), decision) ? PaymentResult.ASKED
                : payment.isPaid() ? PaymentResult.PAID
                : PaymentResult.UNPAID;
    }

    private ManaPaymentPlanner.Payment paymentOf(GameData gameData, UUID playerId, ManaBill bill) {
        ManaCost cost = bill.cost();
        int x = bill.x();
        return ManaPaymentPlanner.Payment.of(gameData, playerId, pool -> {
                    ManaSpendContext context = contextFor(gameData, playerId, pool, bill.paidFor());
                    return new ManaPaymentPlanner.Judge(bill.xColor() == null ? held -> cost.canPay(held, context, x, 0)
                            : held -> cost.canPay(held, context, x, Set.of(bill.xColor()), 0),
                            restriction -> cost.spends(context, restriction));
                }, bill.worth())
                .sparing(bill.excluded(), bill.kept())
                .besides(new ManaPaymentPlanner.OtherCosts(null, List.of(), null, bill.life()));
    }

    /** {@link #tapSourcesPaying(GameData, UUID, ManaDue, ManaTapAction, Set, Set)} with nothing given up besides. */
    boolean tapSourcesPaying(GameData gameData, UUID playerId, ManaDue due, ManaTapAction action,
                             Set<UUID> excludedPermanentIds) {
        return tapSourcesPaying(gameData, playerId, due, action, excludedPermanentIds, Set.of());
    }

    /**
     * Taps {@code playerId}'s mana sources, none of them among {@code excludedPermanentIds}, when they can give their
     * pool the mana {@code due} takes and leave {@code givenUp} on the battlefield; none is tapped when they can't.
     *
     * @return whether they can
     */
    boolean tapSourcesPaying(GameData gameData, UUID playerId, ManaDue due, ManaTapAction action,
                             Set<UUID> excludedPermanentIds, Set<UUID> givenUp) {
        ManaPaymentPlanner.Payment payment = paymentOf(gameData, playerId, due, excludedPermanentIds)
                .givingUp(givenUp);
        ManaPaymentPlanner.Plan plan = planner.cheapest(payment);
        if (plan == null) {
            return false;
        }
        execute(payment, plan, action);
        return true;
    }

    /**
     * Whether a mana ability of {@code permanent} takes it off the battlefield as a cost, by sacrificing it (Treasure,
     * Lotus Petal), exiling it (Mirrored Lotus) or putting it into its owner's hand or library: it can't both give that
     * mana and be given up for another cost of the same cast, as mana abilities are activated before costs are paid
     * (CR 601.2g, 601.2h). It still can give that of its other mana abilities ({@link #canPay(GameData, UUID, ManaDue,
     * Set, Set)}).
     */
    public boolean leavesBattlefieldForMana(GameData gameData, Permanent permanent) {
        return potentialManaService.activatedAbilitiesFor(gameData, permanent, permanent.getCard()).stream()
                .anyMatch(ability -> AbilityActivationService.isManaAbility(ability)
                        && ability.getEffects().stream().anyMatch(effect -> effect instanceof SacrificeSelfCost
                        || effect instanceof ExileSelfCost || effect instanceof ReturnSelfToHandCost
                        || effect instanceof PutSelfOnBottomOfOwnersLibraryCost));
    }

    /**
     * What {@code playerId}'s cast of {@code spell} takes when it pays {@code cost} with X {@code xValue} and
     * {@code additionalGeneric} more generic mana, spent as their permissions let them. The mana of X is counted by the
     * {X} in {@code cost}; for a cost without one it is among {@code additionalGeneric} already, and {@code xValue} only
     * tells how much of that is X, which the spell may let only some colors pay.
     */
    public ManaDue dueFor(GameData gameData, UUID playerId, Card spell, ManaCost cost, int xValue,
                          int additionalGeneric) {
        ManaPaidFor.Spell paidFor = ManaPaidFor.Spell.of(spell, false, xValue);
        return ManaDue.of(cost, xValue, additionalGeneric, List.of(), paidFor,
                contextFor(gameData, playerId, paidFor).permissions());
    }

    /**
     * Whether {@code playerId}'s pool and mana sources, none of them among {@code excludedPermanentIds}, give the mana
     * {@code due} takes.
     */
    public boolean canPay(GameData gameData, UUID playerId, ManaDue due, Set<UUID> excludedPermanentIds) {
        return canPay(gameData, playerId, due, excludedPermanentIds, Set.of());
    }

    /**
     * As {@link #canPay(GameData, UUID, ManaDue, Set)}, leaving {@code givenUp} on the battlefield to be given up for
     * another cost: they give their mana first, but not by an ability that takes them off it (CR 601.2g, 601.2h).
     */
    public boolean canPay(GameData gameData, UUID playerId, ManaDue due, Set<UUID> excludedPermanentIds,
                          Set<UUID> givenUp) {
        return planner.canPay(paymentOf(gameData, playerId, due, excludedPermanentIds).givingUp(givenUp));
    }

    /**
     * Whether they give it with {@code tapped} tapped for another cost, and leave {@code more} of {@code candidates} to
     * tap for that cost too: a permanent tapped for its mana can't be (CR 118.3).
     */
    public boolean canPayTapping(GameData gameData, UUID playerId, ManaDue due, Set<UUID> tapped, int more,
                                 List<UUID> candidates) {
        return candidates.size() >= more && planner.canPay(paymentOf(gameData, playerId, due, tapped)
                .besides(new ManaPaymentPlanner.OtherCosts(null, List.of(),
                        new ManaPaymentPlanner.Claim(more, candidates, true, 0), due.life())));
    }

    private ManaPaymentPlanner.Payment paymentOf(GameData gameData, UUID playerId, ManaDue due,
                                                 Set<UUID> excludedPermanentIds) {
        ManaCost cost = due.cost();
        ManaPaymentPlanner.Sources sources = ManaPaymentPlanner.Sources.ANY;
        PaymentWorth worth = PaymentWorth.ABILITY;
        if (due.paidFor() instanceof ManaPaidFor.Spell spell) {
            sources = spell.card().isRequiresBasicLandMana() ? ManaPaymentPlanner.Sources.BASIC_LANDS
                    : spell.card().isRequiresCreatureMana() ? ManaPaymentPlanner.Sources.CREATURES
                    : ManaPaymentPlanner.Sources.ANY;
            worth = PaymentWorth.ofSpell(gameData.manaValueOf(spell.card()) + spell.xValue());
        }
        return ManaPaymentPlanner.Payment.of(gameData, playerId, pool -> {
                            ManaSpendContext context = contextOf(gameData, playerId, pool, due);
                            return new ManaPaymentPlanner.Judge(held -> covers(held, context, cost, due),
                                    restriction -> cost.spends(context, restriction));
                        },
                        worth)
                .sparing(excludedPermanentIds, Set.of())
                .besides(new ManaPaymentPlanner.OtherCosts(null, List.of(), null, due.life()))
                .ofSpell(sources);
    }

    /** Whether {@code pool} pays {@code due}, with only the mana that may be spent on its spell. */
    boolean covers(GameData gameData, UUID playerId, ManaPool pool, ManaDue due) {
        return covers(pool, contextOf(gameData, playerId, pool, due), due.cost(), due);
    }

    private ManaSpendContext contextOf(GameData gameData, UUID playerId, ManaPool pool, ManaDue due) {
        return contextFor(gameData, playerId, pool, due.paidFor()).withPermissions(due.permissions());
    }

    private static boolean covers(ManaPool pool, ManaSpendContext context, ManaCost cost, ManaDue due) {
        if (!(due.paidFor() instanceof ManaPaidFor.Spell paidFor)) {
            return cost.canPay(pool, context, 0, due.additionalGeneric());
        }
        Card spell = paidFor.card();
        if (spell.isRequiresBasicLandMana()) {
            return cost.canPayBasicLandOnly(pool, context, 0, due.additionalGeneric());
        }
        if (spell.isRequiresCreatureMana()) {
            return cost.canPayCreatureOnly(pool, context, due.additionalGeneric());
        }
        int x = paidFor.xValue();
        return spell.getXColorRestrictions() != null && x > 0
                ? withX(cost).canPay(pool, context, x, spell.getXColorRestrictions(), due.additionalGeneric() - x)
                : cost.canPay(pool, context, 0, due.additionalGeneric());
    }

    private static ManaCost withX(ManaCost cost) {
        return new ManaCost("{X}" + cost.toManaCostString());
    }

    /** Activates the abilities of {@code plan} until its payment is covered or one of them asks a question. */
    private static void execute(ManaPaymentPlanner.Payment payment, ManaPaymentPlanner.Plan plan, ManaTapAction action) {
        GameData gameData = payment.gameData();
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(payment.playerId(), List.of());
        UUID initialDecision = activeDecision(gameData);
        for (ManaPaymentPlanner.ManaUse use : plan.uses()) {
            if (payment.isPaid()) {
                return;
            }
            int index = indexOfPermanent(battlefield, use.permanentId());
            if (index < 0 || use.taps() && battlefield.get(index).isTapped()) {
                continue;
            }
            action.tap(index, use.abilityIndex());
            choosePlannedColors(gameData, payment.playerId(), initialDecision, action, use.output());
            if (!Objects.equals(activeDecision(gameData), initialDecision)) {
                return;
            }
        }
    }

    /**
     * Answers the mana color choices a planned tap opened with the colors the plan counts on, one by one for mana in a
     * combination of colors, until {@code initialDecision} is asked again. Any other question is left open.
     */
    private static void choosePlannedColors(GameData gameData, UUID playerId, UUID initialDecision,
                                            ManaTapAction action, Map<ManaUnit, Integer> output) {
        Map<ManaColor, Integer> wanted = new EnumMap<>(ManaColor.class);
        output.forEach((unit, amount) -> wanted.merge(unit.color(), amount, Integer::sum));
        UUID decision = activeDecision(gameData);
        while (!Objects.equals(decision, initialDecision)) {
            PendingInteraction.ColorChoice choice =
                    gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            if (choice == null || !playerId.equals(choice.playerId()) || choice.keys().isEmpty()
                    || !(choice.context() instanceof ChoiceContext.ManaColorChoice)) {
                return;
            }
            String key = wanted.entrySet().stream()
                    .filter(mana -> mana.getValue() > 0 && choice.keys().contains(mana.getKey().name()))
                    .map(mana -> mana.getKey().name())
                    .findFirst().orElse(choice.keys().getFirst());
            wanted.computeIfPresent(ManaColor.valueOf(key), (color, amount) -> amount - 1);
            action.chooseManaColor(key);
            UUID next = activeDecision(gameData);
            if (Objects.equals(next, decision)) {
                return;
            }
            decision = next;
        }
    }

    private static int indexOfPermanent(List<Permanent> battlefield, UUID permanentId) {
        for (int i = 0; i < battlefield.size(); i++) {
            if (battlefield.get(i).getId().equals(permanentId)) {
                return i;
            }
        }
        return -1;
    }

    /** A {@code cost} without Phyrexian symbols, and the {@code life} its cast pays besides, that for symbols included. */
    public record SpareLifeCost(ManaCost cost, int life) {
    }

    /**
     * The costs {@code cost}, of a cast that pays {@code life} life besides, comes to with each number of its Phyrexian
     * symbols the AI is willing to pay with life, the fewest first: never its last life
     * ({@link AiCastPayment#phyrexianLifeSymbols}), which the engine lets it pay (CR 119.4).
     */
    public List<SpareLifeCost> withinSpareLife(GameData gameData, UUID playerId, ManaCost cost, int life) {
        if (!cost.hasPhyrexianMana()) {
            return List.of(new SpareLifeCost(cost, life));
        }
        int spare = gameQueryService.canPayLifeForCosts(gameData, playerId)
                ? Math.max(0, gameData.getLife(playerId) - 1 - life) : 0;
        return IntStream.rangeClosed(0, Math.min(cost.getPhyrexianManaCount(), spare / 2)).boxed()
                .flatMap(symbols -> cost.withPhyrexianSymbolsSettled(symbols).stream()
                        .map(settled -> new SpareLifeCost(settled, life + 2 * symbols))).toList();
    }

    /**
     * The X of at most {@code maxX}, the most its caster can pay for, worth announcing for {@code card} at
     * {@code targetId}: the mana value of the graveyard card it must equal, 0 when that is out of reach, a creature
     * target's toughness, else all of it.
     */
    int calculateSmartX(GameData gameData, Card card, UUID targetId, int maxX) {
        // For requiresManaValueEqualsX spells (e.g. Postmortem Lunge), X must match the
        // graveyard target's mana value — pick X = target's mana value if affordable.
        if (targetId != null) {
            for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
                if (effect instanceof ReturnCardFromGraveyardEffect rge && rge.requiresManaValueEqualsX()) {
                    Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
                    if (graveyardCard != null) {
                        int manaValue = gameData.manaValueOf(graveyardCard);
                        return manaValue >= 1 && manaValue <= maxX ? manaValue : 0;
                    }
                    break;
                }
            }
        }

        if (targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && gameQueryService.isCreature(gameData, target)) {
                int toughness = gameQueryService.getEffectiveToughness(gameData, target);
                return Math.min(toughness, maxX);
            }
        }

        return maxX;
    }

    /**
     * Adds the mana that a card would produce if it were an untapped permanent
     * on the battlefield. Used by the Hard AI to compare different land play options.
     * An any-color producer is offered as every color it could make; the pool carries the over-count that keeps one tap
     * worth one mana. Spend-restricted mana keeps its restriction, unless that depends on a choice made as the card enters.
     */
    public void addCardManaToPool(GameData gameData, Card card, VirtualManaPool pool) {
        addCardManaToPool(card, pool, gameData.supertypesOf(card).contains(CardSupertype.BASIC));
    }

    private void addCardManaToPool(Card card, VirtualManaPool pool, boolean basic) {
        potentialManaService.addHypotheticalManaAbilitiesToVirtualPool(card, pool,
                card.hasType(CardType.LAND) && basic);
    }

    /**
     * Returns the set of mana colors that a card can produce via tap or
     * activated mana abilities. Used for color coverage tiebreaking when
     * choosing which land to play.
     */
    public Set<ManaColor> getProducedColors(Card card) {
        return ManaPaymentPlanner.producedColors(card);
    }

    /**
     * The identity of the active decision, or {@code null} when none is active. A prompt a mana ability opens is a new
     * decision even when it is of the same kind as the one being paid for (a triggered mana ability's "may" asked while
     * a "pay {U}?" is open), and the outer one keeps its identity when it returns.
     */
    private static UUID activeDecision(GameData gameData) {
        return gameData.interaction.activeDecisionId();
    }
}
