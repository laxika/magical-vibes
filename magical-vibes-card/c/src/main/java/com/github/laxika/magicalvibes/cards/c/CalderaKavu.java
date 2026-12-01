package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "PLS", collectorNumber = "58")
public class CalderaKavu extends Card {

    public CalderaKavu() {
        addActivatedAbility(new ActivatedAbility(false, "{1}{B}", List.of(BoostEffect.self(1, 1)),
                "{1}{B}: This creature gets +1/+1 until end of turn."));
        addActivatedAbility(new ActivatedAbility(false, "{G}",
                List.of(BecomeColorsEffect.chosenColor(Subjects.source(), Duration.UNTIL_END_OF_TURN)),
                "{G}: This creature becomes the color of your choice until end of turn."));
    }
}
