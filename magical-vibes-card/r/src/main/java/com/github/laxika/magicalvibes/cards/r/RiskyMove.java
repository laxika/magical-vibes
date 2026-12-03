package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerGainsControlOfSourceCreatureEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ONS", collectorNumber = "223")
public class RiskyMove extends Card {

    public RiskyMove() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                TargetPlayerGainsControlOfSourceCreatureEffect.triggeringPlayer());
        addTrigger(Triggers.youGainControlOfThis(),
                ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature you control")
                        .keptApart(),
                ChoosePlayerEffect.opponent(),
                new FlipCoinWinEffect(null,
                        GainControlOfTargetEffect.of(Subjects.thisWay(StepKind.CHOOSE_APART), Duration.PERMANENT)
                                .gainedBy(Subjects.playersThisWay(StepKind.CHOOSE))));
    }
}
