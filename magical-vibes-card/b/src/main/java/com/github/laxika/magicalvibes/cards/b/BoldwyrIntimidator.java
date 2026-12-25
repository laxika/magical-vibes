package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCantBlockMatchingCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "86")
@CardRegistration(set = "FUT", collectorNumber = "111")
@CardRegistration(set = "DDS", collectorNumber = "36")
public class BoldwyrIntimidator extends Card {

    public BoldwyrIntimidator() {
        // Cowards can't block Warriors.
        addStaticEffect(new MatchingCreaturesCantBlockMatchingCreaturesEffect(
                new PermanentHasSubtypePredicate(CardSubtype.COWARD),
                new PermanentHasSubtypePredicate(CardSubtype.WARRIOR),
                "Cowards can't block Warriors"));

        // {R}: Target creature becomes a Coward until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false, "{R}",
                List.of(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                        GrantSubtypeEffect.becomes(CardSubtype.COWARD), Subjects.target())),
                "{R}: Target creature becomes a Coward until end of turn.",
                TargetFilters.creature()));

        // {2}{R}: Target creature becomes a Warrior until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false, "{2}{R}",
                List.of(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                        GrantSubtypeEffect.becomes(CardSubtype.WARRIOR), Subjects.target())),
                "{2}{R}: Target creature becomes a Warrior until end of turn.",
                TargetFilters.creature()));
    }
}
