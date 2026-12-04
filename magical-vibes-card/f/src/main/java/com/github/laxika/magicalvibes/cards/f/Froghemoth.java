package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AFR", collectorNumber = "184")
public class Froghemoth extends Card {

    public Froghemoth() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        ExileGraveyardCardsEffect exile = new ExileGraveyardCardsEffect(Integer.MAX_VALUE,
                GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD, null, false, false, false, null, false, true);
        targetUpTo(new EventValue(),
                new GraveyardCardPredicateTargetFilter(null, GraveyardSearchScope.OPPONENT_GRAVEYARD), 1000);
        registerEffectTargetIndex(exile, 0);
        addTrigger(Triggers.dealsCombatDamageToPlayer(), exile,
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, AmountThisWay.exiledCards(creatureCard)),
                new GainLifeEffect(AmountThisWay.exiledCards(new CardNotPredicate(creatureCard))));
    }
}
