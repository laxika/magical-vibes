package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReorderControllerGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SHM", collectorNumber = "206")
public class FossilFind extends Card {

    public FossilFind() {
        // Return a card at random from your graveyard to your hand, then reorder your graveyard.
        addSpellEffect(PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                Subjects.cardsInYourGraveyard(null),
                "cards in your graveyard")));
        addSpellEffect(new ReorderControllerGraveyardEffect());
    }
}
