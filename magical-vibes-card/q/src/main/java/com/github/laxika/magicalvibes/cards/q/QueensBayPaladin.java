package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.TargetCardsManaValueSum;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "115")
@CardRegistration(set = "LCI", collectorNumber = "368")
public class QueensBayPaladin extends Card {

    public QueensBayPaladin() {
        SequenceEffect returnVampire = SequenceEffect.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(new CardSubtypePredicate(CardSubtype.VAMPIRE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)).underControlOf(Subjects.you())
                                .withCounters(CounterType.FINALITY, 1),
                        new LoseLifeEffect(new TargetCardsManaValueSum(), Subjects.you()));

        addTrigger(Triggers.enters(ObjectRelation.THIS), returnVampire);
        addTrigger(Triggers.attacks(), returnVampire);
    }
}
