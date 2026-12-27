package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.AssignNoCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.GameData;

import java.util.UUID;

/** The floating effects that keep one permanent's combat damage from being dealt, for the effects that make them. */
public final class PreventionSupport {

    private PreventionSupport() {
    }

    /**
     * {@code permanentId} assigns no combat damage for {@code duration}: not a prevention effect, so "damage can't be
     * prevented" doesn't override it (what a creature assigns is CR 510.1a).
     */
    public static void assignNoCombatDamage(GameData gameData, String sourceCardName, UUID sourcePermanentId,
                                            UUID controllerId, UUID permanentId, Duration duration) {
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(sourceCardName, sourcePermanentId,
                controllerId, new AssignNoCombatDamageEffect(), permanentId, duration));
    }

    /**
     * "All combat damage {@code permanentId} would deal is prevented" for {@code duration} (CR 615): the floating effect
     * every card that has a creature deal no combat damage makes.
     */
    public static void preventCombatDamageDealtBy(GameData gameData, String sourceCardName, UUID sourcePermanentId,
                                                  UUID controllerId, UUID permanentId, Duration duration) {
        PreventDamageEffect combatDamage = PreventDamageEffect.allCombat();
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(sourceCardName, sourcePermanentId,
                controllerId, combatDamage.inForceAs(combatDamage.damage().withDealerNamed(permanentId)),
                permanentId, duration));
    }

    /**
     * "All combat damage that would be dealt to {@code permanentId} is prevented" for {@code duration} (CR 615).
     */
    public static void preventCombatDamageDealtTo(GameData gameData, String sourceCardName, UUID sourcePermanentId,
                                                  UUID controllerId, UUID permanentId, Duration duration) {
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(sourceCardName, sourcePermanentId,
                controllerId, PreventDamageEffect.to(Subjects.named(permanentId)).combatOnly(), permanentId, duration));
    }
}
