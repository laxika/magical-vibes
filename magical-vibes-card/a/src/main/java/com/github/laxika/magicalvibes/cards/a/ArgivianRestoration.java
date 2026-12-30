package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WTH", collectorNumber = "34")
@CardRegistration(set = "DDF", collectorNumber = "69")
@CardRegistration(set = "2XM", collectorNumber = "42")
public class ArgivianRestoration extends Card {

    public ArgivianRestoration() {
        // Return target artifact card from your graveyard to the battlefield.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.ARTIFACT)));
    }
}
