package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.CollectEvidenceCostPaid;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MKM", collectorNumber = "39")
public class BehindTheMask extends Card {

    public BehindTheMask() {
        addCastingCost(new CollectEvidenceCost(6, true));
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsCreaturePredicate())),
                "Target must be an artifact or creature"))
                .addSpellEffect(new ConditionalEffect(
                        new CollectEvidenceCostPaid(), animate(1, 1)))
                .addSpellEffect(new ConditionalEffect(
                        new NotCondition(new CollectEvidenceCostPaid()), animate(4, 3)));
    }

    private static AnimatePermanentsEffect animate(int power, int toughness) {
        return new AnimatePermanentsEffect(
                power, toughness, List.of(), Set.of(), null,
                Set.of(CardType.ARTIFACT), Subjects.target(), Duration.UNTIL_END_OF_TURN).asArtifactCreature();
    }
}
