package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "6ED", collectorNumber = "112")
@CardRegistration(set = "MIR", collectorNumber = "104")
public class AshenPowder extends Card {

    public AshenPowder() {
        // Put target creature card from an opponent's graveyard onto the battlefield under your control.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAnOpponentsGraveyard(new CardTypePredicate(CardType.CREATURE)));
    }
}
