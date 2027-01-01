package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "178")
public class PetAvengers extends Card {

    public PetAvengers() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{6}{G}",
                List.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        CreateTokenEffect.creature("Hero", 3, 2, CardColor.WHITE, CardSubtype.HERO)
                                .withKeywords(Keyword.VIGILANCE)
                ),
                "Power-up — {6}{G}: Put a +1/+1 counter on this creature and create a 3/2 white Hero creature token with vigilance. "
                        + "Activate each power-up ability only once. Reduce the cost by its mana cost if it entered this turn."
        ).withPowerUp());
    }
}
