package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.e.EchoOfDeathsWail;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "NEO", collectorNumber = "124")
public class TributeToHorobi extends Card {

    public TributeToHorobi() {
        setBackFaceCard(new EchoOfDeathsWail());

        CreateTokenEffect ratToken =
                CreateTokenEffect.creature("Rat", 1, 1, CardColor.BLACK, CardSubtype.RAT, CardSubtype.ROGUE);
        addTrigger(Triggers.chapter(1), ratToken.forController(Subjects.eachOpponent()));
        addTrigger(Triggers.chapter(2), ratToken.forController(Subjects.eachOpponent()));
        addTrigger(Triggers.chapter(3), new ExileSelfAndReturnTransformedEffect(true));
    }

    @Override
    public String getBackFaceClassName() {
        return "EchoOfDeathsWail";
    }
}
