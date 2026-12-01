package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "INV", collectorNumber = "47")
public class BlindSeer extends Card {

    public BlindSeer() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{U}",
                List.of(BecomeColorsEffect.chosenColor(Subjects.target(), Duration.UNTIL_END_OF_TURN).orTargetSpell()),
                "{1}{U}: Target spell or permanent becomes the color of your choice until end of turn."
        ));
    }
}
