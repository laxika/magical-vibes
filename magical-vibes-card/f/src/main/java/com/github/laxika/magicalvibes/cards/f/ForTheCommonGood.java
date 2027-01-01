package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BLB", collectorNumber = "172")
public class ForTheCommonGood extends Card {

    public ForTheCommonGood() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsTokenPredicate(),
                        new PermanentControlledBySourceControllerPredicate()
                )),
                "Target must be a token you control."
        ));
        addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget().withAmount(new XValue()));
        addSpellEffect(new GrantKeywordEffect(
                Set.of(Keyword.INDESTRUCTIBLE),
                Subjects.permanentsYouControl(),
                new PermanentIsTokenPredicate(),
                Duration.UNTIL_YOUR_NEXT_TURN,
                null));
        addSpellEffect(new GainLifeEffect(
                new PermanentCount(new PermanentIsTokenPredicate(), CountScope.CONTROLLER)));
    }
}
