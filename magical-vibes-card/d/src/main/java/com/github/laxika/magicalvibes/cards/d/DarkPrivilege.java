package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "VIS", collectorNumber = "56")
@CardRegistration(set = "MGB", collectorNumber = "3")
public class DarkPrivilege extends Card {

    public DarkPrivilege() {
        target(TargetFilters.creature()).addStaticEffect(new StaticBoostEffect(1, 1, Subjects.attachedCreature()));

        // Sacrifice a creature: Regenerate enchanted creature. The self RegenerateEffect on an Aura
        // resolves against the Aura's attachedTo permanent (captured at activation).
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), new RegenerateEffect()),
                "Sacrifice a creature: Regenerate enchanted creature."
        ));
    }
}
