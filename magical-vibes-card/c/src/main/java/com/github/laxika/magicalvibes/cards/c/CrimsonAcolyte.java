package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "INV", collectorNumber = "11")
public class CrimsonAcolyte extends Card {

    public CrimsonAcolyte() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.RED)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new ProtectionFromColorsEffect(Set.of(CardColor.RED))))),
                "{W}: Target creature gains protection from red until end of turn.",
                TargetFilters.creature()
        ));
    }
}
