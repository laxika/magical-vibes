package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.TargetCardsManaValueSum;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INV", collectorNumber = "115")
@CardRegistration(set = "C13", collectorNumber = "86")
@CardRegistration(set = "MOC", collectorNumber = "263")
@CardRegistration(set = "C18", collectorNumber = "115")
public class PhyrexianDelver extends Card {

    public PhyrexianDelver() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                        new LoseLifeEffect(new TargetCardsManaValueSum(), Subjects.you()));
    }
}
