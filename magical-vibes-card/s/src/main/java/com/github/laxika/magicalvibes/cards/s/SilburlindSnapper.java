package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "SOI", collectorNumber = "85")
public class SilburlindSnapper extends Card {

    public SilburlindSnapper() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.castSpellThisTurn(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                "you've cast a noncreature spell this turn"
        ));
    }
}
