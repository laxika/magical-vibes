package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "FRA", collectorNumber = "112")
public class RestoreWithEmpathy extends Card {

    public RestoreWithEmpathy() {
        // Return target permanent card from your graveyard to your hand. You gain 4 life.
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardIsPermanentPredicate()));
        addSpellEffect(new GainLifeEffect(4));
    }
}
