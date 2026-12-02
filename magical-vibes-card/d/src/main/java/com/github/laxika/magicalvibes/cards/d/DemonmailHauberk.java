package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "221")
@CardRegistration(set = "INR", collectorNumber = "261")
@CardRegistration(set = "INR", collectorNumber = "442")
@CardRegistration(set = "SIS", collectorNumber = "71")
public class DemonmailHauberk extends Card {

    public DemonmailHauberk() {
        // Equipped creature gets +4/+2.
        addStaticEffect(new StaticBoostEffect(4, 2, Subjects.attachedCreature()));

        // Equip — Sacrifice a creature.
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), new EquipEffect()),
                "Equip — Sacrifice a creature.",
                TargetFilters.creatureYouControl(),
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
