package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantHexproofFromOwnColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "245")
@CardRegistration(set = "ECL", collectorNumber = "380")
public class TamMindfulFirstYear extends Card {

    public TamMindfulFirstYear() {
        addStaticEffect(new GrantHexproofFromOwnColorsEffect());
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        BecomeColorsEffect.inAddition(CardColor.WHITE, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                        BecomeColorsEffect.inAddition(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                        BecomeColorsEffect.inAddition(CardColor.BLACK, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                        BecomeColorsEffect.inAddition(CardColor.RED, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                        BecomeColorsEffect.inAddition(CardColor.GREEN, Subjects.target(), Duration.UNTIL_END_OF_TURN)
                ),
                "{T}: Target creature you control becomes all colors until end of turn.",
                TargetFilters.creatureYouControl()
        ));
    }
}
