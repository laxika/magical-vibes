package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "29")
public class NobleVestige extends Card {

    public NobleVestige() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(PreventDamageEffect.nextToTarget(1)
                                .targeting(TargetPredicates.playerOrPlaneswalker())),
                "{T}: Prevent the next 1 damage that would be dealt to target player or planeswalker this turn."
        ));
    }
}
