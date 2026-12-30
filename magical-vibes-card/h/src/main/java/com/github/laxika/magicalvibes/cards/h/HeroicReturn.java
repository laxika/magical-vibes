package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.CreatureAttackingController;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MSC", collectorNumber = "17")
@CardRegistration(set = "MSC", collectorNumber = "309")
public class HeroicReturn extends Card {

    public HeroicReturn() {
        // This spell costs {2} less to cast if a creature is attacking you.
        addStaticEffect(new ConditionalEffect(
                new CreatureAttackingController(),
                new ReduceOwnCastCostEffect(new Fixed(2))));

        // Return target creature card from your graveyard to the battlefield. If a Hero enters
        // this way, it enters with two additional +1/+1 counters on it.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))
                .withCountersIf(new CardSubtypePredicate(CardSubtype.HERO), CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2)));
    }
}
