package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.LifeGainReplacedWithNothingEffect;

@CardRegistration(set = "BOK", collectorNumber = "101")
@CardRegistration(set = "PD2", collectorNumber = "22")
public class FlamesOfTheBloodHand extends Card {

    public FlamesOfTheBloodHand() {
        // If that player or that planeswalker's controller would gain life this turn, that player
        // gains no life instead. Resolved before the damage so the lock is already in place if the
        // damage itself would cause life gain (e.g. a lifelinking source).
        addSpellEffect(new GrantStaticEffectToPlayerEffect(new LifeGainReplacedWithNothingEffect(),
                Subjects.allOf(Subjects.targetPlayerDeclaredElsewhere(), Subjects.controllerOf(Subjects.target())),
                Duration.UNTIL_END_OF_TURN));

        // Flames of the Blood Hand deals 4 damage to target player or planeswalker.
        // The damage can't be prevented.
        addSpellEffect(DealDamageEffect.toTargetPlayerOrPlaneswalker(4).unpreventable());
    }
}
