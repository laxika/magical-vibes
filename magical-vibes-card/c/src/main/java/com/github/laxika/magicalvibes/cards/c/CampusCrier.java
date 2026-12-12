package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "4")
public class CampusCrier extends Card {

    public CampusCrier() {
        // {1}, Exile this card from your graveyard: Empower Jace 2.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}",
                List.of(new ExileSelfFromGraveyardCost(), new EmpowerJaceEffect(2)),
                "{1}, Exile this card from your graveyard: Empower Jace 2."));
    }
}
