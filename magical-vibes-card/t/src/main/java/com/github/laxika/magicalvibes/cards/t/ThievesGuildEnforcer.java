package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "M21", collectorNumber = "125")
@CardRegistration(set = "M21", collectorNumber = "361")
public class ThievesGuildEnforcer extends Card {

    public ThievesGuildEnforcer() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.ROGUE),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                new MillEffect(2, Subjects.eachOpponent()));
        addStaticEffect(new ConditionalEffect(
                        Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(8)),
                        new StaticBoostEffect(2, 1, Set.of(Keyword.DEATHTOUCH), Subjects.source())));
    }
}
