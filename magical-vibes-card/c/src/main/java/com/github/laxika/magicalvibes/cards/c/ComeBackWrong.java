package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSK", collectorNumber = "86")
public class ComeBackWrong extends Card {

    public ComeBackWrong() {
        target(TargetFilters.creature())
                .addSpellEffect(new DestroyTargetPermanentEffect());
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.inAGraveyard(
                Subjects.cardsThisWay(StepKind.DESTROY, new CardTypePredicate(CardType.CREATURE)))).underControlOf(Subjects.you()));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.YOU),
                                SacrificeSelfEffect.ofTriggeringPermanent()));
    }
}
