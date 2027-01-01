package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "18")
public class HarshAnnotation extends Card {

    public HarshAnnotation() {
        // Destroy target creature. Its controller creates a 1/1 white and black Inkling
        // creature token with flying.
        target(TargetFilters.creature()).addSpellEffect(new DestroyTargetPermanentEffect(false,
                CreateTokenEffect.creature("Inkling", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.INKLING)
                        .withKeywords(Keyword.FLYING)));
    }
}
