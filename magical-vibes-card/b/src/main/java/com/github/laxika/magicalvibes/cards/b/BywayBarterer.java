package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BLB", collectorNumber = "129")
public class BywayBarterer extends Card {

    public BywayBarterer() {
        addTrigger(Triggers.youCastSpell().expend(4),
                new MayEffect(
                        SequenceEffect.of(DiscardHandEffect.asCost(), new DrawCardEffect(2)),
                        "Discard your hand to draw two cards?"));
    }
}
