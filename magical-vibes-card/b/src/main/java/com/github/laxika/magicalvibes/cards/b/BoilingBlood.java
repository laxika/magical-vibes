package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "WTH", collectorNumber = "92")
public class BoilingBlood extends Card {

    public BoilingBlood() {
        target(TargetFilters.creature())
          .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target()))
          .addSpellEffect(new DrawCardEffect(1));
    }
}
