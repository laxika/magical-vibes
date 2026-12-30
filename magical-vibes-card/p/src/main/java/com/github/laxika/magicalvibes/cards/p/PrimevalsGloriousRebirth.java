package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "201")
@CardRegistration(set = "DMC", collectorNumber = "165")
public class PrimevalsGloriousRebirth extends Card {

    public PrimevalsGloriousRebirth() {
        // Return all legendary permanent cards from your graveyard to the battlefield.
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardAllOfPredicate(List.of(
                new CardSupertypePredicate(CardSupertype.LEGENDARY),
                new CardIsPermanentPredicate()))));
    }
}
