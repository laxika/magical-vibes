package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "8ED", collectorNumber = "299")
@CardRegistration(set = "MMQ", collectorNumber = "293")
public class DistortingLens extends Card {

    public DistortingLens() {
        // {T}: Target permanent becomes the color of your choice until end of turn.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(BecomeColorsEffect.chosenColor(Subjects.target(), Duration.UNTIL_END_OF_TURN)),
                "{T}: Target permanent becomes the color of your choice until end of turn."
        ));
    }
}
