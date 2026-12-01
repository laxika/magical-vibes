package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "INV", collectorNumber = "69")
public class RainbowCrow extends Card {

    public RainbowCrow() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(BecomeColorsEffect.chosenColor(Subjects.source(), Duration.UNTIL_END_OF_TURN)),
                "{1}: This creature becomes the color of your choice until end of turn."
        ));
    }
}
