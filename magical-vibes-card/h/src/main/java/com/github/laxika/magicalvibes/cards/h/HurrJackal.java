package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "4ED", collectorNumber = "203")
@CardRegistration(set = "ARN", collectorNumber = "39")
public class HurrJackal extends Card {

    public HurrJackal() {
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new CantBeRegeneratedEffect(), Subjects.target()).asHarmful()),
                "{T}: Target creature can't be regenerated this turn."));
    }
}
