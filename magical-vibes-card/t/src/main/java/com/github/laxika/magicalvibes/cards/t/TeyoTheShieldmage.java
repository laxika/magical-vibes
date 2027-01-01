package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "32")
@CardRegistration(set = "SLD", collectorNumber = "504")
public class TeyoTheShieldmage extends Card {

    public TeyoTheShieldmage() {
        addStaticEffect(new GrantControllerKeywordEffect(Keyword.HEXPROOF));

        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(CreateTokenEffect.creature("Wall", 0, 3, CardColor.WHITE, CardSubtype.WALL)
                        .withKeywords(Keyword.DEFENDER)),
                "−2: Create a 0/3 white Wall creature token with defender."
        ));
    }
}
