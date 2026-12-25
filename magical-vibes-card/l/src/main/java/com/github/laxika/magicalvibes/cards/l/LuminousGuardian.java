package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "31")
public class LuminousGuardian extends Card {

    public LuminousGuardian() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(BoostEffect.self(0, 1)),
                "{W}: This creature gets +0/+1 until end of turn."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new GrantAdditionalBlockEffect(1), Subjects.source())),
                "{2}: This creature can block an additional creature this turn."
        ));
    }
}
