package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithTeamworkPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSC", collectorNumber = "643")
public class VirtualAssistant extends Card {

    public VirtualAssistant() {
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryCastWithTeamworkPredicate()),
                CreateTokenEffect.colorlessCreature("Robot Hero Token", 1, 1, CardSubtype.ROBOT, CardSubtype.HERO)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING));
    }
}
