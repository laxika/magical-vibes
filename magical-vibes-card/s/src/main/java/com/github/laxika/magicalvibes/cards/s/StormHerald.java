package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ExileIfItWouldLeaveEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "156")
@CardRegistration(set = "THB", collectorNumber = "321")
public class StormHerald extends Card {

    public StormHerald() {
        PermanentSubject creatures = Subjects.creaturesYouControl();
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                PutCardsOntoBattlefieldEffect.upToFromYourGraveyard(new Fixed(Integer.MAX_VALUE),
                        new CardAllOfPredicate(List.of(new CardIsAuraPredicate(),
                                new CardCouldEnchantPredicate(creatures))),
                        "Aura cards", put -> put.attachedTo(creatures)),
                RegisterDelayedStepTriggerEffect.aboutAtNext(Triggers.endStep(ActivePlayer.YOU),
                        Subjects.returnedThisResolution(),
                        new ExileTargetPermanentEffect(Subjects.triggeringAll())),
                new ExileIfItWouldLeaveEffect(Subjects.returnedThisResolution())));
    }
}
