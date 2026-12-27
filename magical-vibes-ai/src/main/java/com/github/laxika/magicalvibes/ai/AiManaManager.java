package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.ability.ActivationMana;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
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
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.function.Predicate;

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

    /**
     * Returns true if an activated ability is a free tap-based mana ability:
     * requires tap, has no mana cost, and produces mana.
     */
    public static boolean isFreeTapManaAbility(ActivatedAbility ability) {
        return PotentialManaService.isFreeTapManaAbility(ability);
    }

    /**
     * Returns true if {@code ability} is a mana ability the AI could tap {@code permanent} for right
     * now — the shared gate behind both the virtual pool and every payment path, so planned mana is
     * always mana the engine will actually let us produce.
     */
    public boolean canTapForManaNow(ActivatedAbility ability, int abilityIndex, Permanent permanent,
                                    GameData gameData, UUID playerId) {
        return potentialManaService.canTapForManaNow(ability, abilityIndex, permanent, gameData, playerId);
    }

    /**
     * The permanent's abilities in the order the engine indexes them, so an {@code abilityIndex}
     * the AI plans with is the one {@code activateAbility} resolves.
     */
    public List<ActivatedAbility> activatedAbilitiesFor(GameData gameData, Permanent permanent) {
        return potentialManaService.activatedAbilitiesFor(gameData, permanent, permanent.getCard());
    }

    /** The mana {@code playerId} takes to activate an ability ({@link PotentialManaService#activationMana}). */
    Optional<ActivationMana> activationMana(GameData gameData, UUID playerId, Permanent source, int abilityIndex,
                                            UUID targetId, List<UUID> targetIds) {
        return potentialManaService.activationMana(gameData, playerId, source, abilityIndex, targetId, targetIds);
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

    PaymentResult pay(ManaPaymentPlanner.Payment payment, ManaTapAction action) {
        ManaPaymentPlanner.Plan plan = planner.cheapest(payment);
        if (plan == null) {
            return PaymentResult.UNPAID;
        }
        UUID decision = activeDecision(payment.gameData());
        execute(payment, plan, action);
        return !Objects.equals(activeDecision(payment.gameData()), decision) ? PaymentResult.ASKED
                : payment.paid().test(payment.gameData().playerManaPools.get(payment.playerId())) ? PaymentResult.PAID
                : PaymentResult.UNPAID;
    }

    private ManaPaymentPlanner.Payment paymentOf(GameData gameData, UUID playerId, ManaBill bill) {
        ManaSpendContext context = contextFor(gameData, playerId, bill.paidFor());
        ManaCost cost = bill.cost();
        int x = bill.x();
        Predicate<ManaPool> paid = bill.xColor() == null ? held -> cost.canPay(held, context, x, 0)
                : held -> cost.canPay(held, context, x, Set.of(bill.xColor()), 0);
        return ManaPaymentPlanner.Payment.of(gameData, playerId, paid, bill.worth())
                .sparing(bill.excluded(), bill.kept())
                .besides(new ManaPaymentPlanner.OtherCosts(null, List.of(), null, bill.life()));
    }

    /**
     * Taps {@code playerId}'s mana sources, none of them among {@code excludedPermanentIds}, when they can give their
     * pool the mana {@code due} takes; none is tapped when they can't.
     *
     * @return whether they can
     */
    boolean tapSourcesPaying(GameData gameData, UUID playerId, ManaDue due, ManaTapAction action,
                             Set<UUID> excludedPermanentIds) {
        ManaPaymentPlanner.Payment payment = paymentOf(gameData, playerId, due, 0, excludedPermanentIds);
        ManaPaymentPlanner.Plan plan = planner.cheapest(payment);
        if (plan == null) {
            return false;
        }
        execute(payment, plan, action);
        return true;
    }

    /**
     * Whether a mana ability of {@code permanent} sacrifices it (Treasure, Lotus Petal): it can't both give that mana
     * and be given up for another cost of the same cast, as mana abilities are activated before costs are paid
     * (CR 601.2g, 601.2h).
     */
    public boolean sacrificesItselfForMana(GameData gameData, Permanent permanent) {
        return potentialManaService.activatedAbilitiesFor(gameData, permanent, permanent.getCard()).stream()
                .anyMatch(ability -> AbilityActivationService.isManaAbility(ability)
                        && ability.getEffects().stream().anyMatch(SacrificeSelfCost.class::isInstance));
    }

    /**
     * What {@code playerId}'s cast of {@code spell} takes when it pays {@code cost} with X {@code xValue} and
     * {@code additionalGeneric} more generic mana, spent as their permissions let them.
     */
    public ManaDue dueFor(GameData gameData, UUID playerId, Card spell, ManaCost cost, int xValue,
                          int additionalGeneric) {
        ManaPaidFor.Spell paidFor = new ManaPaidFor.Spell(spell);
        return ManaDue.of(cost, xValue, additionalGeneric, List.of(), paidFor,
                contextFor(gameData, playerId, paidFor).permissions());
    }

    /**
     * Whether {@code playerId}'s pool and mana sources, none of them among {@code excludedPermanentIds}, give the mana
     * {@code due} takes.
     */
    public boolean canPay(GameData gameData, UUID playerId, ManaDue due, Set<UUID> excludedPermanentIds) {
        return planner.canPay(paymentOf(gameData, playerId, due, 0, excludedPermanentIds));
    }

    /** The payment of {@code due} and {@code moreGeneric} generic mana besides from {@code playerId}'s pool. */
    private ManaPaymentPlanner.Payment paymentOf(GameData gameData, UUID playerId, ManaDue due, int moreGeneric,
                                                 Set<UUID> excludedPermanentIds) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaCost cost = new ManaCost(due.manaCost());
        ManaSpendContext context = contextFor(gameData, playerId, pool, due.paidFor())
                .withPermissions(due.permissions());
        Card spell = due.paidFor().card();
        ManaPaymentPlanner.Sources sources = spell.isRequiresBasicLandMana() ? ManaPaymentPlanner.Sources.BASIC_LANDS
                : spell.isRequiresCreatureMana() ? ManaPaymentPlanner.Sources.CREATURES
                : ManaPaymentPlanner.Sources.ANY;
        ManaDue owed = moreGeneric == 0 ? due : new ManaDue(due.manaCost(), due.additionalGeneric() + moreGeneric,
                due.paidFor(), due.permissions());
        return ManaPaymentPlanner.Payment.of(gameData, playerId, held -> covers(held, context, cost, owed),
                        PaymentWorth.ofSpell(gameData.manaValueOf(spell) + due.paidFor().xValue()))
                .sparing(excludedPermanentIds, Set.of())
                .ofSpell(sources);
    }

    /**
     * Taps mana sources for {@code due} and {@code moreGeneric} generic mana besides, none of them among
     * {@code excludedPermanentIds}, for a cast that is made whatever they give: when no plan pays it, as with mana that
     * only some spells may be paid with ({@link ManaPaymentPlanner} counts none of that), every source until it is paid.
     */
    void tapSourcesFor(GameData gameData, UUID playerId, ManaDue due, int moreGeneric, ManaTapAction action,
                       Set<UUID> excludedPermanentIds) {
        ManaPaymentPlanner.Payment payment = paymentOf(gameData, playerId, due, moreGeneric, excludedPermanentIds);
        ManaPaymentPlanner.Plan plan = planner.cheapest(payment);
        if (plan != null) {
            execute(payment, plan, action);
        } else {
            tapEverything(payment, new ManaCost(due.manaCost()), action);
        }
    }

    /** Whether {@code pool} pays {@code due}, with only the mana that may be spent on its spell. */
    boolean covers(GameData gameData, UUID playerId, ManaPool pool, ManaDue due) {
        return covers(pool, contextFor(gameData, playerId, pool, due.paidFor()).withPermissions(due.permissions()),
                new ManaCost(due.manaCost()), due);
    }

    private static boolean covers(ManaPool pool, ManaSpendContext context, ManaCost cost, ManaDue due) {
        Card spell = due.paidFor().card();
        if (spell.isRequiresBasicLandMana()) {
            return cost.canPayBasicLandOnly(pool, context, 0, due.additionalGeneric());
        }
        if (spell.isRequiresCreatureMana()) {
            return cost.canPayCreatureOnly(pool, context, due.additionalGeneric());
        }
        int x = due.paidFor().xValue();
        return spell.getXColorRestrictions() != null && x > 0
                ? withX(cost).canPay(pool, context, x, spell.getXColorRestrictions(), due.additionalGeneric() - x)
                : cost.canPay(pool, context, 0, due.additionalGeneric());
    }

    private static ManaCost withX(ManaCost cost) {
        return new ManaCost("{X}" + cost.toManaCostString());
    }

    /** Taps every source {@code payment} may use until it is paid, those giving a color {@code cost} still needs first. */
    private void tapEverything(ManaPaymentPlanner.Payment payment, ManaCost cost, ManaTapAction action) {
        GameData gameData = payment.gameData();
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(payment.playerId(), List.of());
        UUID initialDecision = activeDecision(gameData);
        Set<UUID> visited = new HashSet<>(payment.excluded());
        while (Objects.equals(activeDecision(gameData), initialDecision)) {
            ManaPool pool = gameData.playerManaPools.get(payment.playerId());
            if (payment.paid().test(pool)) {
                return;
            }
            int index = pickBestTapIndex(payment, battlefield, cost, pool, visited);
            if (index < 0) {
                return;
            }
            Permanent source = battlefield.get(index);
            visited.add(source.getId());
            action.tap(index, chooseBestManaAbilityIndex(source.getCard(), cost, pool, source, gameData,
                    payment.playerId()));
        }
    }

    /** Activates the abilities of {@code plan} until its payment is covered or one of them asks a question. */
    private static void execute(ManaPaymentPlanner.Payment payment, ManaPaymentPlanner.Plan plan, ManaTapAction action) {
        GameData gameData = payment.gameData();
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(payment.playerId(), List.of());
        UUID initialDecision = activeDecision(gameData);
        for (ManaPaymentPlanner.ManaUse use : plan.uses()) {
            if (payment.paid().test(gameData.playerManaPools.get(payment.playerId()))) {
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
                                            ManaTapAction action, Map<ManaColor, Integer> output) {
        Map<ManaColor, Integer> wanted = new HashMap<>(output);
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

    /**
     * Picks the battlefield index of the best untapped mana source to tap next,
     * prioritizing sources that produce a color still unmet by the current cost.
     * Permanents in {@code visited} are skipped (already picked in a previous iteration)
     * so the loop never retargets the same source twice in one tapping pass.
     * Returns -1 if no usable candidate remains.
     */
    private int pickBestTapIndex(ManaPaymentPlanner.Payment payment, List<Permanent> battlefield,
                                 ManaCost cost, ManaPool currentPool, Set<UUID> visited) {
        GameData gameData = payment.gameData();
        UUID aiPlayerId = payment.playerId();
        int bestIndex = -1;
        int bestScore = Integer.MIN_VALUE;

        for (int i = 0; i < battlefield.size(); i++) {
            Permanent perm = battlefield.get(i);
            if (visited.contains(perm.getId())) {
                continue;
            }
            if (perm.isTapped()) {
                continue;
            }
            if (!planner.isOf(payment, perm)) {
                continue;
            }
            if (gameQueryService.isSummoningSickForTapCost(gameData, perm, aiPlayerId)) {
                continue;
            }
            if (!gameQueryService.canActivateManaAbility(gameData, perm)) {
                continue;
            }

            Card card = perm.getCard();
            if (chooseBestManaAbilityIndex(card, cost, currentPool, perm, gameData, aiPlayerId) == null) {
                continue;
            }

            int score = scoreTapCandidate(gameData, perm, cost, currentPool);
            if (score > bestScore) {
                bestScore = score;
                bestIndex = i;
            }
        }
        return bestIndex;
    }

    /**
     * Scores a tap candidate based on how well its produced colors match the unmet
     * colored requirements of the cost. Higher scores tap earlier. Priorities:
     * <ol>
     *     <li>Candidates that can produce an unmet colored requirement rank highest.
     *         Among those, more specialized sources (fewer possible colors) win so
     *         versatile dual/pain lands are saved for later demand.</li>
     *     <li>When all colored needs are met, any source is fine for generic cost;
     *         we still prefer specialized ones to preserve flexibility.</li>
     *     <li>Candidates that cannot help an unmet color are last-resort.</li>
     * </ol>
     * Sources with side-effects (e.g. pain land damage) get a small penalty.
     */
    private int scoreTapCandidate(GameData gameData, Permanent permanent, ManaCost cost, ManaPool currentPool) {
        Card card = permanent.getCard();
        Set<ManaColor> produced = planner.colorsOf(gameData, permanent);
        Map<ManaColor, Integer> coloredCosts = cost.getColoredCosts();

        boolean helpsUnmet = false;
        boolean anyUnmet = false;
        for (Map.Entry<ManaColor, Integer> entry : coloredCosts.entrySet()) {
            int unmet = entry.getValue() - currentPool.get(entry.getKey());
            if (unmet > 0) {
                anyUnmet = true;
                if (produced.contains(entry.getKey())) {
                    helpsUnmet = true;
                }
            }
        }

        int versatilityPenalty = Math.max(0, produced.size() - 1) * 5;
        int score;
        if (anyUnmet && helpsUnmet) {
            score = 100 - versatilityPenalty;
        } else if (anyUnmet) {
            // Unmet colored demand exists but this source can't help — save for generic/later.
            score = 10 - versatilityPenalty / 5;
        } else {
            // All colored demand met — any source works for generic. Prefer specialized.
            score = 50 - versatilityPenalty;
        }

        if (hasManaAbilityWithDamageCost(card)) {
            score -= 2;
        }
        return score;
    }

    /**
     * Returns true if any free-tap mana ability on this card has a
     * controller-damage side effect (pain lands).
     */
    private static boolean hasManaAbilityWithDamageCost(Card card) {
        for (ActivatedAbility ability : card.getActivatedAbilities(Zone.BATTLEFIELD)) {
            if (!isFreeTapManaAbility(ability)) {
                continue;
            }
            for (CardEffect effect : ability.getEffects()) {
                if (effect instanceof DamageDealingEffect damage && damage.damagesController()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The costs {@code cost} comes to with as much of its Phyrexian mana paid with life as the AI is willing to: never
     * its last life ({@link AiCastPayment#phyrexianLifeSymbols}), which the engine lets it pay (CR 119.4).
     */
    public List<ManaCost> withinSpareLife(GameData gameData, UUID playerId, ManaCost cost) {
        if (!cost.hasPhyrexianMana()) {
            return List.of(cost);
        }
        return cost.withPhyrexianLifeAtMost(gameQueryService.canPayLifeForCosts(gameData, playerId)
                ? gameData.getLife(playerId) - 1 : 0);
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
     * Spend-restricted producers add nothing, matching {@code PotentialManaService}: a land is
     * not worth playing for mana a generic cost could never spend.
     *
     * <p>Pass a {@link VirtualManaPool}: an any-color producer is offered as every color it could
     * make, and only that pool carries the over-count that keeps one tap worth one mana.
     */
    public void addCardManaToPool(GameData gameData, Card card, ManaPool pool) {
        addCardManaToPool(card, pool, gameData.supertypesOf(card).contains(CardSupertype.BASIC));
    }

    private void addCardManaToPool(Card card, ManaPool pool, boolean basic) {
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
     * Chooses the best activated mana ability index for a permanent, prioritizing
     * colors needed for the spell's colored costs. Returns null if no usable free-tap
     * mana ability exists (including when charge counter costs cannot be paid).
     */
    private Integer chooseBestManaAbilityIndex(Card card, ManaCost cost, ManaPool currentPool, Permanent permanent,
                                                GameData gameData, UUID playerId) {
        List<ActivatedAbility> abilities = potentialManaService.activatedAbilitiesFor(gameData, permanent, card);
        Integer bestIndex = null;
        int bestScore = -1;

        for (int j = 0; j < abilities.size(); j++) {
            ActivatedAbility ability = abilities.get(j);
            if (!potentialManaService.canTapForManaNow(ability, j, permanent, gameData, playerId)) {
                continue;
            }

            int score = scoreManaAbility(ability, cost, currentPool);
            if (score > bestScore) {
                bestScore = score;
                bestIndex = j;
            }
        }
        return bestIndex;
    }

    /**
     * Scores a mana ability based on how useful its produced color is for the current spell.
     * Higher score = more useful. Prioritizes colors needed for colored costs,
     * prefers abilities without side effects (e.g. pain land damage).
     */
    private static int scoreManaAbility(ActivatedAbility ability, ManaCost cost, ManaPool currentPool) {
        boolean hasSideEffects = ability.getEffects().stream()
                .anyMatch(e -> e instanceof DealDamageEffect dmg && dmg.players() instanceof PlayerSubject.You);
        Map<ManaColor, Integer> coloredCosts = cost.getColoredCosts();

        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof ManaProducingEffect mp) {
                ManaColor color = mp.estimatedManaColor();
                if (color != null) {
                    int needed = coloredCosts.getOrDefault(color, 0);
                    int have = currentPool.get(color);
                    if (needed > have) {
                        // This color is needed for a colored cost we can't yet pay
                        return hasSideEffects ? 15 : 20;
                    }
                    // Can contribute to generic costs
                    return hasSideEffects ? 1 : 5;
                }
                if (mp.estimatedMutuallyExclusiveManaColors().stream().anyMatch(listed ->
                        coloredCosts.getOrDefault(listed, 0) > currentPool.get(listed))) {
                    return hasSideEffects ? 15 : 20;
                }
                if (mp.estimatedCountsAllColors() || !mp.estimatedMutuallyExclusiveManaColors().isEmpty()) {
                    return hasSideEffects ? 1 : 5;
                }
            }
        }
        return 0;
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
