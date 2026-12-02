package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "CHK", collectorNumber = "68")
public class HisokasGuard extends Card {

    public HisokasGuard() {
        // Static: "You may choose not to untap this creature during your untap step."
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());

        // {1}{U}, {T}: Target creature you control other than this creature has shroud for as long
        // as this creature remains tapped.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{U}",
                List.of(new GrantKeywordEffect(Keyword.SHROUD, Subjects.target(), Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{1}{U}, {T}: Target creature you control other than this creature has shroud for as long as this creature remains tapped.",
                new ControlledPermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
                        )),
                        "Target must be a creature you control other than this creature"
                )
        ));
    }
}
