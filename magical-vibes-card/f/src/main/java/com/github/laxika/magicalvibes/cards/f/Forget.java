package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "HML", collectorNumber = "26")
@CardRegistration(set = "6ED", collectorNumber = "70")
@CardRegistration(set = "5ED", collectorNumber = "89")
public class Forget extends Card {

    public Forget() {
        addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()));
        addSpellEffect(new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.targetPlayerDeclaredElsewhere()));
    }
}
