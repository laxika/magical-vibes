package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.service.ability.ActivationMana;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * How an AI pays the mana of what is no spell it casts: its activated abilities, and what a question asks for as a spell
 * or ability resolves. As with a spell ({@link AiCastPayment}), what decides that it can pay is the plan it then pays by.
 * The live AI and the MCTS simulator share it and differ only in how a mana source is tapped.
 */
public final class AiCostPayment {

    private final AiManaManager manaManager;
    private final GameQueryService gameQueryService;

    public AiCostPayment(AiManaManager manaManager, GameQueryService gameQueryService) {
        this.manaManager = manaManager;
        this.gameQueryService = gameQueryService;
    }

    /**
     * An activation its player can pay for.
     *
     * @param tappedForMana the creatures tapped rather than pay mana of its cost ({@link TapCreaturesForManaCost}),
     *                      {@code null} for an ability with no such cost
     * @param minimumX      the least X the ability may be activated with ("X can't be 0"), the one {@code payment} pays for
     */
    public record AbilityPlan(Permanent source, int abilityIndex, UUID targetId, List<UUID> tappedForMana,
                              int minimumX, ManaPaymentPlanner.Payment payment) {

        /**
         * What the activation announces as its X: {@code mode}, the encoded mode of a "choose one" ability, or without
         * one the X this plan pays for; {@code null} when neither has to be announced.
         */
        public Integer announcedX(Integer mode) {
            return mode != null || minimumX == 0 ? mode : Integer.valueOf(minimumX);
        }
    }

    /**
     * How {@code playerId} pays to activate {@code ability}, that at {@code abilityIndex} of {@code source}, at
     * {@code targetId}; {@code null} when they can't activate it, whatever the reason. The source gives no mana when it
     * is tapped for the ability, and neither it nor the target is given up for mana: the mana abilities are activated
     * before the ability is. Phyrexian mana is paid with life only where no mana source pays it, and never with the last.
     */
    public AbilityPlan planAbility(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability,
                                   int abilityIndex, UUID targetId) {
        if (ability.getEffects().stream().noneMatch(TapCreaturesForManaCost.class::isInstance)) {
            return planWith(gameData, playerId, source, ability, abilityIndex, targetId, null);
        }
        List<UUID> creatures = creaturesByMana(gameData, playerId, source, ability);
        for (int count = 0; count <= creatures.size(); count++) {
            AbilityPlan plan = planWith(gameData, playerId, source, ability, abilityIndex, targetId,
                    List.copyOf(creatures.subList(0, count)));
            if (plan != null) {
                return plan;
            }
        }
        return null;
    }

    private AbilityPlan planWith(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability,
                                 int abilityIndex, UUID targetId, List<UUID> tappedForMana) {
        Optional<ActivationMana> judged = manaManager.activationMana(gameData, playerId, source, abilityIndex, targetId,
                tappedForMana);
        if (judged.isEmpty()) {
            return null;
        }
        ActivationMana mana = judged.get();
        Set<UUID> excluded = new HashSet<>(tappedForMana == null ? List.of() : tappedForMana);
        if (ability.isRequiresTap()) {
            excluded.add(source.getId());
        }
        Set<UUID> kept = new HashSet<>();
        kept.add(source.getId());
        if (targetId != null) {
            kept.add(targetId);
        }
        List<CostEffect> costs = new ArrayList<>();
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof CostEffect cost && !(cost instanceof TapCreaturesForManaCost)) {
                costs.add(cost);
            }
        }
        for (int symbols = 0; symbols <= mana.mostLifeSymbols(); symbols++) {
            if (symbols > 0 && 2 * symbols >= gameData.getLife(playerId)) {
                return null;
            }
            for (int taps = 0; taps <= mana.mostTaps(); taps++) {
                int lifeSymbols = symbols;
                int waterbendTaps = taps;
                ManaPaymentPlanner.Claim tapped = taps == 0 ? null
                        : new ManaPaymentPlanner.Claim(taps, mana.tappable(), true, 0);
                ManaPaymentPlanner.Payment payment = ManaPaymentPlanner.Payment.of(gameData, playerId,
                                pool -> {
                                    ActivationMana due = mana.withManaOf(pool);
                                    return new ManaPaymentPlanner.Judge(
                                            held -> due.isPaidBy(held, lifeSymbols, waterbendTaps), due::spends);
                                }, PaymentWorth.ABILITY)
                        .sparing(excluded, kept)
                        .besides(new ManaPaymentPlanner.OtherCosts(source, costs, tapped, 2 * symbols));
                if (manaManager.canPay(payment)) {
                    return new AbilityPlan(source, abilityIndex, targetId, tappedForMana, ability.getMinimumXValue(),
                            payment);
                }
            }
        }
        return null;
    }

    /**
     * Activates the mana abilities {@code plan} is paid with. {@link PaymentResult#PAID} only when the activation is
     * still legal then, as what a mana ability does besides may take away what it needs.
     */
    public PaymentResult pay(AbilityPlan plan, AiManaManager.ManaTapAction tap) {
        ManaPaymentPlanner.Payment payment = plan.payment();
        GameData gameData = payment.gameData();
        UUID playerId = payment.playerId();
        if (payment.isPaid()) {
            return PaymentResult.PAID;
        }
        PaymentResult result = manaManager.pay(payment, tap);
        boolean paid = result == PaymentResult.PAID && manaManager.activationMana(gameData, playerId, plan.source(),
                        plan.abilityIndex(), plan.targetId(), plan.tappedForMana())
                .filter(mana -> mana.isPaidBy(gameData.playerManaPools.get(playerId), mana.mostLifeSymbols(),
                        mana.mostTaps())).isPresent();
        return result == PaymentResult.PAID && !paid ? PaymentResult.UNPAID : result;
    }

    /**
     * The creatures {@code playerId} may tap rather than pay mana of {@code ability}'s cost, those giving the least mana
     * first and of those the weakest, as one tapped for the cost gives no mana.
     */
    private List<UUID> creaturesByMana(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability) {
        Map<UUID, Integer> manaWithout = new HashMap<>();
        List<Permanent> creatures = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (!permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                    && !(ability.isRequiresTap() && permanent.getId().equals(source.getId()))
                    && gameQueryService.isCreature(gameData, permanent)) {
                creatures.add(permanent);
                manaWithout.put(permanent.getId(), manaManager.buildVirtualManaPoolWithout(gameData, playerId,
                        Set.of(permanent.getId())).getMostMana());
            }
        }
        creatures.sort(Comparator.comparingInt((Permanent creature) -> -manaWithout.get(creature.getId()))
                .thenComparingInt(creature -> gameQueryService.getEffectivePower(gameData, creature)));
        return creatures.stream().map(Permanent::getId).toList();
    }

    /** The bills of paying {@code manaCost}, a cost with no {X}, any number of times. */
    public static IntFunction<ManaBill> repeated(String manaCost, ManaPaidFor paidFor, PaymentWorth worth) {
        return times -> new ManaBill(new ManaCost(manaCost.repeat(times)), paidFor, worth);
    }

    /**
     * Pays the bill of the largest number from 1 to {@code most} that {@code playerId} can pay;
     * {@link PaymentResult#UNPAID} when there is none.
     */
    public PaymentResult payMost(GameData gameData, UUID playerId, int most, IntFunction<ManaBill> bill,
                                 AiManaManager.ManaTapAction tap) {
        int number = manaManager.mostPayable(gameData, playerId, most, bill);
        return number == 0 ? PaymentResult.UNPAID : manaManager.pay(gameData, playerId, bill.apply(number), tap);
    }

    /**
     * The mana {@code choice} charges for each permanent chosen ("for each creature chosen this way, pay {2}"), which
     * its player must have in their pool as they answer; {@code null} for a choice that charges none.
     */
    public static String manaForEach(PendingInteraction.MultiPermanentChoice choice) {
        return switch (choice.context()) {
            case MultiPermanentChoiceContext.PayManaPerCreatureUntap untap -> untap.manaCost();
            case MultiPermanentChoiceContext.ChoosePermanents choose when choose.effect().paidFor() != null
                    && choose.effect().paidFor().ransom() instanceof PayManaCost mana -> mana.manaCost();
            case null, default -> null;
        };
    }

    /** What the player asked {@code choice} pays when they accept it, {@code null} when it charges no mana. */
    public ManaBill billOf(GameData gameData, PendingInteraction.MayAbilityChoice choice) {
        if (choice.manaCost() == null || choice.manaCost().isEmpty()) {
            return null;
        }
        return gameData.pendingMayAbilities.isEmpty()
                ? new ManaBill(new ManaCost(choice.manaCost()), new ManaPaidFor.ResolutionCost(), PaymentWorth.ABILITY)
                : billOf(gameData, choice.playerId(), gameData.pendingMayAbilities.getFirst(), choice.manaCost());
    }

    /** What {@code playerId} pays when they accept {@code question}, charged {@code manaCost}. */
    public ManaBill billOf(GameData gameData, UUID playerId, PendingMayAbility question, String manaCost) {
        ManaBill bill = new ManaBill(new ManaCost(manaCost),
                MayAbilityHandlerService.paidFor(gameData, playerId, question),
                PaymentWorth.ofQuestion(gameData, gameQueryService, playerId, question));
        Set<UUID> kept = new HashSet<>();
        for (UUID id : new UUID[]{question.sourcePermanentId(), question.targetCardId()}) {
            if (id != null) {
                kept.add(id);
            }
        }
        return bill.besidesLife(question.lifeCost() + question.additionalLifeCost()).keeping(kept);
    }
}
