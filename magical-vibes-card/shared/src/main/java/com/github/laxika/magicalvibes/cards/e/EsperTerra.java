package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.PermanentMatches;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseNumberAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class EsperTerra extends Card {

    private static final PermanentPredicate NONLEGENDARY_ENCHANTMENT_YOU_CONTROL =
            new PermanentAllOfPredicate(List.of(
                    new PermanentIsEnchantmentPredicate(),
                    new PermanentControlledBySourceControllerPredicate(),
                    new PermanentNotPredicate(new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))));

    public EsperTerra() {
        addCopyChapter(1);
        addCopyChapter(2);
        addCopyChapter(3);

        addTrigger(Triggers.chapter(4),
                new AwardManaEffect(ManaColor.WHITE, 2),
                new AwardManaEffect(ManaColor.BLUE, 2),
                new AwardManaEffect(ManaColor.BLACK, 2),
                new AwardManaEffect(ManaColor.RED, 2),
                new AwardManaEffect(ManaColor.GREEN, 2),
                new ExileSelfAndReturnTransformedEffect());
    }

    private void addCopyChapter(int chapter) {
        addTrigger(Triggers.chapter(chapter),
                copyEnchantmentEffect(),
                new ConditionalEffect(
                        new PermanentMatches(Subjects.createdThisResolution(),
                                new PermanentHasSubtypePredicate(CardSubtype.SAGA)),
                        new ChooseNumberAtResolutionEffect(0, 3)),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.LORE, new XValue()),
                new SacrificeCreatedPermanentsAtEndStepEffect(true));
        setSagaChapterTargetGroups(chapter, List.of(new SagaChapterTargetGroup(
                new PermanentPredicateTargetFilter(
                        NONLEGENDARY_ENCHANTMENT_YOU_CONTROL,
                        "Target must be a nonlegendary enchantment you control"),
                1,
                1)));
    }

    private static CreateTokenCopyOfTargetPermanentEffect copyEnchantmentEffect() {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(),
                Set.of(),
                null,
                null,
                Map.of(),
                true,
                false,
                false,
                false,
                false,
                false,
                null,
                Set.of(),
                false,
                List.of());
    }
}
