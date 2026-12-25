package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "TOR", collectorNumber = "5")
public class FloatingShield extends Card {

    public FloatingShield() {
        target(TargetFilters.creature())
                .addStaticEffect(new ChooseColorOnEnterEffect())
                .addStaticEffect(ProtectionFromColorsEffect.chosenColor(Subjects.attachedCreature())
                        .withAuraRemoval(ProtectionFromColorsEffect.AuraRemoval.KEEPS_THIS_AURA));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new SacrificeSelfCost(), GrantEffectToTargetEffect.untilEndOfTurn(
                        StaticAbility.of(ProtectionFromColorsEffect.chosenColor()))),
                "Sacrifice Floating Shield: Target creature gains protection from the chosen color until end of turn.",
                TargetFilters.creature()
        ));
    }
}
