package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "M14", collectorNumber = "120")
public class VampireWarlord extends Card {

    public VampireWarlord() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.anotherCreature(), new RegenerateEffect()),
                "Sacrifice another creature: Regenerate Vampire Warlord."
        ));
    }
}
