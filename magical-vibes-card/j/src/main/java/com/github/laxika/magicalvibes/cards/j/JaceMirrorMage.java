package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "63")
public class JaceMirrorMage extends Card {

    public JaceMirrorMage() {
        addStaticEffect(new KickerEffect("{2}"));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new Kicked()),
                CreateTokenCopyOfTargetPermanentEffect.sourceCopy().except(CopyExceptions.notLegendary()
                        .alsoWithStartingLoyalty(1)));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new ScryEffect(2)),
                "+1: Scry 2."
        ));
        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(new DrawCardEffect(1),
                        RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.DRAW)),
                        RemoveCountersEffect.fromSelf(CounterType.LOYALTY, AmountThisWay.revealedManaValue())),
                "0: Draw a card and reveal it. Remove a number of loyalty counters equal to that card's mana value from Jace."
        ));
    }
}
