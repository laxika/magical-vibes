package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "AVR", collectorNumber = "189")
public class PrimalSurge extends Card {

    public PrimalSurge() {
        // The process repeats after each card that was put onto the battlefield.
        addSpellEffect(RepeatEffect.untilNoOne(StepKind.RETURN, SequenceEffect.of(
                ExileTopCardOfOwnLibraryEffect.of(Subjects.you()),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, new CardIsPermanentPredicate()),
                        new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE)),
                                "Put the exiled card onto the battlefield and repeat this process?")))));
    }
}
