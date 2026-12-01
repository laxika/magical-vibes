package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SHM", collectorNumber = "88")
public class CrimsonWisps extends Card {

    public CrimsonWisps() {
        // Target creature becomes red and gains haste until end of turn. Draw a card.
        target(TargetFilters.creature()).addSpellEffect(BecomeColorsEffect.of(CardColor.RED, Subjects.target(), Duration.UNTIL_END_OF_TURN))
          .addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.target()))
          .addSpellEffect(new DrawCardEffect());
    }
}
