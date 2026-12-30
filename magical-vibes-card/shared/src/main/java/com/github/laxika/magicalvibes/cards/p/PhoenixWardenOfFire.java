package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class PhoenixWardenOfFire extends Card {

    public PhoenixWardenOfFire() {
        addTrigger(Triggers.chapter(1),
                DealDamageEffect.to(Subjects.eachOpponent(), 2));
        addTrigger(Triggers.chapter(2),
                DealDamageEffect.to(Subjects.eachOpponent(), 2));
        addTrigger(Triggers.chapter(3),
                new PutCardsOntoBattlefieldEffect(
                        Subjects.anyNumberOfTargetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                                .withTotalManaValueAtMost(6)),
                new ExileSelfAndReturnTransformedEffect());
    }
}
