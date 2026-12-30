package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PowerBoostForCrewAndSaddleEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "82")
public class DeathlessPilot extends Card {

    public DeathlessPilot() {
        addStaticEffect(new PowerBoostForCrewAndSaddleEffect(2));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{B}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{3}{B}: Return Deathless Pilot from your graveyard to your hand."
        ));
    }
}
