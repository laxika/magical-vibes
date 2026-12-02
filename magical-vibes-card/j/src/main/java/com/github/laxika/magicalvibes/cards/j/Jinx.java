package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantBasicLandTypeToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "HML", collectorNumber = "29")
public class Jinx extends Card {

    public Jinx() {
        // Target land becomes the basic land type of your choice until end of turn.
        target(TargetFilters.land()).addSpellEffect(new GrantBasicLandTypeToTargetEffect(Duration.UNTIL_END_OF_TURN, null, true));
        // Draw a card at the beginning of the next turn's upkeep.
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
