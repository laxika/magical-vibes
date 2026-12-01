package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "INV", collectorNumber = "191")
public class KavuChameleon extends Card {

    public KavuChameleon() {
        addStaticEffect(new CantBeCounteredEffect());
        addActivatedAbility(new ActivatedAbility(
                false,
                "{G}",
                List.of(BecomeColorsEffect.chosenColor(Subjects.source(), Duration.UNTIL_END_OF_TURN)),
                "{G}: This creature becomes the color of your choice until end of turn."
        ));
    }
}
