package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingPreventionRider;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.OptionalPreventionRiderEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Does what prevention effects do besides preventing damage, once for the damage each prevented at once (CR 615.5). */
@Component
@RequiredArgsConstructor
public class PreventionRiders {

    private final EffectHandlerRegistry effectHandlerRegistry;
    private final ConditionEvaluationService conditionEvaluationService;

    /**
     * Records what a prevention effect does for the damage it just prevented. The damage of one damage event or combat
     * damage step is prevented at once and the rest of the effect happens after it, for the total (CR 615.5), so it is
     * added to what the same effect prevented for the event's other recipients and sources and done as the event ends;
     * for damage outside of one it is done now.
     */
    public void prevented(GameData gameData, PendingPreventionRider rider, boolean combatDamage) {
        if (rider.prevented() <= 0) {
            return;
        }
        if (!isDamageEventOpen(gameData, combatDamage)) {
            apply(gameData, rider, false);
            return;
        }
        List<PendingPreventionRider> pending = gameData.pendingPreventionRiders;
        for (int i = 0; i < pending.size(); i++) {
            if (pending.get(i).isSameRider(rider)) {
                pending.set(i, pending.get(i).withPrevented(
                        SaturatingMath.add(pending.get(i).prevented(), rider.prevented())));
                return;
            }
        }
        pending.add(rider);
    }

    /** Whether the damage being dealt belongs to a combat damage step or to a resolution's damage event. */
    static boolean isDamageEventOpen(GameData gameData, boolean combatDamage) {
        return combatDamage || gameData.openDamageEvent != null || gameData.effectResolutionDepth > 0;
    }

    /**
     * Does what the damage event's prevention effects do for the damage they prevented, and what the preventions of the
     * damage that deals do in turn, until nothing is left or a player is asked something.
     *
     * @param withDamageCounters whether the caller puts the counters the event's damage results in after this
     * @param betweenEffects     run before another effect does what it does: each effect's own damage is dealt separately
     */
    public void applyPending(GameData gameData, boolean withDamageCounters, Runnable betweenEffects) {
        Object previous = null;
        while (!gameData.pendingPreventionRiders.isEmpty() && !gameData.interaction.isAwaitingInput()) {
            PendingPreventionRider pending = gameData.pendingPreventionRiders.removeFirst();
            if (previous != null && !previous.equals(pending.effect())) {
                betweenEffects.run();
            }
            previous = pending.effect();
            apply(gameData, pending, withDamageCounters);
        }
    }

    /** Does {@code pending}, which its controller chose to do. */
    public void applyAccepted(GameData gameData, PendingPreventionRider pending) {
        apply(gameData, pending.withRider(pending.rider().accepted()), false);
    }

    private void apply(GameData gameData, PendingPreventionRider pending, boolean withDamageCounters) {
        PreventionRider rider = pending.rider();
        if (rider.timing() == PreventionRider.Timing.NEXT_END_STEP) {
            gameData.damagePreventedForLater.merge((UUID) pending.effect(), pending.prevented(), SaturatingMath::add);
            return;
        }
        if (rider.optional()) {
            gameData.pendingMayAbilities.add(new PendingMayAbility(rider.card(), pending.controllerId(),
                    List.of(new OptionalPreventionRiderEffect(pending)),
                    GameText.builder().text("Use the effect of ").ref(GameText.ObjectRef.visible(rider.card()))
                            .text(" for the " + pending.prevented() + " damage it prevented?").build(),
                    rider.targetId()));
            return;
        }
        // The effect's own object does it: the spell itself, or the permanent the ability is of.
        StackEntryType type = pending.sourcePermanentId() != null ? StackEntryType.ACTIVATED_ABILITY
                : rider.card().hasType(CardType.SORCERY) ? StackEntryType.SORCERY_SPELL : StackEntryType.INSTANT_SPELL;
        StackEntry entry = StackEntry.carrier(type, rider.card(), pending.controllerId(), rider.card().getName(),
                rider.effects(), rider.targetId(), pending.sourcePermanentId());
        entry.setEventValue(pending.prevented());
        entry.setResolvedSpellStay(rider.spellStay());
        entry.setTriggeringPermanentId(pending.triggeringPermanentId());
        entry.setTriggeringPlayerId(pending.triggeringPlayerId());
        // A player the effect's damage or life loss takes to 0 life loses with everyone else the damage event does.
        boolean deferred = gameData.deferPlayerLossCheck;
        gameData.deferPlayerLossCheck = true;
        try {
            for (int i = 0; i < rider.effects().size(); i++) {
                CardEffect effect = rider.effects().get(i);
                while (effect instanceof ConditionalEffect conditional) {
                    effect = conditionEvaluationService.isMet(gameData, conditional.condition(),
                            ConditionContext.forStackEntry(entry), entry.getEventValue()) ? conditional.wrapped() : null;
                }
                if (effect == null) {
                    continue;
                }
                if (withDamageCounters && putsCountersOnTriggering(effect)) {
                    gameData.pendingDamageCounters.add(new ChoiceContext.PlannedCounters(pending.triggeringPermanentId(),
                            ((PutCountersEffect) effect).counterType(), pending.prevented(), pending.controllerId()));
                    continue;
                }
                effectHandlerRegistry.getHandler(effect).resolve(gameData, entry, effect);
                if (gameData.interaction.isAwaitingInput() && i + 1 < rider.effects().size()) {
                    gameData.pendingPreventionRiders.addFirst(pending.withRider(
                            rider.doing(rider.effects().subList(i + 1, rider.effects().size()))));
                    return;
                }
            }
        } finally {
            gameData.deferPlayerLossCheck = deferred;
        }
    }

    /** Counters for each damage prevented, put at once with the ones the event's damage results in. */
    private static boolean putsCountersOnTriggering(CardEffect effect) {
        return effect instanceof PutCountersEffect counters
                && counters.subject() instanceof PermanentSubject.Triggering;
    }
}
