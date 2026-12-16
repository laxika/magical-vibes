package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AlternativeCostPayment;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The payment of a spell cast during a resolution for an alternative cost (miracle, madness, a suspend cost, life equal
 * to its mana value, without paying its mana cost; "by paying {N} rather than its mana cost" is paid by
 * {@link FreeCastCostIncreaseSupport}). Its targets are chosen before its total cost is paid
 * (CR 601.2c, 601.2h), so the cast records what it pays ({@link #payAfterTargets(GameData, UUID, AlternativeCostPayment)})
 * once it checked it can, and the completion of its target choice pays it ({@link #pay}); an untargeted spell pays it
 * as it goes on the stack. A cast that isn't completed pays nothing ({@link #forget}).
 */
@Component
public class AlternativeCostPaymentSupport {

    /** What became of a recorded payment. */
    public enum Status {
        /** Paid, or nothing was recorded: the cast goes on. */
        PAID,
        /** The cast stopped to ask the death replacements its life payment needs; the replay completes it again. */
        ASKED,
        /** It could no longer be paid: the spell isn't cast. */
        UNPAYABLE
    }

    /**
     * The outcome of {@link #pay}, with the creatures it tapped for convoke, which the spell remembers
     * ({@link #markConvoked}).
     */
    public record Paid(Status status, List<Permanent> convokers) {
        static final Paid NOTHING = new Paid(Status.PAID, List.of());

        /** Records the creatures tapped to convoke {@code entry} on it, with their last known information. */
        public void markConvoked(StackEntry entry) {
            if (convokers.isEmpty()) {
                return;
            }
            entry.setConvokeCreatureIds(convokers.stream().map(Permanent::getId).toList());
            convokers.forEach(convoker -> entry.rememberLastKnownPermanentCard(convoker.getId(), convoker.getCard()));
        }
    }

    private final GameQueryService gameQueryService;
    private final LifeSupport lifeSupport;
    @Autowired
    @Lazy
    private DepartureService departureService;
    @Autowired
    @Lazy
    private SpellCastingService spellCastingService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    public AlternativeCostPaymentSupport(GameQueryService gameQueryService, LifeSupport lifeSupport) {
        this.gameQueryService = gameQueryService;
        this.lifeSupport = lifeSupport;
    }

    /** Records what the cast of {@code cardId} pays once its targets are chosen. */
    public void payAfterTargets(GameData gameData, UUID cardId, AlternativeCostPayment payment) {
        gameData.alternativeCostPaymentsAfterTargets.put(cardId, payment);
    }

    /** Drops the payment recorded for a cast of {@code cardId} that isn't completed: nothing was paid (CR 734.1). */
    public void forget(GameData gameData, UUID cardId) {
        gameData.alternativeCostPaymentsAfterTargets.remove(cardId);
    }

    /**
     * Pays what the cast of {@code card} recorded, if anything: its mana, then its life. A life payment the Lich's
     * Duel Mastery would replace with its sacrifice first asks that sacrifice's death replacements and stores
     * {@code replay} (CR 601.2h, CR 616.1), keeping the record for the replay to pay; with no {@code replay}, the
     * answers were already asked.
     */
    public Paid pay(GameData gameData, UUID casterId, Card card, GameData.DeathReplacementChoiceReplay replay) {
        AlternativeCostPayment payment = gameData.alternativeCostPaymentsAfterTargets.get(card.getId());
        if (payment == null) {
            return Paid.NOTHING;
        }
        if (replay != null && asksLifeCostFirst(gameData, casterId, payment.lifeCost(), replay)) {
            return new Paid(Status.ASKED, List.of());
        }
        gameData.alternativeCostPaymentsAfterTargets.remove(card.getId());
        List<Permanent> convokers = new ArrayList<>();
        if (!payMana(gameData, casterId, card, payment, convokers)) {
            return new Paid(Status.UNPAYABLE, List.of());
        }
        if (payment.lifeCost() > 0) {
            lifeSupport.applyLifePayment(gameData, casterId, payment.lifeCost(), payment.lifeSource());
        }
        return new Paid(Status.PAID, List.copyOf(convokers));
    }

    /**
     * CR 601.2h and CR 616.1: before a cast pays {@code lifeCost} life, asks the death replacement questions of the
     * Lich's Duel Mastery that payment would sacrifice instead (paying life is losing it, CR 119.4). When one is asked,
     * nothing is paid and {@code replay} is stored; it is completed again once every answer is in, and the life
     * payment's sacrifice consumes the answers.
     *
     * @return {@code true} when the cast stopped to ask
     */
    public boolean asksLifeCostFirst(GameData gameData, UUID casterId, int lifeCost,
                                     GameData.DeathReplacementChoiceReplay replay) {
        List<DepartureIntent> sacrifices = lifeCost > 0
                ? lifeSupport.successiveLifeLossSacrifices(gameData, casterId, 1) : List.of();
        if (sacrifices.isEmpty() || !departureService.askBeforePayment(gameData, DepartureBatch.of(sacrifices))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = replay;
        return true;
    }

    private boolean payMana(GameData gameData, UUID casterId, Card card, AlternativeCostPayment payment,
                            List<Permanent> convokers) {
        ManaPool pool = gameData.playerManaPools.get(casterId);
        return switch (payment.kind()) {
            case POOL -> {
                ManaCost cost = new ManaCost(payment.manaCost());
                ManaSpendContext context = spellContext(gameData, casterId, pool, card, payment);
                if (!cost.canPay(pool, context, payment.xValue())) {
                    yield false;
                }
                cost.pay(pool, context, payment.xValue());
                yield true;
            }
            case POOL_WITH_GENERIC -> {
                ManaCost cost = new ManaCost(payment.manaCost());
                ManaSpendContext context = spellContext(gameData, casterId, pool, card, payment);
                if (!cost.canPay(pool, context, payment.xValue(), payment.genericCost())) {
                    yield false;
                }
                cost.pay(pool, context, payment.xValue(), payment.genericCost());
                yield true;
            }
            case CONVOKE -> payWithConvoke(gameData, casterId, pool,
                    spellContext(gameData, casterId, pool, card, payment), payment, convokers);
            case SPELL_COST -> {
                Card paymentCard = card.createRuntimeCopy();
                paymentCard.setManaCost(payment.manaCost());
                try {
                    if (payment.zone() == Zone.HAND) {
                        spellCastingService.paySpellManaCost(gameData, casterId, paymentCard, payment.xValue(),
                                List.of());
                    } else {
                        spellCastingService.paySpellManaCostFromNonHandZone(gameData, casterId, paymentCard,
                                payment.xValue(), payment.zone());
                    }
                    yield true;
                } catch (IllegalArgumentException | IllegalStateException unpayable) {
                    yield false;
                }
            }
        };
    }

    /**
     * Taps the creatures chosen to convoke the spell and pays the rest from the pool (CR 702.51a). Their tap triggers
     * wait until the spell is on the stack, as with any convoke payment.
     */
    private boolean payWithConvoke(GameData gameData, UUID casterId, ManaPool pool, ManaSpendContext context,
                                   AlternativeCostPayment payment, List<Permanent> convokers) {
        for (UUID creatureId : payment.convokeCreatureIds()) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
            if (creature == null || !casterId.equals(gameQueryService.findPermanentController(gameData, creatureId))
                    || creature.isTapped()) {
                return false;
            }
            convokers.add(creature);
        }
        int stackBeforeTriggers = gameData.stack.size();
        gameData.beginPermanentTapTriggerBatch();
        try {
            for (Permanent convoker : convokers) {
                convoker.tap();
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(convoker, null, true));
            }
        } finally {
            gameData.endPermanentTapTriggerBatch();
        }
        if (gameData.stack.size() > stackBeforeTriggers) {
            List<StackEntry> deferred = new ArrayList<>(
                    gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()));
            gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()).clear();
            gameData.pendingManaAbilityTriggers.addAll(deferred);
        }
        new ManaCost(payment.manaCost()).payWithConvoke(pool, context, payment.genericCost(),
                payment.convokeContributions());
        return true;
    }

    /**
     * {@code casterId}'s payment from {@code pool} for casting {@code card} as {@code payment} says: with its X, from
     * its zone (exile for a madness cast, CR 702.35a).
     */
    private ManaSpendContext spellContext(GameData gameData, UUID casterId, ManaPool pool, Card card,
                                          AlternativeCostPayment payment) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, casterId, pool,
                ManaPaidFor.Spell.of(card, false, payment.xValue())
                        .withCast(ManaSpendRules.castFacts(gameData, casterId, payment.zone())));
    }
}
