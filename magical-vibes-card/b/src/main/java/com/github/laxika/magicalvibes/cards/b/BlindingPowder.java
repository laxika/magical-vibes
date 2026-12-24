package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnattachSourceEquipmentCost;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "153")
public class BlindingPowder extends Card {

    public BlindingPowder() {
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        false,
                        null,
                        List.of(new UnattachSourceEquipmentCost(), PreventDamageEffect.to(Subjects.source()).combatOnly()),
                        "Unattach Blinding Powder: Prevent all combat damage that would be dealt to this creature this turn."
                ),
                Subjects.attachedCreature()
        ));

        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
