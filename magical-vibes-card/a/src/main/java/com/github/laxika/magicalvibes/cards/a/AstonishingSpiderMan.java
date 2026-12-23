package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsDiscardedOrCycledThisTurn;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "MSC", collectorNumber = "740")
public class AstonishingSpiderMan extends Card {

    public AstonishingSpiderMan() {
        addTrigger(Triggers.attacks(), new MayEffect(
                SequenceEffect.of(DiscardHandEffect.asCost(), new DrawCardEffect(new CardsDiscardedOrCycledThisTurn())),
                "Discard your hand and draw a card for each card you've discarded this turn?"));
    }
}
