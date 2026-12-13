package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "235")
public class ProftSinisterMastermind extends Card {

    public ProftSinisterMastermind() {
        // Threshold — You can't cast this spell unless there are seven or more cards in your
        // graveyard.
        setCastCondition(new GraveyardCardThreshold(7, null));

        // {B}, Discard this card: Target creature gets -3/-1 until end of turn.
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{B}",
                List.of(BoostEffect.target(-3, -1)),
                "{B}, Discard this card: Target creature gets -3/-1 until end of turn.",
                TargetFilters.creature()
        ));
    }
}
