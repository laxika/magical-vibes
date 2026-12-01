package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SHM", collectorNumber = "15")
public class NiveousWisps extends Card {

    public NiveousWisps() {
        target(TargetFilters.creature()).addSpellEffect(BecomeColorsEffect.of(CardColor.WHITE, Subjects.target(), Duration.UNTIL_END_OF_TURN))
          .addSpellEffect(new TapPermanentsEffect(Subjects.target()))
          .addSpellEffect(new DrawCardEffect());
    }
}
