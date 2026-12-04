package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ROE", collectorNumber = "128")
@CardRegistration(set = "M3C", collectorNumber = "205")
@CardRegistration(set = "C21", collectorNumber = "155")
public class SufferThePast extends Card {

    public SufferThePast() {
        addSpellEffect(ExileCardsEffect.cards(Subjects.xTargetCardsFromTargetPlayersGraveyard(null)));
        addSpellEffect(new LoseLifeEffect(new AmountThisWay(StepKind.EXILE), Subjects.targetPlayer()));
        addSpellEffect(new GainLifeEffect(new AmountThisWay(StepKind.EXILE)));
    }
}
