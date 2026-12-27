package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SeekEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "YLCI", collectorNumber = "16")
public class PiratesLanding extends Card {

    public PiratesLanding() {
        Condition treasureManaSpent = Conditions.treasureManaSpentToCast();
        addSpellEffect(new ConditionalEffect(
                new NotCondition(treasureManaSpent), new DrawCardEffect(1)));
        addSpellEffect(new ConditionalEffect(
                treasureManaSpent, new SeekEffect(new CardSubtypePredicate(CardSubtype.PIRATE))));
    }
}
