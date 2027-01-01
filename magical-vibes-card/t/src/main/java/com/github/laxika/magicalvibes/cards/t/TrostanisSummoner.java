package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DGM", collectorNumber = "110")
@CardRegistration(set = "MIC", collectorNumber = "156")
public class TrostanisSummoner extends Card {

    public TrostanisSummoner() {
        // When this creature enters, create a 2/2 white Knight creature token with vigilance,
        // a 3/3 green Centaur creature token, and a 4/4 green Rhino creature token with trample.
        // The three tokens are one creation event, so a "first time you would create tokens" replacement
        // (Esix, Fractal Bloom) applies to all of them together.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT)
                        .withKeywords(Keyword.VIGILANCE)
                        .withSimultaneousTokens(List.of(
                        CreateTokenEffect.creature("Centaur", 3, 3, CardColor.GREEN, CardSubtype.CENTAUR),
                        CreateTokenEffect.creature("Rhino", 4, 4, CardColor.GREEN, CardSubtype.RHINO)
                                .withKeywords(Keyword.TRAMPLE))));
    }
}
