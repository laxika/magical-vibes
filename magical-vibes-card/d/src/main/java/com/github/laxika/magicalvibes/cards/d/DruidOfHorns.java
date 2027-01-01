package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "M19", collectorNumber = "176")
public class DruidOfHorns extends Card {

    public DruidOfHorns() {
        // Whenever you cast an Aura spell that targets this creature, create a 3/3 green Beast creature token.
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardSubtypePredicate(CardSubtype.AURA))
                        .withStackEntryFilter(new StackEntryTargetsSourcePredicate()),
                CreateTokenEffect.creature("Beast", 3, 3, CardColor.GREEN, CardSubtype.BEAST));
    }
}
