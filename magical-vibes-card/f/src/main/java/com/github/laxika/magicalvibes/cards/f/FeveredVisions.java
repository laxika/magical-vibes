package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOI", collectorNumber = "244")
@CardRegistration(set = "SIR", collectorNumber = "232")
@CardRegistration(set = "TLE", collectorNumber = "49")
public class FeveredVisions extends Card {

    public FeveredVisions() {
        addTrigger(Triggers.endStep(ActivePlayer.ANY), SequenceEffect.of(
                new DrawCardEffect(1, Subjects.triggeringPlayer()),
                new ConditionalEffect(
                        new AllConditions(List.of(new NotControllerTurn(), Conditions.activePlayer(Conditions.cardsInHandAtLeast(4)))),
                        DealDamageEffect.to(Subjects.triggeringPlayer(), new Fixed(2)))));
    }
}
