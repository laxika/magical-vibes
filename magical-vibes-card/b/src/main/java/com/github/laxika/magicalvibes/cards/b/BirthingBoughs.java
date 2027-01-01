package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "MH1", collectorNumber = "221")
public class BirthingBoughs extends Card {

    public BirthingBoughs() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(CreateTokenEffect.colorlessCreature("Shapeshifter", 2, 2, CardSubtype.SHAPESHIFTER)
                        .withKeywords(Keyword.CHANGELING)),
                "{4}, {T}: Create a 2/2 colorless Shapeshifter creature token with changeling."
        ));
    }
}
