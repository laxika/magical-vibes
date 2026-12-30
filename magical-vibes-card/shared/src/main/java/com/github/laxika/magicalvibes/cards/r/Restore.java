package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "C13", collectorNumber = "167")
@CardRegistration(set = "CMA", collectorNumber = "141")
public class Restore extends Card {

    public Restore() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.LAND)));
    }
}
