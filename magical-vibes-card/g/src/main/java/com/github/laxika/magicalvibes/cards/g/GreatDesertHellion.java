package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.IntensifySourceCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "YBRO", collectorNumber = "19")
public class GreatDesertHellion extends Card {

    public GreatDesertHellion() {
        setStartingIntensity(1);

        // At the beginning of your upkeep, sacrifice this creature unless you discard a card.
        // If you discard a card this way, this creature intensifies by 1.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MayEffect(SequenceEffect.of(
                        new DiscardEffect(1, Subjects.you()),
                        new ConditionalEffect(HappenedThisWay.discarded(), new IntensifySourceCardEffect(1))),
                "Discard a card? If you don't, sacrifice this creature.",
                new SacrificeSelfEffect()));

        // When this creature leaves the battlefield, you may discard your hand. If you do, draw
        // cards equal to its intensity.
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), new MayEffect(
                SequenceEffect.of(DiscardHandEffect.asCost(), new DrawCardEffect(new SourceIntensity())),
                "Discard your hand and draw cards equal to Great Desert Hellion's intensity?"));
    }
}
