package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "118")
public class RimehornAurochs extends Card {

    public RimehornAurochs() {
        addTrigger(Triggers.attacks(), BoostEffect.self(
                new PermanentCount(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsAttackingPredicate(),
                                new PermanentHasSubtypePredicate(CardSubtype.AUROCHS))),
                        CountScope.ANY_PLAYER,
                        true),
                new Fixed(0)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{S}",
                List.of(MustBlockSourceEffect.targetBlocksTarget(0, 1)),
                "Target creature blocks target creature this turn if able.",
                List.of(TargetFilters.creature(), TargetFilters.creature()),
                2,
                2
        ).withAllowSharedTargets());
    }
}
