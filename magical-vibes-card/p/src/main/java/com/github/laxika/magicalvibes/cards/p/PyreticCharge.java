package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "OTC", collectorNumber = "29")
@CardRegistration(set = "OTC", collectorNumber = "65")
public class PyreticCharge extends Card {

    public PyreticCharge() {
        addSpellEffect(new DiscardHandEffect());
        addSpellEffect(new DrawCardEffect(4));
        addSpellEffect(BoostEffect.creaturesYouControl(new AmountThisWay(StepKind.DISCARD), new Fixed(0)));

        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}{R}"))));
    }
}
