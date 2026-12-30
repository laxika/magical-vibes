package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MiracleCast;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSC", collectorNumber = "21")
@CardRegistration(set = "DSC", collectorNumber = "51")
public class MetamorphosisFanatic extends Card {

    public MetamorphosisFanatic() {
        addCastingOption(new MiracleCast("{1}{B}"));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new PutCardsOntoBattlefieldEffect(
                Subjects.upToOneTargetCard(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .underControlOf(Subjects.you())
                .withCounters(CounterType.LIFELINK, 1));
    }
}
