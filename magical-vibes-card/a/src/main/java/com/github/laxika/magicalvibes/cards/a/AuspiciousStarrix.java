package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.TimesSourceMutated;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "IKO", collectorNumber = "144")
public class AuspiciousStarrix extends Card {

    public AuspiciousStarrix() {
        addCastingOption(AlternateHandCast.mutate("{5}{G}"));
        var permanentCard = new CardIsPermanentPredicate();
        addTrigger(Triggers.mutates(),
                ExileCardsFromTopUntilEffect.untilMatching(Subjects.you(), permanentCard, new TimesSourceMutated()),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE, permanentCard)));
    }
}
