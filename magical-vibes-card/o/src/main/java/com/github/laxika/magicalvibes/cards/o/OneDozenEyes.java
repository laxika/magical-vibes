package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;

import java.util.List;

@CardRegistration(set = "MRD", collectorNumber = "126")
@CardRegistration(set = "TD2", collectorNumber = "80")
@CardRegistration(set = "C13", collectorNumber = "159")
public class OneDozenEyes extends Card {

    public OneDozenEyes() {
        addCastingCost(EscalateCost.entwine("{G}{G}{G}"));
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 5/5 green Beast creature token",
                        CreateTokenEffect.creature("Beast", 5, 5, CardColor.GREEN, CardSubtype.BEAST)),
                new ChooseOneEffect.ChooseOneOption(
                        "Create five 1/1 green Insect creature tokens",
                        CreateTokenEffect.creature("Insect", 1, 1, CardColor.GREEN, CardSubtype.INSECT).withAmount(5))
        )));
    }
}
