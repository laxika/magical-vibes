package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SHM", collectorNumber = "132")
public class ViridescentWisps extends Card {

    public ViridescentWisps() {
        // Target creature becomes green and gets +1/+0 until end of turn. Draw a card.
        target(TargetFilters.creature()).addSpellEffect(BecomeColorsEffect.of(CardColor.GREEN, Subjects.target(), Duration.UNTIL_END_OF_TURN))
          .addSpellEffect(BoostEffect.target(1, 0))
          .addSpellEffect(new DrawCardEffect());
    }
}
