package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "27")
@CardRegistration(set = "MSC", collectorNumber = "326")
public class WinterSoldierRebornAvenger extends Card {

    public WinterSoldierRebornAvenger() {
        // Whenever Winter Soldier attacks, return target creature card with mana value less than
        // or equal to Winter Soldier's power from your graveyard to the battlefield. If a Hero
        // enters this way, it enters with an additional +1/+1 counter on it.
        addTrigger(Triggers.attacks(), PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardStatAmountPredicate.manaValueAtMost(new SourcePower()))))
                .withCountersIf(new CardSubtypePredicate(CardSubtype.HERO), CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1)));
    }
}
