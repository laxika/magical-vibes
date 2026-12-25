package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.CastForSpectacleCost;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;

@CardRegistration(set = "RNA", collectorNumber = "109")
public class RixMaadiReveler extends Card {

    public RixMaadiReveler() {
        addCastingOption(AlternateHandCast.spectacle("{2}{B}{R}",
                Conditions.anOpponent(Conditions.lostLifeThisTurn())));

        // When this creature enters, discard a card, then draw a card. If its spectacle cost was
        // paid, instead discard your hand, then draw three cards.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ConditionalEffect(
                new CastForSpectacleCost(), SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new Fixed(3)))),
                new ConditionalEffect(
                new NotCondition(new CastForSpectacleCost()),
                SequenceEffect.of(new DiscardEffect(1, Subjects.you()), new DrawCardEffect(1))));
    }
}
