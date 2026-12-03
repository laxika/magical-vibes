package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FIC", collectorNumber = "238")
@CardRegistration(set = "MSC", collectorNumber = "127")
@CardRegistration(set = "BLC", collectorNumber = "105")
@CardRegistration(set = "ONC", collectorNumber = "63")
@CardRegistration(set = "FDC", collectorNumber = "22")
public class CutADeal extends Card {

    public CutADeal() {
        addSpellEffect(new DrawCardEffect(1, Subjects.eachOpponent()));
        // A player is counted once however many cards they drew, and not at all when a replacement drew none (rulings).
        addSpellEffect(new DrawCardEffect(new PlayerCount(Subjects.playersThisWay(StepKind.DRAW)), Subjects.you()));
    }
}
