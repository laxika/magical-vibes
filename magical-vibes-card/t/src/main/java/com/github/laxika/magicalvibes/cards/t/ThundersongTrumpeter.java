package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "235")
@CardRegistration(set = "MM3", collectorNumber = "195")
public class ThundersongTrumpeter extends Card {

    public ThundersongTrumpeter() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantAttackEffect(), Subjects.target()),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())
                ),
                "{T}: Target creature can't attack or block this turn.",
                TargetFilters.creature()
        ));
    }
}
