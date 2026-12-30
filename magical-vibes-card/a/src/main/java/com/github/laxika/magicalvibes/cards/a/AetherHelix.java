package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "STX", collectorNumber = "162")
public class AetherHelix extends Card {

    public AetherHelix() {
        target(TargetFilters.permanent()).addSpellEffect(ReturnToHandEffect.target());
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardIsPermanentPredicate()));
    }
}
