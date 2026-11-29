package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.RemoveAllCountersThenDestroyReferencedPermanentAndDamageControllerEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ContinuesAfterDeparture;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves the combined Bomb Squad-style fuse detonation effect: removes the counters, destroys the creature as the
 * resolving step ({@link StepDepartureSupport#destroyThenContinue}), so its CR 616.1 questions are asked before it
 * leaves, and then has it deal the damage to its controller. The creature deals the damage whether or not it was
 * destroyed, and even when it already left the battlefield, as it last existed there (the card's rulings; CR 608.2h),
 * so the creature as it was before the destruction is the damage's source: the player's damage pool reads it to
 * prevent the damage of a creature that can't deal damage (Soul Parry), as every other prevention is applied there.
 */
@Component
@RequiredArgsConstructor
public class RemoveAllCountersThenDestroyReferencedPermanentAndDamageControllerEffectHandler
        implements NormalEffectHandlerBean, ContinuesAfterDeparture {

    private final DamageSupport damageSupport;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final StepDepartureSupport stepDepartureSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RemoveAllCountersThenDestroyReferencedPermanentAndDamageControllerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RemoveAllCountersThenDestroyReferencedPermanentAndDamageControllerEffect) effect;
        Permanent referenced = subjectResolutionService.permanent(gameData, entry, effect, e.subject());
        if (referenced == null) {
            if (e.subject() instanceof PermanentSubject.Triggering && entry.getDamageSourceCard() != null) {
                dealDamage(gameData, entry.getTriggeringPermanentControllerId(), entry.getDamageSourceCard(),
                        entry.getTriggeringPermanentId(), entry.getTriggeringPermanentSnapshot(), e.damage());
            }
            return;
        }

        UUID controllerId = gameQueryService.findPermanentController(gameData, referenced.getId());

        int removed = referenced.getCounterCount(e.counterType());
        referenced.setCounterCount(e.counterType(), 0);
        if (e.counterType() == CounterType.OIL) {
            gameData.recordOilCounterRemoved(referenced, removed);
        }
        gameData.reportCountersRemoved(referenced);
        if (removed > 0) {
            String counterName = permanentCounterSupport.counterTypeName(e.counterType());
            gameLogService.append(gameData, GameLog.builder().card(referenced.getCard())
                    .text(" removes all its " + counterName + " counters (" + removed + ").")
                    .build());
        }

        if (controllerId == null) {
            stepDepartureSupport.destroy(gameData, entry, effect, List.of(referenced), false);
            return;
        }
        entry.rememberLastKnownPermanent(referenced);
        entry.rememberRemovedPermanentController(referenced.getId(), controllerId);
        stepDepartureSupport.destroyThenContinue(gameData, entry, effect, referenced.getId(), false, this);
    }

    /** The destroyed (or saved) creature deals the damage to the controller it had before the destruction. */
    @Override
    public void continueAfterDeparture(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RemoveAllCountersThenDestroyReferencedPermanentAndDamageControllerEffect) effect;
        for (DepartureResult result : entry.getResolutionResults().departures()) {
            Permanent lastKnown = entry.lastKnownPermanent(result.permanentId());
            UUID controllerId = entry.lastKnownPermanentController(result.permanentId());
            if (lastKnown != null && controllerId != null) {
                dealDamage(gameData, controllerId, lastKnown.getCard(), result.permanentId(), lastKnown, e.damage());
            }
        }
    }

    /**
     * The creature deals the damage; {@code lastKnown}, the creature as it last existed on the battlefield, is the
     * source the damage pool reads once it has left (CR 608.2h).
     */
    private void dealDamage(GameData gameData, UUID controllerId, Card damageSourceCard, UUID damageSourceId,
                            Permanent lastKnown, int damage) {
        if (controllerId == null) {
            return;
        }
        StackEntry damageEntry = StackEntry.carrier(damageSourceCard,
                controllerId,
                damageSourceCard.getName() + "'s ability",
                List.of(),
                null,
                damageSourceId);
        damageEntry.setSourcePermanentSnapshot(lastKnown);
        damageSupport.dealDamageToPlayer(gameData, damageEntry, controllerId, damage);
    }
}
