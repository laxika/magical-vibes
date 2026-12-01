package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ClearChosenColorEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantControllerAndPermanentsHexproofFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TMT", collectorNumber = "46")
@CardRegistration(set = "TMT", collectorNumber = "231")
public class MondoGecko extends Card {

    public MondoGecko() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        new ChooseColorAtResolutionEffect(),
                        BecomeColorsEffect.chosenColor(Subjects.source(), Duration.UNTIL_END_OF_TURN),
                        GrantControllerAndPermanentsHexproofFromColorsEffect.chosenColor(Subjects.source()),
                        new ClearChosenColorEffect()
                ),
                "{1}, Discard a card: Until end of turn, Mondo Gecko becomes the color of your choice "
                        + "and gains hexproof from that color."
        ));

        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new DrawCardEffect(new ColorsAmongControlledPermanents()));
    }
}
