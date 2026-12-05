package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.EventValueAtLeast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "429")
@CardRegistration(set = "SLX", collectorNumber = "11")
public class VikyaScorchingStalwart extends Card {

    public VikyaScorchingStalwart() {
        // "If excess damage was dealt to a creature this way": the excess dealt to the creature the damage was dealt
        // to, the target or one it was redirected to; a planeswalker's excess doesn't count (CR 120.4a, 120.10).
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{R}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        DealDamageEffect.toAnyTarget(new SourcePower()).excessDealtToCreatures(),
                        new ConditionalEffect(new EventValueAtLeast(1), new DrawCardEffect())
                ),
                "{4}{R}, {Q}, Discard a card: Vikya, Scorching Stalwart deals damage equal to its power to any target. "
                        + "If excess damage was dealt to a creature this way, draw a card."
        ).withRequiresUntap());
    }
}
