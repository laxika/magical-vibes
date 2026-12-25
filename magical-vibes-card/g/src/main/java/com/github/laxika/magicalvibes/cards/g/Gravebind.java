package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "ICE", collectorNumber = "129")
@CardRegistration(set = "ME4", collectorNumber = "84")
public class Gravebind extends Card {

    public Gravebind() {
        // "Target creature can't be regenerated this turn."
        addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                new CantBeRegeneratedEffect(), Subjects.target()).asHarmful());
        // "Draw a card at the beginning of the next turn's upkeep."
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
