package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "HOC", collectorNumber = "193")
public class FireOfOrthanc extends Card {

    public FireOfOrthanc() {
        var artifactOrLand = new PermanentAnyOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentIsLandPredicate()));

        target(new PermanentPredicateTargetFilter(artifactOrLand, "Target must be an artifact or land"))
                .addSpellEffect(new DestroyTargetPermanentEffect(false))
                .addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(
                        Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))))));
    }
}
