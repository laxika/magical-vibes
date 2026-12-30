package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ManifestDreadEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "DSK", collectorNumber = "203")
public class UnderTheSkin extends Card {

    public UnderTheSkin() {
        addSpellEffect(ManifestDreadEffect.forController());
        addSpellEffect(PutCardsIntoHandEffect.upToFromYourGraveyard(
                new Fixed(1),
                new CardIsPermanentPredicate(),
                "a permanent card"));
    }
}
