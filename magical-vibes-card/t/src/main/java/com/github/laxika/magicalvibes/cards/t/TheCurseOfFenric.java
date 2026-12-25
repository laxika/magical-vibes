package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.SetNameEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WHO", collectorNumber = "118")
@CardRegistration(set = "WHO", collectorNumber = "723")
public class TheCurseOfFenric extends Card {

    private static final PermanentPredicate NONTOKEN_CREATURE = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentNotPredicate(new PermanentIsTokenPredicate())));
    private static final PermanentPredicate MUTANT = new PermanentHasSubtypePredicate(CardSubtype.MUTANT);
    private static final PermanentPredicate FENRIC_CREATURE = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentNamedPredicate("Fenric")));

    public TheCurseOfFenric() {
        addTrigger(Triggers.chapter(1),
                DestroyTargetPermanentEffect.eachTarget(),
                new CreateTokenEffect("Mutant", 3, 3, CardColor.GREEN,
                        List.of(CardSubtype.MUTANT),
                        Set.of(com.github.laxika.magicalvibes.model.Keyword.DEATHTOUCH), Set.of())
                        .withAmount(new AmountThisWay(StepKind.DESTROY).controlledByYou())
                                .forController(Subjects.eachPlayer()));
        setSagaChapterTargetGroups(1,
                List.of(new SagaChapterTargetGroup(TargetFilters.creature(), 0, 99)));
        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);

        addTrigger(Triggers.chapter(2),
                new SetNameEffect("Fenric", Subjects.target()),
                new SetCardTypesEffect(Set.of(CardType.CREATURE), Subjects.target()),
                new GrantStaticEffectToPermanentsEffect(
                        GrantSubtypeEffect.becomes(CardSubtype.HORROR), Subjects.target()),
                new GrantStaticEffectToPermanentsEffect(GrantSupertypeEffect.adds(CardSupertype.LEGENDARY),
                        Subjects.target()),
                new LosesAllAbilitiesEffect(Subjects.target(), Duration.PERMANENT),
                new SetBasePowerToughnessEffect(6, 6, Subjects.target(), Duration.PERMANENT));
        setSagaChapterTargetGroups(2,
                List.of(new SagaChapterTargetGroup(new PermanentPredicateTargetFilter(
                        NONTOKEN_CREATURE, "Target must be a nontoken creature"), 1, 1)));

        addTrigger(Triggers.chapter(3), new FightTargetsEffect());
        setSagaChapterTargetGroups(3, List.of(
                new SagaChapterTargetGroup(new PermanentPredicateTargetFilter(
                        MUTANT, "Target must be a Mutant"), 1, 1),
                new SagaChapterTargetGroup(new PermanentPredicateTargetFilter(
                        FENRIC_CREATURE, "Target must be a creature named Fenric"), 1, 1)));
    }
}
