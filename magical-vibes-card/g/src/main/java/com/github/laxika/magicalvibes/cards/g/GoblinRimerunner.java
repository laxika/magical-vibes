package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "83")
public class GoblinRimerunner extends Card {

    public GoblinRimerunner() {
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "{T}: Target creature can't block this turn.",
                TargetFilters.creature()));
        addActivatedAbility(new ActivatedAbility(false, "{S}",
                List.of(new GrantKeywordEffect(Keyword.HASTE, Subjects.source())),
                "{S}: This creature gains haste until end of turn."));
    }
}
