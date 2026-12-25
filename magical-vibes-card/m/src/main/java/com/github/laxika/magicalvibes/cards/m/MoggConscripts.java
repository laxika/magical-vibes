package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "TMP", collectorNumber = "189")
@CardRegistration(set = "TPR", collectorNumber = "143")
public class MoggConscripts extends Card {

    public MoggConscripts() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.castSpellThisTurn(new CardTypePredicate(CardType.CREATURE)),
                "you've cast a creature spell this turn"
        ));
    }
}
