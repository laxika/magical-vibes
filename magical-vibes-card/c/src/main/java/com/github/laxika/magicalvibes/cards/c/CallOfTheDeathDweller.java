package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "IKO", collectorNumber = "78")
public class CallOfTheDeathDweller extends Card {

    public CallOfTheDeathDweller() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)
                        .withTotalManaValueAtMost(3)));
        addSpellEffect(ChoosePermanentsEffect.exactly(1,
                Subjects.returnedThisResolution(), "a creature to put a counter on"));
        addSpellEffect(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.DEATHTOUCH));
        addSpellEffect(ChoosePermanentsEffect.exactly(1,
                Subjects.returnedThisResolution(), "a creature to put a counter on"));
        addSpellEffect(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.MENACE));
    }
}
