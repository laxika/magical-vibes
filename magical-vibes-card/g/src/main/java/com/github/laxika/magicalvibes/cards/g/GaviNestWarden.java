package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PayZeroRatherThanAbilityCostEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C20", collectorNumber = "7")
public class GaviNestWarden extends Card {

    public GaviNestWarden() {
        addStaticEffect(PayZeroRatherThanAbilityCostEffect.firstEachTurn(ActivatedAbilityKind.CYCLING));
        addTrigger(Triggers.youDrawSecondCardEachTurn(),
                CreateTokenEffect.creature("Dinosaur Cat", 2, 2, List.of(CardColor.RED, CardColor.WHITE),
                        CardSubtype.DINOSAUR, CardSubtype.CAT));
    }
}
