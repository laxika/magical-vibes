package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCantBlockMatchingCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "145")
public class KarganIntimidator extends Card {

    public KarganIntimidator() {
        addStaticEffect(new MatchingCreaturesCantBlockMatchingCreaturesEffect(
                new PermanentHasSubtypePredicate(CardSubtype.COWARD),
                new PermanentHasSubtypePredicate(CardSubtype.WARRIOR),
                "Cowards can't block Warriors"));

        addActivatedAbility(new ActivatedAbility(
                false, "{1}", List.of(BoostEffect.self(1, 1)),
                "This creature gets +1/+1 until end of turn. Activate only once each turn.", 1));

        addActivatedAbility(new ActivatedAbility(
                false, "{1}", List.of(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                        GrantSubtypeEffect.becomes(CardSubtype.COWARD), Subjects.target())),
                "Target creature becomes a Coward until end of turn. Activate only once each turn.",
                TargetFilters.creature()).withMaxActivationsPerTurn(1));

        addActivatedAbility(new ActivatedAbility(
                false, "{1}", List.of(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target())),
                "Target Warrior gains trample until end of turn. Activate only once each turn.",
                new PermanentPredicateTargetFilter(
                        new PermanentHasSubtypePredicate(CardSubtype.WARRIOR),
                        "Target must be a Warrior")).withMaxActivationsPerTurn(1));
    }
}
