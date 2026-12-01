package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsAmongControlledEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

import java.util.List;

@CardRegistration(set = "PLS", collectorNumber = "140")
@CardRegistration(set = "EOS", collectorNumber = "26")
@CardRegistration(set = "EOS", collectorNumber = "71")
@CardRegistration(set = "EOS", collectorNumber = "116")
@CardRegistration(set = "EOS", collectorNumber = "161")
public class MeteorCrater extends Card {

    public MeteorCrater() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(AwardManaOfColorsAmongControlledEffect.oneChosenColor(new PermanentTruePredicate())),
                "{T}: Choose a color of a permanent you control. Add one mana of that color."
        ));
    }
}
