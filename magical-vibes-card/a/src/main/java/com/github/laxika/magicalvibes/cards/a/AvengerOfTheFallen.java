package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TDM", collectorNumber = "73")
public class AvengerOfTheFallen extends Card {

    public AvengerOfTheFallen() {
        addTrigger(Triggers.attacks(),
                com.github.laxika.magicalvibes.model.effect.SequenceEffect.of(
                        CreateTokenEffect.creature("Warrior", 1, 1, CardColor.RED, CardSubtype.WARRIOR)
                                .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER))
                                .tappedAndAttacking(), new SacrificeCreatedPermanentsAtEndStepEffect()));
    }
}
