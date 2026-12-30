package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "GPT", collectorNumber = "141")
@CardRegistration(set = "GK2", collectorNumber = "39")
@CardRegistration(set = "C21", collectorNumber = "215")
public class DebtorsKnell extends Card {

    public DebtorsKnell() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCardsOntoBattlefieldEffect.targetFromAGraveyard(
                new CardTypePredicate(CardType.CREATURE)));
    }
}
