package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;

import java.util.List;

@CardRegistration(set = "RNA", collectorNumber = "120")
@CardRegistration(set = "RVR", collectorNumber = "128")
public class TinStreetDodger extends Card {

    public TinStreetDodger() {
        addActivatedAbility(new ActivatedAbility(false, "{R}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentHasKeywordPredicate(Keyword.DEFENDER),
                        "creatures with defender"), Subjects.source())),
                "{R}: This creature can't be blocked this turn except by creatures with defender."));
    }
}
