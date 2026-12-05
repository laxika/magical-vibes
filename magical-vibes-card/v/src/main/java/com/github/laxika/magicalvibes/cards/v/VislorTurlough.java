package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentGainsControlOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "74")
@CardRegistration(set = "WHO", collectorNumber = "679")
@CardRegistration(set = "WHO", collectorNumber = "377")
@CardRegistration(set = "WHO", collectorNumber = "968")
public class VislorTurlough extends Card {

    public VislorTurlough() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                SequenceEffect.of(
                        new ChooseOpponentGainsControlOfSourceEffect(),
                        GoadTargetCreatureUntilNextTurnEffect.of(Subjects.source(),
                                Duration.WHILE_SOURCE_CONTROLLED.measuredFrom(
                                        Subjects.controllerOf(Subjects.source())))),
                "Have an opponent gain control of Vislor Turlough?"));

        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                new DrawCardEffect(),
                new LoseLifeEffect(new CardsInHand(CountScope.CONTROLLER), Subjects.you())));
    }
}
