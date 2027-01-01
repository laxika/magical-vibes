package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopiesOfAttachedAurasAndEquipmentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DMC", collectorNumber = "42")
@CardRegistration(set = "DMC", collectorNumber = "64")
public class StanggEchoWarrior extends Card {

    public StanggEchoWarrior() {
        CreateTokenEffect twin =
                CreateTokenEffect.creature("Stangg Twin", 3, 4, List.of(CardColor.RED, CardColor.GREEN),
                        CardSubtype.HUMAN, CardSubtype.WARRIOR)
                        .legendary().tappedAndAttacking();

        addTrigger(Triggers.attacks(),
                twin,
                new CreateTokenCopiesOfAttachedAurasAndEquipmentEffect(),
                new SacrificeCreatedPermanentsAtEndStepEffect());
    }
}
