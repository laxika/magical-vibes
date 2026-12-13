package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.DistinctPowersAmongControlledCreatures;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "262")
public class LootTheNexus extends Card {

    public LootTheNexus() {
        // {T}: Choose a color. Add one mana of that color for each different power among creatures you control.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardAnyColorManaEffect(new DistinctPowersAmongControlledCreatures())),
                "{T}: Choose a color. Add one mana of that color for each different power among creatures you control."
        ));
    }
}
