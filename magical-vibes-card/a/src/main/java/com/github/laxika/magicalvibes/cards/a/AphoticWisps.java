package com.github.laxika.magicalvibes.cards.a;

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

@CardRegistration(set = "SHM", collectorNumber = "55")
public class AphoticWisps extends Card {

    public AphoticWisps() {
        target(TargetFilters.creature()).addSpellEffect(BecomeColorsEffect.of(CardColor.BLACK, Subjects.target(), Duration.UNTIL_END_OF_TURN))
          .addSpellEffect(new GrantKeywordEffect(Keyword.FEAR, Subjects.target()))
          .addSpellEffect(new DrawCardEffect());
    }
}
