package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "ICE", collectorNumber = "70")
public class ForceVoid extends Card {

    public ForceVoid() {
        // Counter target spell unless its controller pays {1}.
        addSpellEffect(UnlessPaysEffect.counterUnlessPays(1));

        // Draw a card at the beginning of the next turn's upkeep.
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
