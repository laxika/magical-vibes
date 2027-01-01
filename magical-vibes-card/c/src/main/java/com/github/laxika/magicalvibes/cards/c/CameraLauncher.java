package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "232")
public class CameraLauncher extends Card {

    public CameraLauncher() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)
                ),
                "Exhaust — {3}: Put a +1/+1 counter on this creature. Create a 1/1 colorless Thopter artifact creature token with flying."
                        + " (Activate each exhaust ability only once.)"
        ).withMaxActivationsPerGame(1).withExhaust());
    }
}
