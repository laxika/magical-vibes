package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "91")
public class HostileRealm extends Card {

    public HostileRealm() {
        // Enchant land — grants "{T}: Target creature can't block this turn."
        target(TargetFilters.land()).addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        true,
                        null,
                        List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                        "{T}: Target creature can't block this turn.",
                        TargetFilters.creature()
                ),
                Subjects.attached()
        ));
    }
}
