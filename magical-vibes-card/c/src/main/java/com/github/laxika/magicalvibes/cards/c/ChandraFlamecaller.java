package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.List;

@CardRegistration(set = "OGW", collectorNumber = "104")
@CardRegistration(set = "SLD", collectorNumber = "807")
@CardRegistration(set = "PIO", collectorNumber = "128")
@CardRegistration(set = "C20", collectorNumber = "145")
public class ChandraFlamecaller extends Card {

    public ChandraFlamecaller() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(CreateTokenEffect.creature("Elemental", 3, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                        .withAmount(2).withKeywords(Keyword.HASTE).exiledAtNextEndStep()),
                "+1: Create two 3/1 red Elemental creature tokens with haste. Exile them at the beginning of the next end step."
        ));

        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(new DiscardHandEffect(),
                        new DrawCardEffect(new Sum(new AmountThisWay(StepKind.DISCARD), new Fixed(1)))),
                "0: Discard all the cards in your hand, then draw that many cards plus one."
        ));

        addActivatedAbility(ActivatedAbility.variableLoyaltyAbility(
                List.of(DealDamageEffect.toEachCreature(new XValue())),
                "\u2212X: Chandra deals X damage to each creature.",
                null
        ));
    }
}
