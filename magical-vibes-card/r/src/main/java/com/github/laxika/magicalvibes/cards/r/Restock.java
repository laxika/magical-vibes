package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;

@CardRegistration(set = "M15", collectorNumber = "195")
@CardRegistration(set = "INV", collectorNumber = "206")
public class Restock extends Card {

    public Restock() {
        // Return two target cards from your graveyard to your hand.
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                new CardTruePredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).exactly()));

        // Exile Restock.
        addSpellEffect(new ExileSpellEffect());
    }
}
