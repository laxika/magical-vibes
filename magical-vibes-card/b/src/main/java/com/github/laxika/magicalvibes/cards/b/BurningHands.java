package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "AFR", collectorNumber = "135")
public class BurningHands extends Card {

    public BurningHands() {
        addSpellEffect(DealDamageEffect.toTargetCreatureOrPlaneswalker(new FixedIfCondition(
                new TargetPermanentMatches(new PermanentColorInPredicate(Set.of(CardColor.GREEN))), 6, 2)));
    }
}
