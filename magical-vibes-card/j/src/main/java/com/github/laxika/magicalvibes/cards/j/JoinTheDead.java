package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LCI", collectorNumber = "110")
public class JoinTheDead extends Card {

    public JoinTheDead() {
        target(TargetFilters.creature()).addSpellEffect(new ConditionalReplacementEffect(
                Conditions.cardsInGraveyardAtLeast(4, new CardIsPermanentPredicate()),
                BoostEffect.target(-5, -5),
                BoostEffect.target(-10, -10)
        ));
    }
}
