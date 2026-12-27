package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "XLN", collectorNumber = "108")
public class GrimCaptainsCall extends Card {

    public GrimCaptainsCall() {
        // Each instruction is its own spell effect so the next one waits for any choice the previous one prompts.
        addSpellEffect(PutCardsIntoHandEffect.fromYourGraveyard(new Fixed(1),
                new CardSubtypePredicate(CardSubtype.PIRATE),
                "a Pirate card"));
        addSpellEffect(PutCardsIntoHandEffect.fromYourGraveyard(new Fixed(1),
                new CardSubtypePredicate(CardSubtype.VAMPIRE),
                "a Vampire card"));
        addSpellEffect(PutCardsIntoHandEffect.fromYourGraveyard(new Fixed(1),
                new CardSubtypePredicate(CardSubtype.DINOSAUR),
                "a Dinosaur card"));
        addSpellEffect(PutCardsIntoHandEffect.fromYourGraveyard(new Fixed(1),
                new CardSubtypePredicate(CardSubtype.MERFOLK),
                "a Merfolk card"));
    }
}
