package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "143")
public class MishrasOnslaught extends Card {

    public MishrasOnslaught() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create two 1/1 colorless Soldier artifact creature tokens",
                        CreateTokenEffect.colorlessCreature("Soldier", 1, 1, CardSubtype.SOLDIER).withAmount(2)
                                .withTypes(CardType.ARTIFACT)),
                new ChooseOneEffect.ChooseOneOption(
                        "Creatures you control get +2/+0 until end of turn",
                        BoostEffect.creaturesYouControl(2, 0))
        )));
    }
}
