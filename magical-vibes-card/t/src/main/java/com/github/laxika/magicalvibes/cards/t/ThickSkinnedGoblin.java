package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.AlternativeEchoCostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;

import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "TSP", collectorNumber = "182")
@CardRegistration(set = "TSR", collectorNumber = "196")
public class ThickSkinnedGoblin extends Card {

    public ThickSkinnedGoblin() {
        addStaticEffect(new AlternativeEchoCostEffect("{0}"));
        addActivatedAbility(new ActivatedAbility(
            false,
            "{R}",
            List.of(GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new ProtectionFromColorsEffect(Set.of(CardColor.RED))), Subjects.source())),
            "{R}: This creature gains protection from red until end of turn."
        ));
    }
}
