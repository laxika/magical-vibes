package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SNC", collectorNumber = "16")
public class HoldForRansom extends Card {

    public HoldForRansom() {
        target(TargetFilters.creature())
                .addStaticEffect(new EnchantedCreatureCantAttackOrBlockEffect())
                .addStaticEffect(new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                false,
                                "{7}",
                                List.of(
                                        // The player who controls Hold for Ransom as it is sacrificed draws, or the
                                        // one who last controlled it if it already left (CR 608.2h).
                                        new SacrificeSelfEffect(Subjects.granter(),
                                                Subjects.controllerOf(Subjects.granter())),
                                        new DrawCardEffect(1, Subjects.controllerOf(Subjects.granter()))),
                                "{7}: Hold for Ransom's controller sacrifices it and draws a card.",
                                ActivationTimingRestriction.SORCERY_SPEED),
                        Subjects.attachedCreature()));
    }
}
