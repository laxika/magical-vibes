package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SHM", collectorNumber = "31")
public class CeruleanWisps extends Card {

    public CeruleanWisps() {
        target(TargetFilters.creature()).addSpellEffect(BecomeColorsEffect.of(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN))
          .addSpellEffect(new UntapPermanentsEffect(Subjects.target()))
          .addSpellEffect(new DrawCardEffect());
    }
}
