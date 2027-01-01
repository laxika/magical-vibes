package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "10E", collectorNumber = "197")
@CardRegistration(set = "ONS", collectorNumber = "198")
public class DragonRoost extends Card {

    public DragonRoost() {
        addActivatedAbility(new ActivatedAbility(false, "{5}{R}{R}", List.of(
                CreateTokenEffect.creature("Dragon", 5, 5, CardColor.RED, CardSubtype.DRAGON)
                        .withKeywords(Keyword.FLYING)), "{5}{R}{R}: Create a 5/5 red Dragon creature token with flying."));
    }
}
