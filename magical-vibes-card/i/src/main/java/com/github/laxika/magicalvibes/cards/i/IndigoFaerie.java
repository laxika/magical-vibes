package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "24")
public class IndigoFaerie extends Card {

    public IndigoFaerie() {
        // Flying is auto-loaded from Scryfall.
        // {U}: Target permanent becomes blue in addition to its other colors until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false, "{U}",
                List.of(BecomeColorsEffect.inAddition(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN)),
                "{U}: Target permanent becomes blue in addition to its other colors until end of turn."
        ));
    }
}
