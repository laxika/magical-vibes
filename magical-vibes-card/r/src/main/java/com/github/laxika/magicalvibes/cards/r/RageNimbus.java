package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "160")
public class RageNimbus extends Card {

    public RageNimbus() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target())),
                "{1}{R}: Target creature attacks this turn if able.",
                TargetFilters.creature()
        ));
    }
}
