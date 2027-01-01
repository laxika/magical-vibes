package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "8")
@CardRegistration(set = "SPM", collectorNumber = "246")
@CardRegistration(set = "OM1", collectorNumber = "17")
public class FriendlyNeighborhood extends Card {

    public FriendlyNeighborhood() {
        target(TargetFilters.land())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        CreateTokenEffect.creature("Human Citizen", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                                CardSubtype.HUMAN, CardSubtype.CITIZEN)
                                .withAmount(3))
                .addStaticEffect(new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                true,
                                "{1}",
                                List.of(
                                        BoostEffect.target(
                                                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER),
                                                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)
                                        )
                                ),
                                "{1}, {T}: Target creature gets +1/+1 until end of turn for each creature you control. "
                                        + "Activate only as a sorcery.",
                                TargetFilters.creature(),
                                null,
                                null,
                                ActivationTimingRestriction.SORCERY_SPEED
                        ),
                        Subjects.attached()
                ));
    }
}
