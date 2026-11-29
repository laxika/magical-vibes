package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "133")
@CardRegistration(set = "DBL", collectorNumber = "133")
@CardRegistration(set = "ECC", collectorNumber = "90")
public class CatharticPyre extends Card {

    public CatharticPyre() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Cathartic Pyre deals 3 damage to target creature or planeswalker",
                        DealDamageEffect.toTargetCreatureOrPlaneswalker(3)),
                new ChooseOneEffect.ChooseOneOption(
                        "Discard up to two cards, then draw that many cards",
                        SequenceEffect.of(DiscardAnyNumberEffect.upTo(2), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))))
        )));
    }
}
