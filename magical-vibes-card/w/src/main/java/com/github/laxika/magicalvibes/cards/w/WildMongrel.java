package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "283")
@CardRegistration(set = "DDD", collectorNumber = "5")
@CardRegistration(set = "VMA", collectorNumber = "239")
@CardRegistration(set = "GVL", collectorNumber = "5")
@CardRegistration(set = "UMA", collectorNumber = "194")
public class WildMongrel extends Card {

    public WildMongrel() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new DiscardCardTypeCost(null, null),
                        BoostEffect.self(1, 1),
                        BecomeColorsEffect.chosenColor(Subjects.source(), Duration.UNTIL_END_OF_TURN)
                ),
                "Discard a card: This creature gets +1/+1 and becomes the color of your choice until end of turn."
        ));
    }
}
