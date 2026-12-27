package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "LEG", collectorNumber = "185")
@CardRegistration(set = "ME1", collectorNumber = "117")
@CardRegistration(set = "VMA", collectorNumber = "208")
public class Eureka extends Card {

    public Eureka() {
        addSpellEffect(RepeatEffect.untilNoOne(StepKind.RETURN,
                RepeatEffect.forEachPlayerStartingWithYou(PutCardsOntoBattlefieldEffect.fromHandsOf(
                        Subjects.triggeringPlayer(), new CardIsPermanentPredicate(), "a permanent card"))));
    }
}
