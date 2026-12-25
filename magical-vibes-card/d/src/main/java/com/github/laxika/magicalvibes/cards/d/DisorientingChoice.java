package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.amount.PermanentSubjectCount;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "DSC", collectorNumber = "32")
@CardRegistration(set = "DSC", collectorNumber = "60")
public class DisorientingChoice extends Card {

    public DisorientingChoice() {
        PermanentAllOfPredicate artifactOrEnchantmentOpponentControls = new PermanentAllOfPredicate(List.of(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsEnchantmentPredicate())),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())));
        PermanentSubjectCount stillOnBattlefield = new PermanentSubjectCount(Subjects.allTargets());

        // The chosen permanents' controllers decide in turn order, then the ones to exile leave together (its ruling).
        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        target(new PermanentPredicateTargetFilter(artifactOrEnchantmentOpponentControls,
                "Target must be an artifact or enchantment an opponent controls"), 0, 99)
                .addSpellEffect(EachPlayerMayEffect.of(Subjects.controllerOf(Subjects.allTargets()),
                        "Exile your permanent it chose?",
                        players -> new ExileTargetPermanentEffect(Subjects.except(Subjects.allTargets(),
                                Subjects.controlledBy(Subjects.except(Subjects.eachPlayer(), players))))))
                .addSpellEffect(new ConditionalEffect(AmountComparison.atLeast(stillOnBattlefield, 1),
                        new SearchLibraryEffect(stillOnBattlefield, new CardTypePredicate(CardType.LAND),
                                LibrarySearchDestination.BATTLEFIELD_TAPPED)));
    }
}
