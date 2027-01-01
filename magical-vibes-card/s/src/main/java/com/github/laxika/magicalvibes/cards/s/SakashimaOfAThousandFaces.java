package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1541")
@CardRegistration(set = "TLE", collectorNumber = "18")
public class SakashimaOfAThousandFaces extends Card {

    public SakashimaOfAThousandFaces() {
        IgnoreLegendRuleEffect legendRuleExemption = new IgnoreLegendRuleEffect(Subjects.permanentsYouControl());
        addStaticEffect(legendRuleExemption);
        // You may have Sakashima enter as a copy of another creature you control, except it has
        // Sakashima's other abilities.
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentControlledBySourceControllerPredicate())), "creature you control")
                .except(CopyExceptions.withKeywords(Keyword.PARTNER)
                        .alsoWithAbilities(StaticAbility.of(legendRuleExemption))));
    }
}
