package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "VIS", collectorNumber = "60")
public class ForbiddenRitual extends Card {

    public ForbiddenRitual() {
        // Sacrifice a nontoken permanent. If you do, target opponent loses 2 life unless that
        // player sacrifices a permanent of their choice or discards a card. You may repeat this
        // process any number of times.
        PermanentPredicate nontoken = new PermanentNotPredicate(new PermanentIsTokenPredicate());
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        )).addSpellEffect(RepeatEffect.youMayRepeat(SequenceEffect.of(
                        new SacrificePermanentsEffect(1, nontoken, Subjects.you()),
                        new ConditionalEffect(new HappenedThisWay(StepKind.SACRIFICE),
                                UnlessPaysEffect.unlessPays(Subjects.targetPlayer(),
                                        AnyOfCost.of(
                                                new SacrificePermanentCost(new PermanentTruePredicate(), "permanent",
                                                        false),
                                                new DiscardCardTypeCost(null, null)),
                                        new LoseLifeEffect(2, Subjects.targetPlayer())))),
                "Sacrifice another nontoken permanent and repeat this process?",
                new ControlsPermanent(nontoken)));
    }
}
