package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "146")
public class BlazingBladeAskari extends Card {

    public BlazingBladeAskari() {
        addActivatedAbility(new ActivatedAbility(false, "{2}", List.of(BecomeColorsEffect.colorless(Subjects.source(), Duration.UNTIL_END_OF_TURN)),
                "{2}: This creature becomes colorless until end of turn."));
    }
}
