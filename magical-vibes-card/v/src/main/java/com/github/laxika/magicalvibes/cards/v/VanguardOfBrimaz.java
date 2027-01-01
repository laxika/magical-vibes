package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "29")
public class VanguardOfBrimaz extends Card {

    public VanguardOfBrimaz() {
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryTargetsSourcePredicate()),
                CreateTokenEffect.creature("Cat Soldier", 1, 1, CardColor.WHITE, CardSubtype.CAT, CardSubtype.SOLDIER)
                        .withKeywords(Keyword.VIGILANCE));
    }
}
