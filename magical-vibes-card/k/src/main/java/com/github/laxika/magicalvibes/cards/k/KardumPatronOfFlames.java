package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DiscardSpecificCardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HBG", collectorNumber = "58")
public class KardumPatronOfFlames extends Card {

    public KardumPatronOfFlames() {
        addTrigger(Triggers.attacks(), PutCountersEffect.onSelf(CounterType.FLAME),
                new SeekLibraryEffect(
                new Fixed(1), new CardTruePredicate(), LibrarySearchDestination.EXILE_WITH_SOURCE,
                new ManaValueBound(new CountersOnSource(CounterType.FLAME), true, 0), true));
        addTrigger(Triggers.dies(ObjectRelation.THIS), SequenceEffect.of(
                new PutCardsIntoHandEffect(Subjects.exiledWithSource(Subjects.you())),
                RegisterDelayedStepTriggerEffect.aboutPutIntoHand(Triggers.endStep(ActivePlayer.YOU),
                        DiscardSpecificCardEffect.of(Subjects.cardsThisWay(StepKind.RETURN)))
                        .waitingForALaterTurn()));
    }
}
