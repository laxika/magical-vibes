package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BLC", collectorNumber = "24")
@CardRegistration(set = "BLC", collectorNumber = "58")
public class EchoingAssault extends Card {

    public EchoingAssault() {
        addStaticEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.creaturesYouControl(),
                        new PermanentIsTokenPredicate()));

        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsAttackingPredicate(),
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                        new PermanentIsAttackingDefendingPlayerPredicate()
                )),
                "Target must be a nontoken creature attacking that player"
        )).addTrigger(Triggers.youAttackPlayer(),
                CreateTokenCopyOfTargetPermanentEffect.ofTarget().except(CopyExceptions.withBasePowerToughness(1, 1))
                        .tappedAndAttacking(Subjects.defendingPlayer()).sacrificedAtNextEndStep());
    }
}
