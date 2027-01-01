package com.github.laxika.magicalvibes.cards.g;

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

@CardRegistration(set = "SOI", collectorNumber = "112")
@CardRegistration(set = "SIR", collectorNumber = "112")
@CardRegistration(set = "UMA", collectorNumber = "96")
public class GhoulcallersAccomplice extends Card {

    public GhoulcallersAccomplice() {
        // {3}{B}, Exile this card from your graveyard: Create a 2/2 black Zombie creature token.
        // Activate only as a sorcery.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{B}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE)
                ),
                "{3}{B}, Exile this card from your graveyard: Create a 2/2 black Zombie creature token. "
                        + "Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
