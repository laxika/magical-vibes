package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasCyclingPredicate;

@CardRegistration(set = "AKH", collectorNumber = "67")
public class SacredExcavation extends Card {

    public SacredExcavation() {
        // Return up to two target cards with cycling from your graveyard to your hand.
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                new CardHasCyclingPredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)));
    }
}
