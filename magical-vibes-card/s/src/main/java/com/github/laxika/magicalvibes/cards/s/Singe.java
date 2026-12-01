package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "PLS", collectorNumber = "71")
public class Singe extends Card {

    public Singe() {
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(1))
                .addSpellEffect(BecomeColorsEffect.of(CardColor.BLACK, Subjects.target(), Duration.UNTIL_END_OF_TURN));
    }
}
