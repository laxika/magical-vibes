package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "40K", collectorNumber = "69")
public class TheWarInHeaven extends Card {

    public TheWarInHeaven() {
        addTrigger(Triggers.chapter(1), new DrawCardEffect(3), new LoseLifeEffect(3, Subjects.you()));

        addTrigger(Triggers.chapter(2), new MillEffect(3, Subjects.you()));

        addTrigger(Triggers.chapter(3),
                new PutCardsOntoBattlefieldEffect(
                        Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)
                                .withTotalManaValueAtMost(8))
                        .withCounters(CounterType.NECRODERMIS, 1)
                        .enteringWith(new GrantCardTypeEffect(CardType.ARTIFACT, Subjects.target())));
    }
}
