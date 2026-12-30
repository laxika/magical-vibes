package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "M13", collectorNumber = "131")
@CardRegistration(set = "UMA", collectorNumber = "130")
public class FirewingPhoenix extends Card {

    public FirewingPhoenix() {
        // {1}{R}{R}{R}: Return Firewing Phoenix from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}{R}{R}{R}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{1}{R}{R}{R}: Return Firewing Phoenix from your graveyard to your hand."
        ));
    }
}
