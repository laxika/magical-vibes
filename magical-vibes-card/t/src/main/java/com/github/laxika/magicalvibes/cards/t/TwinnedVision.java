package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.condition.CastNotFromHand;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "157")
public class TwinnedVision extends Card {

    public TwinnedVision() {
        addSpellEffect(new ConditionalEffect(new NotCondition(new CastNotFromHand()), new DrawCardEffect(1)));
        addSpellEffect(new ConditionalEffect(new CastNotFromHand(), new DrawCardEffect(2)));
        addCastingOption(new FlashbackCast("{1}{U/R}{U/R}", List.of(
                new DiscardCardTypeCost(null, null))));
    }
}
