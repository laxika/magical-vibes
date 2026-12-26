package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;

import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "247")
public class KrosanAvenger extends Card {

    public KrosanAvenger() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G}",
                List.of(new RegenerateEffect()),
                "Threshold — {1}{G}: Regenerate this creature."
        ).withActivationCondition(
                Conditions.cardsInGraveyardAtLeast(7),
                "Activate only if there are seven or more cards in your graveyard."
        ));
    }
}
