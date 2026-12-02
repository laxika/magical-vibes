package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOC", collectorNumber = "11")
@CardRegistration(set = "SOC", collectorNumber = "61")
public class AugustaOrderReturned extends Card {

    public AugustaOrderReturned() {
        var nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
        // When one or more nonland cards are exiled this way, put that many +1/+1 counters on target attacking
        // creature: a reflexive ability, its target chosen as it goes on the stack.
        var counters = new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new EventValue(), null,
                new PermanentIsAttackingPredicate(), false, null);
        addTrigger(Triggers.attacks(),
                ChooseCardEffect.exactly(Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), 1,
                        "a card to exile from your graveyard").eachChooses(Subjects.eachPlayer()),
                ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, nonland),
                        QueueReflexiveAbilityEffect.withEventValue(counters, AmountThisWay.exiledCards(nonland))));
    }
}
