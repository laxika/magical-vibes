package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "243")
public class StoicGroveGuide extends Card {

    public StoicGroveGuide() {
        // {1}{B/G}, Exile this card from your graveyard: Create a 2/2 black and green Elf creature token.
        // Activate only as a sorcery.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}{B/G}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        CreateTokenEffect.creature("Elf", 2, 2, List.of(CardColor.BLACK, CardColor.GREEN),
                                CardSubtype.ELF)
                ),
                "{1}{B/G}, Exile this card from your graveyard: Create a 2/2 black and green Elf creature token. "
                        + "Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
