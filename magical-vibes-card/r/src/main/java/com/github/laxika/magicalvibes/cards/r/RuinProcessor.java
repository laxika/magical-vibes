package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.EventValueAtLeast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BFZ", collectorNumber = "12")
public class RuinProcessor extends Card {

    public RuinProcessor() {
        addTrigger(Triggers.youCastThisSpell(), SequenceEffect.of(
                new PutOpponentOwnedExiledCardIntoGraveyardEffect(),
                new ConditionalEffect(new EventValueAtLeast(1), new GainLifeEffect(5))));
    }
}
