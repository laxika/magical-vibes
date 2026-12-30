package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ProliferateEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "ONE", collectorNumber = "191")
public class UnnaturalRestoration extends Card {

    public UnnaturalRestoration() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardIsPermanentPredicate()));
        addSpellEffect(new ProliferateEffect());
    }
}
