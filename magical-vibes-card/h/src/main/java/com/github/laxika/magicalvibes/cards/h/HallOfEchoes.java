package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "179")
public class HallOfEchoes extends Card {

    public HallOfEchoes() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {5}: This land becomes a copy of target creature you control until end of turn.
        // The "legend rule" doesn't apply to permanents you control this turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}",
                List.of(BecomeCopyOfSubjectEffect.of(Subjects.target()).untilEndOfTurn(),
                        GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                                new IgnoreLegendRuleEffect(Subjects.permanentsYouControl()))),
                "{5}: This land becomes a copy of target creature you control until end of turn. "
                        + "The \"legend rule\" doesn't apply to permanents you control this turn.",
                TargetFilters.creatureYouControl()
        ));
    }
}
