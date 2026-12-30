package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "GPT", collectorNumber = "140")
public class YoreTillerNephilim extends Card {

    public YoreTillerNephilim() {
        addTrigger(Triggers.attacks(), PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE))
                .enteringTappedAndAttacking());
    }
}
