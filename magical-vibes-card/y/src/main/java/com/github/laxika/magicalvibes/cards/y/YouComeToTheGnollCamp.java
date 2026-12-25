package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "168")
@CardRegistration(set = "HBG", collectorNumber = "195")
public class YouComeToTheGnollCamp extends Card {

    public YouComeToTheGnollCamp() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Intimidate Them — Up to two target creatures can't block this turn",
                        List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                        TargetFilters.creature(),
                        null,
                        0,
                        2,
                        false,
                        null),
                new ChooseOneEffect.ChooseOneOption(
                        "Fend Them Off — Target creature gets +3/+1 until end of turn",
                        BoostEffect.target(3, 1),
                        TargetFilters.creature())
        )));
    }
}
