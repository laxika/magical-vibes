package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromCardTypesEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MMQ", collectorNumber = "330")
@CardRegistration(set = "MB2", collectorNumber = "242")
public class TowerOfTheMagistrate extends Card {

    public TowerOfTheMagistrate() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new ProtectionFromCardTypesEffect(Set.of(CardType.ARTIFACT))))),
                "{1}, {T}: Target creature gains protection from artifacts until end of turn.",
                TargetFilters.creature()
        ));
    }
}
