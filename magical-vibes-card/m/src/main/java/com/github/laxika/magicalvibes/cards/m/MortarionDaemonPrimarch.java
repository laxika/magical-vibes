package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeLostThisTurn;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "40K", collectorNumber = "41")
public class MortarionDaemonPrimarch extends Card {

    public MortarionDaemonPrimarch() {
        CreateTokenEffect astartesWarrior =
                CreateTokenEffect.creature("Astartes Warrior", 2, 2, CardColor.BLACK,
                        CardSubtype.ASTARTES, CardSubtype.WARRIOR)
                        .withKeywords(Keyword.MENACE);

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPayX("{X}", new LifeLostThisTurn(CountScope.CONTROLLER),
                        astartesWarrior.withAmount(new XValue())));
    }
}
