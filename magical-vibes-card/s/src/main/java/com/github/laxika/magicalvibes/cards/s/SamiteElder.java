package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "PLS", collectorNumber = "14")
public class SamiteElder extends Card {

    public SamiteElder() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(DeclareTargetEffect.of(TargetPredicates.permanent()),
                        GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(ProtectionFromColorsEffect.ofTarget()),
                                Subjects.creaturesYouControl())),
                "{T}: Choose target permanent you control. Creatures you control gain protection from each of that "
                        + "permanent's colors until end of turn.",
                TargetFilters.permanentYouControl()));
    }
}
