package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "37")
@CardRegistration(set = "FIN", collectorNumber = "360")
public class SummonPrimalGaruda extends Card {

    public SummonPrimalGaruda() {
        var tappedCreatureOpponentControls = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentIsTappedPredicate(),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
        ));
        var anotherCreatureYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
        ));

        target(new PermanentPredicateTargetFilter(
                tappedCreatureOpponentControls, "Target must be a tapped creature an opponent controls"))
                .addTrigger(Triggers.chapter(1),
                        DealDamageEffect.toTargetCreature(4, tappedCreatureOpponentControls));

        target(new PermanentPredicateTargetFilter(
                anotherCreatureYouControl, "Target must be another creature you control"))
                .addTrigger(Triggers.chapter(2),
                        BoostEffect.target(1, 0, anotherCreatureYouControl),
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.target(), anotherCreatureYouControl));

        target(new PermanentPredicateTargetFilter(
                anotherCreatureYouControl, "Target must be another creature you control"))
                .addTrigger(Triggers.chapter(3),
                        BoostEffect.target(1, 0, anotherCreatureYouControl),
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.target(), anotherCreatureYouControl));
    }
}
