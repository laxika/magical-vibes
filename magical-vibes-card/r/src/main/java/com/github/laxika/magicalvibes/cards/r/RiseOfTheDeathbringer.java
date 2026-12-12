package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsDrawnThisResolution;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "63")
public class RiseOfTheDeathbringer extends Card {

    public RiseOfTheDeathbringer() {
        // Choose one —
        // • Draw cards equal to the greatest power among creatures you control. You lose life equal
        //   to the number of cards drawn this way.
        // • All creatures get -3/-3 until end of turn.
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Draw cards equal to the greatest power among creatures you control. "
                                + "You lose life equal to the number of cards drawn this way",
                        List.of(new DrawCardEffect(new GreatestPowerAmongControlled()),
                                new LoseLifeEffect(new CardsDrawnThisResolution(), Subjects.you()))),
                new ChooseOneEffect.ChooseOneOption(
                        "All creatures get -3/-3 until end of turn",
                        BoostEffect.allCreatures(-3, -3))
        )));
    }
}
