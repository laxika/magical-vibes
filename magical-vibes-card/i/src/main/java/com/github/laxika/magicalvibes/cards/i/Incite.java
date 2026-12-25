package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "M11", collectorNumber = "145")
public class Incite extends Card {

    public Incite() {
        target(TargetFilters.creature()).addSpellEffect(BecomeColorsEffect.of(CardColor.RED, Subjects.target(), Duration.UNTIL_END_OF_TURN))
          .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target()));
    }
}
