package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PopulateEffect;


@CardRegistration(set = "RTR", collectorNumber = "10")
@CardRegistration(set = "MM3", collectorNumber = "5")
@CardRegistration(set = "RVR", collectorNumber = "17")
public class EyesInTheSkies extends Card {

    public EyesInTheSkies() {
        // Create a 1/1 white Bird creature token with flying, then populate.
        addSpellEffect(CreateTokenEffect.creature("Bird", 1, 1, CardColor.WHITE, CardSubtype.BIRD)
                .withKeywords(Keyword.FLYING));
        addSpellEffect(new PopulateEffect());
    }
}
