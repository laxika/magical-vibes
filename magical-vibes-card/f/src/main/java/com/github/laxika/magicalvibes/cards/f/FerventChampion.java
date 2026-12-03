package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "124")
@CardRegistration(set = "ELD", collectorNumber = "360")
public class FerventChampion extends Card {

    private static final PermanentPredicate ANOTHER_ATTACKING_KNIGHT = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentHasSubtypePredicate(CardSubtype.KNIGHT),
            new PermanentIsAttackingPredicate(),
            new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
    ));

    public FerventChampion() {
        target(new ControlledPermanentPredicateTargetFilter(
                ANOTHER_ATTACKING_KNIGHT,
                "Target must be another attacking Knight you control"
        )).addTrigger(Triggers.attacks(), BoostEffect.target(1, 0, ANOTHER_ATTACKING_KNIGHT));

        addStaticEffect(ModifyCostForTargetingEffect.abilitiesTargeting(
                TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), ActivatedAbilityKind.EQUIP, -3,
                CostModificationScope.SELF));
    }
}
