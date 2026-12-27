package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MAT", collectorNumber = "18")
@CardRegistration(set = "MAT", collectorNumber = "68")
@CardRegistration(set = "MAT", collectorNumber = "118")
@CardRegistration(set = "MAT", collectorNumber = "160")
@CardRegistration(set = "MAT", collectorNumber = "202")
@CardRegistration(set = "SOC", collectorNumber = "250")
public class PlarggAndNassari extends Card {

    public PlarggAndNassari() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                ExileCardsFromTopUntilEffect.untilNonland(Subjects.eachPlayer()),
                ChoosePlayerEffect.opponent(),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.EXILE, ExileCardsFromTopUntilEffect.NONLAND),
                        "nonland card exiled this way").by(Subjects.playersThisWay(StepKind.CHOOSE)),
                CastCardsWithoutPayingManaCostEffect.upTo(2, Subjects.except(
                        Subjects.cardsThisWay(StepKind.EXILE), Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
