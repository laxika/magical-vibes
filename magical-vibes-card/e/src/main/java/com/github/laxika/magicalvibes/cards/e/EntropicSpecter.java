package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "EXO", collectorNumber = "61")
public class EntropicSpecter extends Card {

    public EntropicSpecter() {
        addStaticEffect(ChoosePlayerOnEnterEffect.opponent());

        CardsInHand chosenOpponentHand = new CardsInHand(CountScope.CHOSEN_PLAYER);
        addStaticEffect(new SetPowerToughnessToAmountEffect(chosenOpponentHand, chosenOpponentHand));

        addTrigger(Triggers.dealsDamageToPlayer(),
                new DiscardEffect(1, Subjects.targetPlayer()));
    }
}
