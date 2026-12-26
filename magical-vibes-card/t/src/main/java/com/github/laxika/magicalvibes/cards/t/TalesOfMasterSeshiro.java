package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SeshirosLivingLegacy;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NEO", collectorNumber = "210")
public class TalesOfMasterSeshiro extends Card {

    public TalesOfMasterSeshiro() {
        setBackFaceCard(new SeshirosLivingLegacy());

        PermanentPredicate creatureOrVehicleYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.VEHICLE)
                ))
        ));

        addChapterEffects(1, creatureOrVehicleYouControl);
        addChapterEffects(2, creatureOrVehicleYouControl);
        addTrigger(Triggers.chapter(3), new ExileSelfAndReturnTransformedEffect(true));
    }

    private void addChapterEffects(int chapter, PermanentPredicate targetRestriction) {
        target(new PermanentPredicateTargetFilter(
                targetRestriction, "Target must be a creature or Vehicle you control"))
                .addTrigger(Triggers.chapter(chapter),
                        PutCountersEffect.withTargetRestriction(
                                CounterType.PLUS_ONE_PLUS_ONE, 1, targetRestriction),
                        new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.target(), targetRestriction));
    }

    @Override
    public String getBackFaceClassName() {
        return "SeshirosLivingLegacy";
    }
}
